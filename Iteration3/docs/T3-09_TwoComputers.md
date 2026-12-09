# T3-09: the JAR on two computers (plan and early findings)

- **Task:** T3-09 (#146). Owner: Shafeek Saif. Reviewer: Rakan Ziyan. The owner and reviewer are pending team approval.
- **SRS IDs:** NFR-10 (a runnable JAR, tested on at least two computers), NFR-21 (the same JAR on Windows and macOS, Java 17 or later), NFR-22 (data files relative to the program folder).
- **Depends on:** T3-07 (fat JAR and release ZIP). **Due:** 18/12.

This document is written early, on 09/12, for two reasons:
- the Iteration 2 problem with Hebrew-letter folders now has a known cause;
- the cause matters for the data files that T3-01 and T3-02 are about to add.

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

## 4. Release-candidate check (after T3-07)

The ZIP is built once and its SHA-256 is recorded. That same file is copied to each computer (retrospective action 8). Each cell is filled with PASS, FAIL or "not run", and the date. Nothing is marked as run unless it was run.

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

## 5. Open questions for the team

- **Who has a Mac?** If nobody does, the report says macOS was **not verified** by hand. The CI job on `macos-latest` (#152) only shows that the code builds and its tests pass on macOS.
- **Which computer is computer 2?** Preferably one with an English Windows (code page 1252), for example Rakan's, so that check 4 covers the case that failed in Iteration 2.
