# N2-06: Iteration 2 release and submission ZIP

Task **N2-06** (#72) · Owner: Rakan Ziyan · second-computer run: Mohamed Zereny · SRS **NFR-10**

Assignment 5 §1: the ZIP holds the source and a run file. **A run file that does not start with a double-click
disqualifies the whole assignment.** The release is therefore checked twice: at checkpoint CP1 (25/11) and
before the submission (06/12), each time on two computers, including a path with Hebrew letters (retrospective
action 4).

## How the ZIP is built

From the repository root, in Git Bash:

```bash
git fetch origin
python tools/make_iteration2_zip.py --ref origin/iteration-2
```

The script (`tools/make_iteration2_zip.py`, outside `Iteration2/` so it is not shipped) follows the Iteration 1
procedure (`Iteration1/docs/N07_Release.md`):
1. `git archive` of `Iteration2/` from the given ref, renamed to `iteration2_Sharks/`, so only versioned files go in;
2. `build.sh` builds `EducationalLudo.jar` with `--release 17`; `build/` is removed afterwards;
3. checks the JAR: `Main-Class: Controller.Main`, and every class file is version 61 (Java 17);
4. runs `test.sh` in the staged copy and reads the JUnit summary. It stops if a test failed or aborted, **and if no test
   ran at all** (the JUnit launcher exits 0 when it finds no tests; review of #81). `--no-test` skips this step and is not
   for a release;
5. writes `iteration2_Sharks.zip` with Python `zipfile` (forward slashes, one top folder) and prints the file count, the test count
   and the SHA-256.

## Checklist (fill in for each release)

| # | Check | Dry run 16/11 (`iteration-2` 38e2e1d, before Iteration 2 code) | CP1 24/11 (`iteration-2` 1880c58, all Iteration 2 code merged) | Superseded 29/11 (`iteration-2` fb6d66b; superseded by #119 and #123) | **Final 03/12 (`iteration-2` 379e7c2, after #123 and every docs PR) — the submission** |
|---|---|---|---|---|---|
| 1 | Script finishes; ZIP has one folder `iteration2_Sharks/` with forward slashes | PASS, 106 files | PASS, 169 files, one top folder, no backslash, no `build/` | PASS, 176 files, one top folder, no backslash, no `build/` | PASS, **214 files**, one top folder, no backslash, no `build/` |
| 2 | JAR: Main-Class `Controller.Main`, Java 17 class files | PASS, 194,338 bytes | PASS, 261,533 bytes | PASS, 261,618 bytes (Temurin 25.0.1, `--release 17`) | PASS, 262,869 bytes, class files major 61 (Temurin 25.0.1, `--release 17`) |
| 3 | `test.sh` in the staged copy: tests ran, 0 failed (count recorded) | PASS, 380/380 | PASS, **685/685** | PASS, **709/709** | PASS, **717/717** |
| 4 | Unzipped into a path with Hebrew letters, `java -jar EducationalLudo.jar` starts without errors | PASS (computer 1) | PASS (computer 1), nothing on stderr | PASS (computer 1, unzipped into `release_iteration2\בדיקה_סופית`), window "Educational Ludo - Team Sharks", nothing on stderr | PASS (computer 1, unzipped into `release_iteration2_final\בדיקה_סופית`), window "Educational Ludo - Team Sharks" after 10 s, nothing on stderr |
| 5 | **Double-click** `run.bat` (Windows) opens the game window | | PASS (computer 1, Rakan) | **PASS** (computer 1, Rakan, 29/11, unzipped into a path without Hebrew letters). A first try by hand from the Hebrew-path folder opened no window; a scripted shell launch of `run.bat` there did open it | **PASS** (computer 1, Rakan, 03/12, path without Hebrew letters) |
| 6 | Double-click `EducationalLudo.jar` opens the game window | | PASS (computer 1, Rakan) | **PASS** (computer 1, Rakan, 29/11, path without Hebrew letters). **FAIL in a path with Hebrew letters**: in a folder whose path has Hebrew letters the Java launcher reports `Unable to access jarfile …???…`, because Windows on computer 1 has locale en-US (ANSI code page 1252, no Hebrew). The same ZIP unzipped into a path without Hebrew letters: double-click opens the window | **PASS** (computer 1, Rakan, 03/12, path without Hebrew letters) |
| 7 | Easy, Medium and Hard each start from the setup screen and accept a roll | n/a (Medium/Hard not in setup yet, T2-01) | PASS (computer 1, Rakan) | PASS (computer 1, Rakan, 29/11) | **PASS** (computer 1, Rakan, 03/12) |
| 8 | A full game reaches the results screen | | PASS (computer 1, Rakan) | PASS (computer 1, Rakan, 29/11) | **PASS** (computer 1, Rakan, 03/12) |
| 9 | Checks 1–8 on a **second computer** (Mohamed) | | | | **PASS** (computer 2, Mohamed, 03/12, he-IL / code page 1255, Temurin 17.0.17+10). `Get-FileHash` printed `da28a6e6…6502eb` before the file was opened. Rows 1–3: 214 files, one top folder, no backslash, no `build/`; JAR 262,869 bytes, `Main-Class: Controller.Main`, 152 class files major 61; **717/717** in the unzipped copy. Row 4: `java -jar` from a Hebrew-letter path, nothing on stderr. Rows 5–6: real File Explorer double-clicks on `run.bat` and the JAR, from a plain path and from a Hebrew-letter path, driven by script, then **repeated by hand by Mohamed** (the game opened almost immediately; not timed). Row 7: Easy, Medium and Hard each start and accept a roll. Row 8: a 2-player Medium game reached the results screen (25:27), all 12 cards rendered in full, Q-036 included. Rows 7–8 on computer 2 were driven by script, not by hand. NFR-02: 0.42–0.48 s to the first painted window after the JAR double-click (6 runs, timed by script). Approval: Mohamed's review of #118, 03/12 |
| 10 | ZIP SHA-256 recorded | `4155440d…` (dry run only) | `750414c8d76d140a…2b7878248` | **`3502cc5d7835bd3daf9db21952a33fc86510c91a64e70810703deab10d5e654b`** | **`da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`** |

Rebuild the ZIP after every merge into `iteration-2`. The ZIP and the JAR are not versioned.

## The final release: one ZIP, tested on both computers

Two builds of the same commit are **not** byte-identical, so they cannot both be "the" release (found on #109):
- the ZIP entries carry the time the JAR was built, so the same computer gets a new SHA-256 on every build;
- the JDK changes the bytecode. Built from 1880c58, Rakan's computer (Temurin 25.0.1, `--release 17`) gave a JAR of
  261,533 bytes, and Mohamed's (Temurin 17.0.17) gave 263,868 bytes. Both are Java 17 class files (major version 61)
  with the same sources and the same 685/685 tests.

So the submission is **one file**, tested on both computers:
1. After the last merge into `iteration-2` (production code is frozen), **Rakan builds the ZIP once** with
   `python tools/make_iteration2_zip.py --ref origin/iteration-2` and records the SHA-256 in row 10.
2. **That exact file** is copied to the second computer. It is not rebuilt there.
3. On the second computer, before any check, `Get-FileHash -Algorithm SHA256 .\iteration2_Sharks.zip` (PowerShell)
   must print the hash from row 10.
4. Rows 4–8 are run on both computers on that file. Mohamed records row 9 against the same hash.
5. The file that is submitted is that file. Any rebuild after this point means steps 1–4 again.

The CP1 column above (1880c58, `750414c8…`) is the CP1-day record. It is not the submission.

**Superseded ZIP, built 29/11 by Rakan** with `python tools/make_iteration2_zip.py --ref fb6d66b` (= `origin/iteration-2` at the
code freeze, after #115 and #116): 176 files, 709/709, SHA-256 `3502cc5d7835bd3daf9db21952a33fc86510c91a64e70810703deab10d5e654b`.
It contains `Iteration2/` as of fb6d66b, so documentation merged after fb6d66b (#100, #107, #113, #117 and this file's
final column) is in the repository and in the separate deliverables, not inside the ZIP. Rows 5–8 (computer 1) and row 9
(Mohamed, after `Get-FileHash` prints the hash above) are filled in on this file.

**Rows 5–8 on computer 1 (29/11): PASS** when the ZIP is unzipped into a path without Hebrew letters. Double-clicking
the JAR fails when the path has Hebrew letters and the Windows locale has no Hebrew code page (computer 1: en-US, code
page 1252): `Unable to access jarfile …???…`. That is a Java launcher limit, not our code. The team decides whether the
submission needs a note for the graders (the brief says that without a working double-click JAR the whole assignment is
disqualified). Row 9 (Mohamed) is next, on the same file.

**Superseded (01/12–02/12).** #119 (the question card, 01/12) and #123 (the Q-036 answer button, 02/12) were merged
after fb6d66b as PO-approved exceptions to the freeze, so the 29/11 ZIP (`3502cc5d…`) is not the submission. Check 9 was
never run on it.

**Final ZIP, built 03/12 by Rakan** with `python tools/make_iteration2_zip.py --ref 379e7c2`, from a checkout of
`379e7c2` (= `origin/iteration-2` after #100, the last PR before the release; no file under `Iteration2/` outside `docs/`
changed since `898c81f`, the merge of #123): **214 files, 717/717, JAR 262,869 bytes, SHA-256
`da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`**. It was built once, after every documentation PR,
so `Iteration2/docs` inside the ZIP is the final one, except two values that cannot be inside it: this ZIP's own SHA-256
(the system report row for it says TODO there) and the rows of this file that are filled in after the build.

**Rows 1–8 and 10: PASS on computer 1 (03/12).** Rows 5–8 by hand by Rakan, unzipped into a path without Hebrew
letters (the README note of #120): run.bat and the JAR open the game by double-click, Easy, Medium and Hard start and
accept a roll, and a full game reaches the results screen. NFR-02 cold start (the first game window after a
double-click on the JAR, by stopwatch): **under 1 second** on computer 1. The exact file was sent to Mohamed on 03/12.
**Row 9: PASS on computer 2 (03/12, Mohamed).** `Get-FileHash` printed the hash above before the file was opened, and
rows 1–8 passed on that copy (details in the table). Rows 5–8 were first run by GUI automation (real mouse and keyboard
input, moves chosen by a script); Mohamed then repeated both double-click launches by hand, and the game opened almost
immediately (no stopwatch time). NFR-02 on computer 2: 0.42–0.48 s over six automated runs. Recorded in Mohamed's
approval of #118. The ZIP was not rebuilt, so the copy of this file **inside** the ZIP still reads "pending" for row 9:
that snapshot predates the check, and this repository copy is the record.
