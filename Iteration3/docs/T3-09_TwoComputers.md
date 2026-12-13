# T3-09: the JAR on two computers (plan, findings, and computer 1)

- **Task:** T3-09 (#146). Owner: Shafeek Saif. Reviewer: Rakan Ziyan (Iteration 3 plan, section 5).
- **SRS IDs:** NFR-10 (a runnable JAR, tested on at least two computers), NFR-21 (the same JAR on Windows and macOS, Java 17 or later), NFR-22 (data files relative to the program folder).
- **Depends on:** T3-07 (fat JAR and release ZIP). **Due:** 18/12.

This document is written early, on 09/12, for two reasons:
- the Iteration 2 problem with Hebrew-letter folders now has a known cause;
- the cause matters for the data files that T3-01 and T3-02 are about to add.

**Updated 13/12:**
- #159 (the fat JAR and the release script) is merged.
- The start-up checks 0–4 now run from a script on any Windows computer: `tools/t3_09_check_windows.ps1`.
- They were run on computer 1 with a trial ZIP of `iteration-3` (section 4a). The release candidate itself is built after the feature freeze, 17/12.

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

**Status 13/12:** points 2 and 3 are in the code.
- `Model/DataFolder` (#156, merged) finds `data/` from the folder of the program's own classes, through `getCodeSource()`, not from the working directory.
- `HistoryStore` (#158) names UTF-8 for every read and write.
- Point 4 was checked by Mohamed on 11/12 and 13/12 on the integrated JAR. `data/sharks.mv.db` was created in a folder named `משחק שרקים` (N3-05, 3(a)). It is checked again here on the release candidate.

## 4. Release-candidate check (after T3-07)

The ZIP is built once and its SHA-256 is recorded. That same file is copied to each computer (retrospective action 8). Each cell is filled with PASS, FAIL or "not run", and the date. Nothing is marked as run unless it was run.

**Checks 0–4 on Windows are run by a script.** It prints the table rows, with the time to the game window:

```
powershell -ExecutionPolicy Bypass -File tools\t3_09_check_windows.ps1 -Zip <path to iteration3_Sharks.zip> -Sha256 <published SHA-256> -OtherLetters
```

- **What it does:** it unzips the ZIP into new folders under `%TEMP%\sharks-t309`, one plain and one named `משחק שרקים`. It starts the game the way a double-click does (the Windows "open" action) and with `run.bat`, and waits for the window "Educational Ludo - Team Sharks".
- **When it fails:** another window, such as the Java launcher's "Unable to access jarfile" message, is recorded as a FAIL with its title.
- **Afterwards:** every Java process it started is closed. It deletes nothing.
- **The file:** plain ASCII, so Windows PowerShell 5.1 reads it the same under any code page.
- **`-OtherLetters`:** also uses a folder named `Тест_Ωμέγα`. On a Hebrew Windows this shows what an English Windows does with a Hebrew folder name.

| # | Check | Computer 1 | Computer 2 | macOS |
|---|---|---|---|---|
| 0 | Computer: OS, locale, ANSI code page, `java -version` | | | |
| 1 | SHA-256 of the copied ZIP equals the published one | | | |
| 2 | Unzip into a folder without Hebrew letters and double-click the JAR: the main menu opens (NFR-02 time) | | | |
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

## 4a. Trial run on computer 1, 13/12 (not the release candidate)

- **The trial ZIP:** `iteration-3` at `69306e5` (#159 merged), built with `tools/make_iteration3_zip.py`.
  - 225 files; the JAR is 2,975,510 bytes, a fat JAR with H2.
  - 741/741 tests passed in the staged copy.
  - SHA-256 `12ccd7321e398f76edbe97053e71ff2eec0de22a9b64c05ff259e9125aa106b3`.
- **The checks:** `tools/t3_09_check_windows.ps1`, run 6 times in Windows PowerShell 5.1, 5 of them with `-OtherLetters`.
  - Every PASS and FAIL was the same in all runs. The times are the range over the runs.
  - In one more run, a wrong `-Sha256` made check 1 FAIL, as it should.

| # | Check | Computer 1 (Shafeek), 13/12 |
|---|---|---|
| 0 | Computer | Windows 11 Home, build 26300; locale he-IL; ANSI code page **1255**; display 125%; Java 23.0.2 (the only JDK on it); a `.jar` opens with `javaw.exe -jar "%1"` |
| 1 | SHA-256 of the ZIP | PASS |
| 2 | Double-click the JAR, folder without Hebrew letters | PASS: game window in 0.88–1.03 s |
| 3 | `run.bat`, folder without Hebrew letters | PASS: 1.45–1.66 s |
| 4 | Folder `משחק שרקים`: `run.bat`, then a double-click | PASS: 1.42–1.56 s and 0.81–0.92 s |
| 4 (other letters) | Folder `Тест_Ωμέγα`: `run.bat`, then a double-click | `run.bat` PASS: 1.43–1.67 s. The double-click **fails as expected**: the window "Java Virtual Machine Launcher" opens instead of the game, as in section 2 |
| 5–10 | Playing, history, administrator, `data/` | **not run**: Game History (#165), the history file (#158), the database (#160) and the wiring (#169) are not merged yet. They are run on the release candidate |

- **The times** are measured from the start to the moment Windows reports the game's window with its title. They include the script's own polling every 50 ms. All are under the 2 s of NFR-02. `run.bat` is slower because it first starts `cmd`.
- **What 4 (other letters) means for computer 2:** on an English Windows (code page 1252), a double-click on the JAR in a Hebrew-named folder is expected to show the same launcher message, and `run.bat` to work. This is the known limit in N3-05, 3(a).
- **Java 17:** this computer has only Java 23, so the game window was not opened on Java 17 here. CI runs every test with Java 17 on Windows, macOS and Linux (#152). That includes `FatJarTest`, which loads the H2 driver from a copy of the JAR alone and runs a query. A computer with Java 17 installed would cover NFR-21's "Java 17 or later" by hand too.

## 5. Open questions for the team

- **Who has a Mac?** If nobody does, the report says macOS was **not verified** by hand. The CI job on `macos-latest` (#152) only shows that the code builds and its tests pass on macOS.
- **Which computer is computer 2?** Preferably one with an English Windows (code page 1252), for example Rakan's, so that check 4 covers the case that failed in Iteration 2. On that computer, the script above does checks 0–4 in under a minute.
- **Does any of us have Java 17 rather than a later version?** If so, that computer covers NFR-21's lower limit.
