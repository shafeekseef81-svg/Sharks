# T3-09: the JAR on two computers (plan, findings, and computer 1)

- **Task:** T3-09 (#146). Owner: Shafeek Saif. Reviewer: Rakan Ziyan (Iteration 3 plan, section 5).
- **SRS IDs:** NFR-10 (a runnable JAR, tested on at least two computers), NFR-21 (the same JAR on Windows and macOS, Java 17 or later), NFR-22 (data files relative to the program folder), NFR-01 (the main menu within 5 seconds of starting the program: the start-up time the script measures).
- **Depends on:** T3-07 (fat JAR and release ZIP). **Due:** 18/12.

This document is written early, on 09/12, for two reasons:
- the Iteration 2 problem with Hebrew-letter folders now has a known cause;
- the cause matters for the data files that T3-01 and T3-02 are about to add.

**Updated 13/12:**
- #159 (the fat JAR and the release script) is merged.
- The start-up checks 0–4 now run from a script on any Windows computer: `tools/t3_09_check_windows.ps1`.
- They were run on computer 1 with a trial ZIP of `iteration-3` (section 4a). The release candidate itself is built after the feature freeze, 17/12.

**Updated 15/12** (Mohamed's and Rakan's reviews on #175):
- The script now closes only the processes it started, through a Windows job object, and never another Java program.
- After the game window appears, it checks for 3 more seconds that the game is still running and that no error window opened.
- A SHA-256 mismatch stops it before anything is unzipped.
- Its exit code is 1 when a check fails.
- The start-up time is labelled NFR-01. Before, it was wrongly labelled NFR-02, which is the game board's 2 seconds.
- A self-test of the script is in `tools/t3_09_selftest/`. The trial run was repeated on `c19751c` (section 4a).

## 1. What Iteration 2 left open

- **Rakan's computer** (en-US, ANSI code page 1252), release check #118:
  - double-clicking `EducationalLudo.jar` in a folder whose path has Hebrew letters failed with *Unable to access jarfile*;
  - a first double-click on `run.bat` there did not open the game.
- **Mohamed's computer** (he-IL, code page 1255): both starts worked from such a folder.
- **macOS:** not tested.

## 2. The cause

Checked on 09/12/2026 on Shafeek's computer: he-IL, ANSI code page 1255, JDK 23.

- **How Windows passes the path.** The Java launcher receives its command line in the ANSI code page. A letter the code page does not have becomes `?`. A double-click runs `javaw -jar "%1"` (this computer's file association), which passes the full path of the JAR. So a folder name with such letters produces "Unable to access jarfile ...\\????\\EducationalLudo.jar".
- **Reproduced.** Hebrew cannot show the problem on a code page 1255 computer, so the test used a folder named in Cyrillic and Greek letters (`Тест_Ωμέγα`), which 1255 does not have.
  - `java -jar <full path>` failed with exactly that message, with `????_?????` in the path.
  - The same JAR in a Hebrew-named folder started the game, because 1255 has Hebrew.
  - Rakan's computer is the same case: Hebrew letters under code page 1252.
- **`run.bat` avoids the problem.** It changes into its own folder and starts `javaw -jar EducationalLudo.jar` by the relative name, so the folder name never goes through the launcher's arguments. Started from the Cyrillic and Greek folder, it opened the game.
  - Rakan's first `run.bat` double-click that did not open the game was **not reproduced**. It is retested on his computer in check 4 below.
- **What follows.** This is a limit of the Java launcher on Windows. It is not a defect in our code, and the JAR cannot fix it. The README advice stays: use a folder without Hebrew letters, or start the game with `run.bat`.

## 3. What this means for the data files of Iteration 3 (T3-01, T3-02)

Checked with a small probe JAR (not in the repository), started from the same Cyrillic and Greek folder:

1. **File input and output work in such a folder.** The probe found its own folder, wrote `data/probe.csv` with a Hebrew player name, and read the same line back.
2. **Find `data/` from the JAR's folder, not from the working directory (NFR-22).**
   - Started from another folder, the working directory was not the JAR's folder, so a relative `data/probe.csv` pointed to the wrong place.
   - The JAR's folder is `Path.of(Main.class.getProtectionDomain().getCodeSource().getLocation().toURI()).getParent()`.
   - In the tests the code runs from `build/classes`, so the data folder should be a parameter the tests can set.
3. **Name the character set when reading or writing a file.**
   - NFR-21 allows Java 17. Before Java 18, the default character set is the ANSI code page.
   - With that default emulated (`-Dfile.encoding`), `FileWriter`/`FileReader` without a character set wrote the Hebrew name as `????` under windows-1252.
   - A file written under windows-1255 could not be read as UTF-8 (`MalformedInputException`). A history file written on one computer would then look damaged on another.
   - So every read and write of the history CSV, and of any seed file, should pass `StandardCharsets.UTF_8`.
4. **The H2 database file** (T3-01) gets the same check once it is merged: a database in `data/` inside a folder with Hebrew letters.

**Status 15/12:** points 2 and 3 are in the code on `iteration-3`.
- `Model/DataFolder` (#156, merged 11/12) finds `data/` from the folder of the program's own classes, through `getCodeSource()`, not from the working directory.
- `HistoryStore` (#158, merged 14/12) names UTF-8 for every read and write.
- Point 4 was checked by Mohamed on 11/12 and 13/12 on the integrated JAR. `data/sharks.mv.db` was created in a folder named `משחק שרקים` (N3-05, 3(a)). It is checked again here on the release candidate.

## 4. Release-candidate check (after T3-07)

The ZIP is built once and its SHA-256 is recorded. That same file is copied to each computer (retrospective action 8). Each cell is filled with PASS, FAIL or "not run", and the date. Nothing is marked as run unless it was run.

**Checks 0–4 on Windows are run by a script.** It prints the table rows, with the time to the game window, and saves them in `t3_09_results.md` in the test folder:

```
powershell -ExecutionPolicy Bypass -File tools\t3_09_check_windows.ps1 -Zip <path to iteration3_Sharks.zip> -Sha256 <published SHA-256> -WorkDir C:\sharks-t309 -OtherLetters
```

- **The test folders:** every start gets its own newly unzipped folder under `-WorkDir`: plain, named `משחק שרקים`, or with `-OtherLetters` named `Тест_Ωμέγα`. So every start is a first start, with no `data\` folder yet.
  - Row 0 shows the test folder.
  - If its path has letters outside ASCII, checks 2 and 3 are not run. This happens, for example, when `%TEMP%` (the default) holds a Hebrew user name. Use `-WorkDir C:\sharks-t309` then.
- **How it starts the game:**
  - A double-click is the Windows "open" action on the JAR (ShellExecute, through cmd's `start`), the action Explorer runs on a double-click.
  - `run.bat` is started by cmd from another folder, without a console window.
- **When a start passes:**
  - The window "Educational Ludo - Team Sharks" appears within 20 s. The time is measured until then.
  - For 3 more seconds, the game is still running and no other window of it opens, such as an error dialog. These 3 seconds are not part of the time.
  - With `-ExpectDatabase`, `data\sharks.mv.db` must also exist next to the JAR. This is off by default, because a build without the H2 wiring (#169) does not create the file.
- **When it fails:** a start fails if another window opens instead of the game, such as the Java launcher's "Unable to access jarfile" message. It also fails if the game closes during the 3 seconds. The row gives the window's title or the exit code.
- **The known limit:** a double-click is expected to show the launcher's message when the JAR's path has letters the ANSI code page lacks (section 2). That case alone is reported as "FAIL, as expected".
- **Which processes it closes:**
  - Each start runs in its own Windows job object. Every process the start creates, and every process those create, belongs to the job. Closing the job closes exactly those.
  - A Java program the script did not start, such as an IDE or a Gradle daemon, is never closed.
  - If the game window appears in a process outside the job, the check fails and that process is left running.
- **SHA-256:** if `-Sha256` is given and does not match, nothing is unzipped or started. Checks 2–4 say "not run: SHA-256 mismatch", and the table is still saved.
- **Exit code:** 0 when every check passed, or failed only as expected; 1 when any check failed or was not run.
- **The file:** plain ASCII, so Windows PowerShell 5.1 reads it the same under any code page. It deletes nothing.
- **`-OtherLetters`:** on a Hebrew Windows, the `Тест_Ωμέγα` folders show what an English Windows does with a Hebrew folder name.
- **Self-test:** `tools/t3_09_selftest/Run-SelfTest.ps1` (section 4a).

| # | Check | Computer 1 | Computer 2 | macOS |
|---|---|---|---|---|
| 0 | Computer: OS, locale, ANSI code page, `java -version` | | | |
| 1 | SHA-256 of the copied ZIP equals the published one | | | |
| 2 | Unzip into a folder without Hebrew letters and double-click the JAR: the game window appears. The time runs until Windows reports the window with its title (NFR-01: within 5 s; our own target is 2 s) | | | |
| 3 | Start with `run.bat` (Windows) or `sh run.sh` (macOS: the scripts are stored without the execute bit) | | | |
| 4 | Folder with Hebrew letters: `run.bat`, then a double-click on the JAR (on a non-Hebrew code page the double-click is expected to fail: record what happens) | | | |
| 5 | A full Easy, Medium and Hard game, to the results screen | | | |
| 6 | Game History: the game just played is first; the level filter works; a game left before its end is not listed (FR-48..FR-50) | | | |
| 7 | Close and start again: the history and the questions are still there (`data/` next to the JAR, NFR-22) | | | |
| 8 | Administrator login: 3 wrong passwords lock it for 30 s; then the right password opens question management (NFR-17) | | | |
| 9 | Add, edit and delete a question; the new question can appear in a game; the database file is not readable as text (NFR-18) | | | |
| 10 | Delete `data/`: the game still starts and creates it again (NFR-11, NFR-12) | | | |

On macOS, also record:
- whether Java 17 or later had to be installed;
- whether Gatekeeper blocked the double-click;
- whether `java -jar EducationalLudo.jar` worked from Terminal.

On macOS there is no script: the checks are done by hand in Terminal. The same ZIP is copied over and the SHA-256 compared with `shasum -a 256 iteration3_Sharks.zip`. Then, in the unzipped folder:
- `java -version`;
- `sh run.sh`;
- `java -jar EducationalLudo.jar`;
- a double-click on the JAR in Finder.

## 4a. Trial runs on computer 1 (not the release candidate)

### 15/12: the script after the review on #175

- **The trial ZIP:** `iteration-3` at `c19751c` (#154 and #158 merged), built with `tools/make_iteration3_zip.py`.
  - 248 files; the JAR is 3,003,269 bytes, a fat JAR with H2.
  - 809 of 810 tests passed in the staged copy. The skipped one is the administrator-password test, which runs only when that password is set.
  - SHA-256 `183e3340dad94275a48c68c465b0bfeed78f8e9753e10f6b137a7f25d41bb46a`.
- **The checks:** `tools/t3_09_check_windows.ps1` with `-OtherLetters`, run 3 times in Windows PowerShell 5.1.
  - Every PASS and FAIL was the same in all 3 runs, and the exit code was 0 each time.
  - The times are the range over the runs.

| # | Check | Computer 1 (Shafeek), 15/12 |
|---|---|---|
| 0 | Computer | Windows 11 Home, build 26300; locale he-IL; ANSI code page **1255**; display 125%; Java 23.0.2 (the only JDK on it); a `.jar` opens with `javaw.exe -jar "%1" %*` |
| 1 | SHA-256 of the ZIP | PASS |
| 2 | Double-click the JAR, folder without Hebrew letters | PASS: game window in 1.19–1.29 s; still running 3 s later, with no other window |
| 3 | `run.bat`, folder without Hebrew letters | PASS: 1.25–1.29 s; still running 3 s later |
| 4 | Folder `משחק שרקים`: `run.bat`, then a double-click | PASS: 1.25–1.32 s and 1.18–1.24 s; both still running 3 s later |
| 4 (other letters) | Folder `Тест_Ωμέγα`: `run.bat`, then a double-click | `run.bat` PASS: 1.26–1.33 s. The double-click **fails as expected**: the window "Java Virtual Machine Launcher" opens instead of the game, as in section 2 |
| 5–10 | Playing, history, administrator, `data/` | **not run**: the database (#160) and the wiring (#169) are not merged yet. They are run on the release candidate |

- **`-ExpectDatabase`** on the same ZIP fails checks 2–4 with "data\sharks.mv.db was not created next to the JAR". That is right: this build does not use H2 yet.
- **The times** run from the start until Windows reports the game's window with its title. They stop there, not when the main menu is painted.
  - The script looks every 25 ms, so a time can be up to about 0.05 s late.
  - All are far under NFR-01's 5 seconds, and under our own target of 2 seconds.
- **Compared with 13/12:**
  - The double-click took 0.81–1.03 s on `69306e5` and 1.18–1.29 s on `c19751c`.
  - `run.bat` took 1.42–1.67 s on 13/12, when the script opened its console window. It now starts without one, so its time is close to the double-click's.
  - A real double-click on `run.bat` also opens a console window. On 13/12 that made it about 0.5 s slower than a double-click on the JAR.
- **What 4 (other letters) means for computer 2:** on an English Windows (code page 1252), a double-click on the JAR in a Hebrew-named folder is expected to show the same launcher message, and `run.bat` to work. This is the known limit in N3-05, 3(a). The script reports it as "FAIL, as expected" and still ends with exit code 0.
- **Java 17:** this computer has only Java 23, so the game window was not opened on Java 17 here. CI runs every test with Java 17 on Windows, macOS and Linux (#152). That includes `FatJarTest`, which loads the H2 driver from a copy of the JAR alone and runs a query. A computer with Java 17 installed would cover NFR-21's "Java 17 or later" by hand too.

### The script's self-test (15/12)

`tools/t3_09_selftest/Run-SelfTest.ps1` runs the script on three stand-in releases. Each has a small JAR whose window has the game's title, and the real `run.bat`:
- one keeps running;
- one exits 1 s after its window appears;
- one opens an error dialog 0.5 s after its window appears.

It checks 37 expectations in six cases (A–F, listed at the top of the file). One of them: other Java programs keep starting every 400 ms during the run, and must all survive it.

- **On the script of 13/12 (`5dd41c9`), 24 of 37 failed:**
  - It closed 25 of the 30 Java programs it had not started.
  - A game that exited, or opened an error dialog, right after its window appeared still passed.
  - A wrong SHA-256 did not stop it.
  - With `java` not on PATH, row 0 showed cmd's error text, and `run.bat`'s `pause` was left open.
  - The exit code was always 0.
- **On this script, 0 of 37 failed.** All 43 Java programs it had not started were still running at the end.

### 13/12: the first version of the script

`iteration-3` at `69306e5` (#159 merged), 225 files, 741/741 tests, SHA-256 `12ccd732…06b3`.
- 6 runs gave the same PASS and FAIL results as on 15/12: double-click 0.81–1.03 s; `run.bat` 1.42–1.67 s.
- That version had the four problems found in the review on #175 (see the self-test above). These results are kept only for comparison.

## 5. Open questions for the team

- **Computer 2: answered on #175 (14/12).**
  - It is Rakan's computer: Windows 11, en-US, ANSI code page 1252, Java 25.0.1 (Temurin). This is the case that failed in Iteration 2.
  - He runs the script with `-OtherLetters` on a trial ZIP after this fix, and again on the release candidate on 18/12.
- **Who has a Mac?** Still open. If nobody does, the report says macOS was **not verified** by hand. The CI job on `macos-latest` (#152) only shows that the code builds and its tests pass on macOS.
- **Java 17:** Rakan has only Java 25 and Shafeek only Java 23. Unless one of us installs Java 17 for the release-candidate check, the report says NFR-21's lower limit was checked only by CI (Java 17 on Windows, macOS and Linux).
