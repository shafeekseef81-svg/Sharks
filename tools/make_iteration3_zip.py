"""Builds the Assignment 6 submission ZIP iteration3_Sharks.zip from a clean export of a git ref (task T3-07).

Same procedure as the Iteration 2 release (tools/make_iteration2_zip.py, Iteration2/docs/N2-06_Release.md); the JAR
is now a fat JAR with the H2 database engine inside (T3-07):
  1. git archive <ref> Iteration3  ->  <out>/stage/iteration3_Sharks   (only versioned files)
  2. build.sh inside that folder (JDK 17+, --release 17), then delete build/
  3. check the JAR: Main-Class Controller.Main, Multi-Release, the H2 driver and its JDBC service entry inside,
     the game's class files of major version 61 (Java 17) and H2's not newer
  4. run test.sh in the staged folder and stop unless the JUnit summary shows tests that ran and none that failed
     (skipped only with --no-test, which is not for a release)
  5. zip with forward slashes (Python zipfile, not Windows Explorer) and print file count, test count and SHA-256

Usage (from the repository root, in Git Bash):
  python tools/make_iteration3_zip.py [--ref origin/iteration-3] [--name iteration3_Sharks] [--out <folder>]
                                      [--no-test]
Assignment 7: --ref <release ref> --name SQAproject_Sharks
"""
import argparse
import hashlib
import io
import os
import re
import shutil
import subprocess
import sys
import tarfile
import zipfile

NAME = "iteration3_Sharks"
SOURCE = "Iteration3"

# One line of the JUnit console summary, e.g. "[       664 tests successful      ]".
SUMMARY_LINE = re.compile(r"^\s*\[\s*(\d+)\s+tests?\s+(\w+)\s*\]\s*$", re.M)


def junit_counts(output):
    """The counts of the JUnit summary block: {'found': n, 'successful': n, 'failed': n, ...}."""
    return {m.group(2): int(m.group(1)) for m in SUMMARY_LINE.finditer(output)}


# The one check that cannot run without files kept outside Git (B22): the original WAV recordings.
EXPECTED_ABORT = "set SHARKS_AUDIO_ORIGINALS"


def check_test_run(output):
    """Exits unless the JUnit summary shows at least one test that ran, none that failed, and no aborted test other
    than the one that needs the original audio files.

    The launcher's exit code (check=True in run) already stops the script on a failing test, but it is 0 when no
    test is found at all, and such a run must not produce a ZIP reported as tested (review of PR #81).
    """
    counts = junit_counts(output)
    if "successful" not in counts or "failed" not in counts:
        sys.exit("could not read the JUnit summary from test.sh")
    plain = re.sub(r"\x1b\[[0-9;]*m", "", output)
    expected = sum(1 for line in plain.splitlines() if "Assumption failed" in line and EXPECTED_ABORT in line)
    if counts["failed"] or counts.get("aborted", 0) > expected:
        sys.exit(f"tests failed: {counts['failed']} failed, {counts.get('aborted', 0)} aborted,"
                 f" {expected} of them expected")
    if counts["successful"] == 0:
        sys.exit("no tests ran")
    return counts


def run(cmd, cwd=None):
    print("+", " ".join(cmd))
    return subprocess.run(cmd, cwd=cwd, check=True, capture_output=True, text=True, encoding="utf-8",
                          errors="replace").stdout


def main():
    sys.stdout.reconfigure(encoding="utf-8")  # Hebrew folder names on a Windows console
    ap = argparse.ArgumentParser()
    ap.add_argument("--ref", default="origin/iteration-3")
    ap.add_argument("--out", default=os.path.join("..", "release_iteration3"))
    ap.add_argument("--no-test", action="store_true", help="skip test.sh (not for a release)")
    ap.add_argument("--name", default=NAME, help="top folder and ZIP name")
    args = ap.parse_args()
    name = args.name

    out = os.path.abspath(args.out)
    stage = os.path.join(out, "stage")
    folder = os.path.join(stage, name)
    shutil.rmtree(stage, ignore_errors=True)
    os.makedirs(stage)

    commit = run(["git", "rev-parse", "--short", args.ref]).strip()
    tar_bytes = subprocess.run(["git", "archive", "--format=tar", args.ref, SOURCE], check=True,
                               capture_output=True).stdout
    with tarfile.open(fileobj=io.BytesIO(tar_bytes)) as tar:
        tar.extractall(stage, filter="data")
    os.rename(os.path.join(stage, SOURCE), folder)

    run(["bash", "./build.sh"], cwd=folder)
    jar = os.path.join(folder, "EducationalLudo.jar")
    with zipfile.ZipFile(jar) as z:
        manifest = z.read("META-INF/MANIFEST.MF").decode("utf-8")
        if "Main-Class: Controller.Main" not in manifest:
            sys.exit("JAR manifest has no Main-Class: Controller.Main")
        if "Multi-Release: true" not in manifest:
            sys.exit("JAR manifest has no Multi-Release: true (needed by H2)")
        names = set(z.namelist())
        for needed in ("org/h2/Driver.class", "META-INF/services/java.sql.Driver"):
            if needed not in names:
                sys.exit(f"the fat JAR has no {needed}")
        classes = [n for n in names if n.endswith(".class") and not n.startswith("META-INF/versions/")]
        ours = {int.from_bytes(z.read(n)[6:8], "big") for n in classes if not n.startswith("org/h2/")}
        h2 = {int.from_bytes(z.read(n)[6:8], "big") for n in classes if n.startswith("org/h2/")}
        if ours != {61}:
            sys.exit(f"game class file versions {ours}, expected only 61 (Java 17)")
        if max(h2) > 61:
            sys.exit(f"H2 class file version {max(h2)} is newer than Java 17")

    tests = "tests not run (--no-test)"
    if not args.no_test:
        counts = check_test_run(run(["bash", "./test.sh"], cwd=folder))
        tests = f"{counts['successful']}/{counts.get('found', counts['successful'])} tests passed, 0 failed, {counts.get('skipped', 0)} skipped, {counts.get('aborted', 0)} aborted"
        print(tests)
    shutil.rmtree(os.path.join(folder, "build"), ignore_errors=True)

    zip_path = os.path.join(out, name + ".zip")
    count = 0
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_DEFLATED) as z:
        for root, dirs, files in os.walk(folder):
            dirs.sort()
            for f in sorted(files):
                full = os.path.join(root, f)
                arc = os.path.relpath(full, stage).replace(os.sep, "/")
                z.write(full, arc)
                count += 1
    with zipfile.ZipFile(zip_path) as z:
        names = z.namelist()
        assert all("\\" not in n for n in names), "backslash in a ZIP entry"
        assert all(n.startswith(name + "/") for n in names), "entry outside the top folder"
        assert name + "/EducationalLudo.jar" in names and name + "/run.bat" in names
    sha = hashlib.sha256(open(zip_path, "rb").read()).hexdigest()
    print(f"\n{zip_path}\nref {args.ref} ({commit}), {count} files, JAR {os.path.getsize(jar)} bytes,"
          f" fat JAR with H2, Java 17 class files, Main-Class Controller.Main\n{tests}\nSHA-256 {sha}")


if __name__ == "__main__":
    main()
