# N3-05: Iteration 3 system report (source for `iteration3_report_Sharks`)

This continues the Iteration 1 and 2 report (`Iteration3/docs/N2-04_SystemReport.md`). It follows the same structure, 3(a) to 3(e), and covers only what Iteration 3 adds.

Each owner writes their own section. This version holds Mohamed's sections: the question database, the administrator login and question management. **Every status below is factual as of 19/12/2026, from GitHub:**
- **Implemented:** the code and tests exist on the PR branch named.
- **In review:** the PR waits for its required approval.
- **Merged:** the code is in `iteration-3`.
- **Locally integrated:** combined and tested in a separate worktree, not pushed.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Administrator login with PBKDF2 and lockout (Mohamed, T3-03) | yes, PR #154 | approved by Rakan on `584accb`; the predefined password was checked privately | **yes**, 14/12 |
| Encrypted H2 question database, seed, fallback (Mohamed, T3-01) | yes, PR #160 | changes requested by Rakan 13/12 (an edit could empty a level), fixed in `bf793c6`. After #154, GitHub reported a conflict caused by the history (several merge bases): `iteration-3` merged in on 14/12 (`728e835`), **approved again by Rakan**; CI green on 3 systems after GitHub's runner queue had cancelled its macOS check twice before it started | **yes**, 15/12 |
| Question management and Change Password (Mohamed, T3-04) | yes, PR #157 | approved by Shafeek and Rakan 13/12 on `ed39178`. On 15/12 #160 and `iteration-3` were merged in (`f1f4961`, then `64bbb3e`, no conflicts), and Shafeek approved again on `64bbb3e`; CI green on 3 systems | **yes**, 15/12 |
| `data/` next to the program (Mohamed, I3-11) | yes, PR #156 | Rakan approved | **yes**, 11/12 |
| Wiring into the running game: menu → login → questions; games use the database (D-E) | yes, PR #169 | Rakan's three conditions are met; it keeps `saved = false` for a second game in the same window (test added 14/12). Approved by Rakan on `1ee5918` (16/12); CI green on 3 systems. Merged before #167 with Shafeek's OK (17/12), since the two PRs share no file | **yes**, 17/12 (`852dfcd`) |
| Fat JAR with H2 (Rakan, T3-07) | yes, PR #159 | Mohamed approved | **yes**, 13/12 |
| Game history CSV (Rakan, T3-02) | yes, PR #158 | approved by Mohamed on `810707d` | **yes**, 14/12 |
| Game History screen (Shafeek, T3-05) | yes, PR #165 | retargeted after #158, approved again by Mohamed on `662e07d` | **yes**, 15/12 |
| 45 course questions, 15 per level (all, T3-08) | yes, PRs #157, #166, #167, #186 | #166 approved by Mohamed on `4a4329a` after Shafeek merged `iteration-3` in (the same patch as the reviewed `d0a6329`; course references checked against the lecture slides). #167 (Rakan's Q-043..Q-045) was approved on `598101a` against #166's branch; that approval was dismissed automatically by its retarget to `iteration-3` (17/12). Rakan merged `iteration-3` in (`add70b1`, no hand-resolved file, the same 4 files as `598101a`), CI green on 3 systems, approved by Shafeek. The workbook (#186): the game's 45 questions as the first sheet of `questions_Sharks.xlsx`, 0 differences from `CourseQuestions.all()` (checked by script), approved by Rakan. Merged: 45 questions, 15 per level, IDs and texts unique | #157 15/12; #166 17/12 (`048aee9`); #167 **yes**, 19/12 (`3543b4a`); #186 **yes**, 19/12 (`442973c`) |
| UI port, CI on 3 systems, deterministic animation test (Mohamed) | yes, PRs #151, #152, #153 | Shafeek approved | **yes**, 13/12 |
| Cards taller than the window scroll (Mohamed, T3-06) | yes, PR #155 | Shafeek approved | **yes**, 13/12 |
| Setup screen fits the smallest window (Mohamed, Task 03 layout) | yes, PR #179 | opened 14/12; CI failed on Linux and macOS (wider fonts than Segoe UI), fixed 15/12 (`9fdf3dc`) with sizes measured from the font and a test that also runs with Verdana; CI green on 3 systems; approved by Shafeek on `9fdf3dc` | **yes**, 15/12 |
| JAR on two computers, part 1: start-up checks as a script (Shafeek, T3-09) | yes, PR #175 | changes requested by Mohamed 14/12; fixed in `79260ed`; approved by Rakan and Mohamed (Mohamed also ran its self-test: 0 of 37 expectations failed) | **yes**, 15/12 |
| System report sections of Rakan and Shafeek (N3-05) | yes, PRs #168 and #174 | #168 approved by Mohamed on `5d8605c`; #174 retargeted 15/12, updated by Shafeek (`d2bdae6`), approved by Mohamed | **yes**, both 15/12 |
| Report statuses and the tests report (Mohamed, N3-05) | yes, PRs #170, #180, #183, #185 | #170 approved by Shafeek and Rakan; #180 approved by both on `f0b36ba`; #183 (Hebrew right-to-left runs in Word, A4, the restored Iteration 1 sentence, README for Iteration 3) approved by Shafeek on `c875617`; #185 (tests report on A4, question owners, bonus owners, statuses of 17/12) approved by Shafeek on `5da44c1` | **yes**, #170 15/12, #180 and #183 17/12 (`4db174b`, `ca0c225`), #185 18/12 (`c611538`) |
| Bonus "Tabletop Reef": 3D dice, piece motion, sound, accessibility, victory sequence (Mohamed, B6-B10) | yes, PRs #171, #172, #173, #176, #177 | all approved by Shafeek. #171 merged `iteration-3` in after #173 (`8fc1db5`): the one hand-resolved file, `DiceComponent.roll()`, keeps #173's ROLL sound for the regular die and #171's 3D roll; re-approved on `8fc1db5`. #176 carries the agreed R9 line since #178 (B11) was merged: with reduced motion a chat reaction fades in place instead of rising, with a test that failed first (`f99a60b`). #177 carries the agreed `VictorySoundTest` (one VICTORY sound per showing, with full and reduced motion). Both merged `iteration-3` in once more on 19/12 (`d19c99e`; #177 `1d11d35`, then `c2c171c` after #176 was merged), with no hand-resolved file, because GitHub saw two merge bases, reported a conflict and dismissed approvals (Shafeek's reviews). Each was re-approved by Shafeek on its final head | #172 13/12; #173 18/12 (`bfa6bc0`); #171 19/12 (`c886893`); #176 **yes**, 19/12 (`6b3d93f`); #177 **yes**, 19/12 (`cc828cb`) |
| Other bonuses (Mohamed): fair answer cards B4; smart question rotation | yes, PRs #163, #184 | #163 approved by Shafeek and by Rakan (as PO) on `a50adf1`; #184 approved by Shafeek on `1ba00cb` (with the old deck, 7 of its 14 tests fail). The Learning Loop (B3, #162), the answer-key audit (B5, #164) and the question-health indicator are deferred: not part of this release | #184 **yes**, 18/12 (`ea01e88`); #163 **yes**, 19/12 (`b7efe2b`) |

**Which results are which.** Every test result in this section comes from a PR branch, a local integration or the merged `iteration-3`, between 08/12 and 19/12. **None comes from the release candidate:** the release ZIP is built once after the last merge (T3-07), and that same file is checked and submitted (#149). This file is inside the ZIP, so the release candidate's commit, SHA-256 and the checks on each computer (T3-09) are not written here: they are on issue #146 and in the release part of the Word report. The numbers below are historical evidence, not release results.

**Merged `iteration-3`, 19/12 (every planned PR merged; not the release candidate):** at `cc828cb` (after #167, #171, #176, #177, #163 and #186), `test.sh` **996 tests: 995 passed, 0 failed, 1 skipped** (the opt-in admin-password test), the same count as the local trial of the whole chain. Its JAR, copied alone into a new folder: the database was created with **45 questions (15 per level)**; a trial administrator password logged in and was changed, and after a restart the old one failed and the new one worked; an added question and a finished Hard game were kept.

**Merged `iteration-3`, 17/12 (not the release candidate):** at `ca0c225` (after #166, #169, #180, #182 and #183), `test.sh` **895 tests: 894 passed, 0 failed, 1 skipped** (the opt-in admin-password test). Its JAR, copied alone into a new folder: the database was created with 42 questions (14 per level); a trial administrator password logged in and was changed, and after a restart the old one failed and the new one worked; an added question and a finished game were kept.

**Locally integrated, 15/12 (a trial, not the release candidate):** `iteration-3` at `61ecacb` with every open mandatory PR (#160, #157, #166, #167, #169, #174, #179) and the Tabletop Reef bonus PRs (#171, #173, #176, #177), in one worktree (`local/integration-15-12`, `e0beab7`, not pushed): `test.sh` **924 tests: 923 passed, 0 failed, 1 skipped**. Four of them are local only: the last commit, `e0beab7`, adds `VictorySoundTest` (one test with 4 cases: full and reduced motion, results shown once and twice), which needs #173 and is in no PR yet. With only the PR heads, the same merge gives 920 tests (919 passed, 1 skipped), as Shafeek reproduced on 15/12. Its JAR was copied alone into a new folder and started twice with a separate data folder: the encrypted database was created next to it with 45 questions; a test question added through the code and the administrator password set for the trial were both still there after the restart, as was the one finished game in `Game.csv`.

**Locally integrated, 13/12 (historical, not the release candidate):** every open Iteration 3 PR above, combined in one worktree (`79f3a9f`, not pushed): `test.sh` **887 passed, 1 skipped, 0 failed**. With the Tabletop Reef bonus PRs added (`local/studio-demo-reef`, not pushed): **907 passed, 1 skipped, 0 failed**. With every bonus as well (Learning Loop, fair answer cards, answer-key audit; `local/studio-demo-full`, not pushed, a demonstration only): **959 passed, 1 skipped, 0 failed**. That build also has two local-only changes that are in no PR: the answer statistics wired into the game, and six Learning Loop and audit tests limited to Q-001..Q-039, because Q-040..Q-045 have no explanation yet. The 39 Learning Loop explanations are AI-drafted and not yet reviewed by Mohamed. The skipped test is an opt-in check of the predefined password, which runs only when a team member provides it privately.

---

## 3(a) How to run the system, with libraries and versions (Iteration 3 additions)

- **Java:** 17 or later, as in Iteration 2.
- **New library:** H2 Database Engine **2.5.252**, which is embedded and pure Java. Rakan's build (#159) unpacks it into `EducationalLudo.jar`, so the JAR still runs on its own: `java -jar EducationalLudo.jar`, or by double-clicking it.
- **Data files:** the first time the questions or the administrator account are needed (the first game or the first login), the program creates `data/sharks.mv.db` **next to the JAR** (NFR-22). The file is encrypted with AES (NFR-18); the key is inside the program. It holds the questions and the administrator account (username, salt, PBKDF2 hash; never the password).
  - Checked on 11/12: the JAR was copied alone into a folder named `משחק שרקים`, which has Hebrew letters and a space. The database was created there, seeded with the questions, and survived a restart.
  - Checked again on 13/12 with the locally integrated JAR: `data/sharks.mv.db` is created next to it in the same kind of folder, and the menu, a Medium game, Game History, the login and Question Management open in the real window.
  - **Known limit (Shafeek and Rakan, #161):** on a computer whose Windows code page has no Hebrew letters (for example 1252, en-US), a double-click or `java -jar` with the full path cannot start the JAR from a Hebrew-named folder; `run.bat` works, because it starts the JAR by its relative name. On code page 1252, T3-09's trial on Rakan's computer (15/12, #146) confirmed it: `run.bat` started the game from `משחק שרקים`, and the double-click did not.
- **Administrator account:** the predefined credentials are given to the course staff separately (FR-52). They are not printed in this report.

## 3(b) Inputs (Iteration 3 additions)

| Screen | Input | Rules |
|---|---|---|
| Administrator login | username, password | both required; one general error message for any wrong pair (FR-53) |
| Question form | question text; 4 answers; the correct answer; level | text up to 600 characters, answers up to 120; the 4 answers must differ, whatever their case; exactly one correct answer; a level must be chosen (FR-58) |
| Change Password | current password; the new one twice | the current password must be right; the new one has at least 8 characters, a letter and a digit (NFR-16); the two copies must match |
| Question list | level filter: All, Easy, Medium, Hard | FR-62 |

## 3(c) Expected results in the different scenarios

| Scenario | Expected result |
|---|---|
| Right username and password | Question Management opens with every question: ID, text, level, correct answer (FR-51, FR-57) |
| Wrong username or password | "Incorrect username or password"; no hint which one is wrong (FR-53) |
| 3 wrong attempts in a row | login disabled for 30 s, with a countdown; the right password is refused until then (NFR-17) |
| Add or edit a valid question | saved to the database at once, selected in the list, used from the next game (FR-59, FR-61) |
| Invalid form | a message next to each wrong field; nothing saved; the form stays open with the text (FR-58) |
| Delete | asks for confirmation first (FR-60) |
| Delete when 30 questions remain, or the last question of a level | refused, with the reason (FR-60; a game needs every level) |
| Edit that moves the last question of a level to another level | refused in the form, with the reason; nothing changes (FR-34). Fixed 13/12 after Rakan's review |
| Change Password | after Save, only the new password logs in, also after a restart (FR-55). If the save fails, the old password stays and the dialog says so (NFR-11) |
| Log Out | back to the main menu; the session ends, and the screen cannot be reached without logging in again (FR-54) |
| Damaged database file | moved aside as `sharks.damaged-<time>.mv.db`, and a new one is seeded; the game still starts, and a warning names the kept file once (NFR-11, PR #169) |
| Two copies of the program use the database at the same moment | no lock is held between actions: each action opens its own connection and closes it (`SharksDatabase`), so a second copy can open the same file. Only if both use the file at the very same moment can one action fail; that action reports an error, and the file is **not** treated as damaged or moved aside. By design; no automated test runs two copies at once |
| Database unreadable at game start, or a level without questions | the game uses the built-in questions and shows a warning (NFR-11, PR #169) |

## 3(d) What the administrator can do

- Log in from **Question Management** on the main menu, and log out.
- See all questions, filter them by level, and add, edit and delete them.
- Change the administrator password.
- New and changed questions are asked from the **next** game.

The two figures are real-window captures (`java.awt.Robot`) of the locally integrated JAR of 14/12, a trial build, not the release candidate. That build had 42 questions; the trial added one test question, so the list says 43.

![Figure M-1: the administrator login, opened from Question Management on the main menu (trial build, 14/12)](images/N3-05_AdminLogin.png)

![Figure M-2: Question Management after login: the question list with the level filter, Add, Edit, Delete, Change Password and Log Out (trial build, 14/12)](images/N3-05_QuestionManagement.png)

## 3(e) How we tested it

- **Design:** Mohamed's share of the White Box, Black Box and JUnit tests is in `Iteration3/docs/T3-03_TestDesign.md`: 3 WB, 2 BB, and 15 JUnit tests on `AdminAuthenticator`, each with its actual result.
- **Automated, all actual runs:**
  - 86 JUnit tests by Mohamed across the classes listed in that document;
  - `Iteration3/test.sh` **820/820** with all open branches combined (11/12);
  - **805/805** on T3-04 with the wiring, including `AdminWorkflowTest`;
  - **96/96** question-related tests after the bank reached 39 questions.
- **End to end (`AdminWorkflowTest`, locally integrated):** through the real window and an encrypted database in a temporary folder:
  - log in, add, edit and delete a question;
  - change the password and log out;
  - restart: the questions and the new password are kept, and the old password fails;
  - a new game asks only the questions stored in the database.
- **On screen:** the login screen, Question Management and the Change Password dialog were captured from the real window with `java.awt.Robot` and checked by eye (11/12).
- **Real-window captures, 13/12:** 13 screens of the locally integrated JAR, taken with `java.awt.Robot` from a Hebrew-named folder and checked by eye.
- **Start-up times and the SRS (checked 14/12 against SRS 3.3):** NFR-01 is "the main menu shall appear within 5 seconds of starting the program"; NFR-02 is "the game board shall appear within 2 seconds of starting a game". So:
  - the time from starting the JAR to the game window belongs to **NFR-01**. T3-09's script (#175, merged 15/12) measured 0.81–1.67 s on computer 1 with a trial ZIP of 13/12. With trial ZIPs of `c19751c` (15/12): 1.18–1.29 s by double-click and 1.25–1.33 s with `run.bat` on computer 1 (Shafeek's), and 1.46–1.82 s on computer 2 (Rakan's, English Windows, code page 1252, Java 25; #146). These are Shafeek's figures from trial ZIPs, not the release candidate;
  - **NFR-02** is measured by the automated board-timing tests of Iteration 2 (T2-14), which still run in `test.sh`.
- **Setup screen on other systems (15/12):** `GameSetupLayoutTest` checks the smallest window (1006×593) and the standard one with 2, 3 and 4 players, with the computer's own font and again with every wider font installed (Verdana, DejaVu Sans, Helvetica Neue). It found the Linux and macOS failures of #179 on Windows, with Verdana, before the fix.

![Figure M-3: the setup screen at the smallest window, 1024x640, with 4 players: every number badge, name hint, counter and level card is whole (#179, 15/12)](images/N3-05_Setup_1024x640.png)
- **On two computers and on macOS (T3-09, Shafeek):** start-up trials passed on computer 1 and computer 2 (code page 1252) on 15/12, and a rehearsal on the planned release merge on 19/12, all with trial ZIPs. This file is inside the ZIP, so the release candidate's checks are not written here: they are on #146 and in the release part of the Word report. macOS is not checked by hand (Shafeek's known limitations).

## Known limitations (Mohamed's features)
- **The login lock** (3 failures → 30 s) is kept in memory: a restart of the program clears it. It uses a monotonic clock, so changing the computer's clock does not end it.
- **Wrong current passwords** in Change Password are not rate-limited; the dialog needs an open administrator session first.
- **An existing database is never re-seeded:** questions added to the program later (for example Q-040..Q-045) reach only a new `data/sharks.mv.db`. The administrator can add them through Question Management.
- **Two copies at once:** both can run, because no lock is held between actions. If both use the database at the very same moment, one action can fail with an error; the file is kept as it is. This is not covered by an automated test.
- **Answers that refer to other answers (B4, #163; Rakan's review, 19/12):** a question card shows its four answers in a random order. No question in the bank refers to another answer's position (checked for "all of the above", "none of", "A and B" and similar). But an administrator could add one through Question Management, and it would then read wrongly. Each answer should stand on its own.

---

_Rakan's sections (T3-02, T3-07) and Shafeek's (T3-05, and the JAR on two computers, T3-09) follow Mohamed's._

_AI assistance: this section was drafted with Claude Code for Mohamed from the repository, the PRs and actual test runs; Mohamed reviews it before it goes into the Word report._

---

# Rakan's sections: the game history (T3-02) and the fat JAR and release (T3-07)

**Owner:** Rakan Ziyan. Every status below is factual **as of 19/12/2026**. The terms (implemented, in review, merged) are the ones defined at the top of this report.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Game history CSV, saved at game over (Rakan, T3-02) | yes, PR #158 | changes requested 11/12; fixed 13/12 (`6c3ea29`); approved by Mohamed on `37f051d` (13/12) and again on `810707d` (14/12) after `iteration-3` was merged in; CI green on 3 systems | **yes**, 14/12 (`c19751c`) |
| Fat JAR with H2, release script (Rakan, T3-07) | yes, PR #159 | Mohamed approved 11/12 | **yes**, 13/12 |
| Game History screen (Shafeek, T3-05) | yes, PR #165 | approved by Mohamed 13/12, and again 15/12 after the retarget | **yes**, 15/12 (`076bde8`) |
| Course questions Q-043..Q-045 (Rakan, T3-08) | yes, PR #167 | approved by Mohamed 13/12; after the update and retarget, approved by Shafeek on `add70b1` (19/12); CI green on 3 systems | **yes**, 19/12 (`3543b4a`); the bank is 45 questions, 15 per level |

## 3(a) How to run the system (Rakan's additions)

- **One file to run.** `build.bat` / `build.sh` make `EducationalLudo.jar` as a **fat JAR**: the game and the H2 engine 2.5.252 in one file (NFR-10).
  - There is no `lib/` folder next to the JAR, and no class path to set. Start it with `run.bat` / `run.sh`, `java -jar EducationalLudo.jar`, or by double-clicking it.
  - Manifest: `Main-Class: Controller.Main` and `Multi-Release: true` (kept from H2).
  - Size: 2,961,960 bytes in the trial run on 11/12.
- **Libraries in `lib/`**, both unchanged from Maven Central, with their checksums and licences in `Iteration3/lib/README.md`:
  - `h2-2.5.252.jar` (SHA-1 `993ba74e…cad34b`): packed into the JAR;
  - `junit-platform-console-standalone-1.10.2.jar`: used only by `test.*`, not packed.
- **Java:** 17 or later. The game's classes are compiled with `--release 17`, and H2's classes are not newer (checked by `FatJarTest`).
- **The game history file:** `data/Game.csv` **next to the JAR** (NFR-22), in the same `data/` folder as the question database.
  - It is created on the first completed game.
  - Delete it to start an empty history. The `data/` folder is not versioned (`.gitignore`), so a local file never reaches the release ZIP.
- **Starting from a folder with Hebrew letters:**
  - `run.bat` works on every Windows computer we tested: it changes into its folder and starts the JAR by its relative name.
  - A double-click or `java -jar` with the full path works only on a computer whose Windows code page has Hebrew letters (1255).
  - On an en-US computer (code page 1252, Rakan's), the Java launcher fails before the game runs ("Unable to access jarfile"). This is a limit of the launcher, not of the game; it was the Iteration 2 failure.
  - Checking the JAR on a second computer is T3-09 (Shafeek).

## 3(b) Inputs (Rakan's additions)

There is no new input screen. The history is written from the game itself:

| Field in `Game.csv` | Comes from | Format |
|---|---|---|
| `gameID` | one more than the largest ID already in the file | 1, 2, 3, … |
| `difficulty` | the level chosen at setup | `easy`, `medium`, `hard`, lowercase as in the staff template |
| `timestamp` | the moment the game ended | `DD/MM/YYYY;HH:MM:SS` |
| `1st_place_name` … `4rd_place_name` | the final ranking | the players' names; the places of a 2- or 3-player game are left empty |
| `game_duration` | the game clock (FR-46) | `HH:MM:SS` |

The header row is the staff template's, **character for character**, including its own `4rd_place_name`. The file is written in UTF-8 with CRLF line endings, so Hebrew names stay readable. A name with a comma or a quote is quoted the standard CSV way (RFC 4180).

## 3(c) Expected results in the different scenarios (Rakan's additions)

| Scenario | Expected result |
|---|---|
| A game is played to the end | one row is appended to `data/Game.csv` **at once**, before the 1-second pause that leads to the results screen (FR-48, FR-63) |
| The players leave the board during that pause | the game stays saved; the results screen is not shown |
| A game is left before it ends | nothing is saved (FR-48 is about completed games) |
| `Game.csv` or `data/` does not exist | both are created, with the header row, on the next completed game |
| The file is empty, or holds only blank lines | it gets the header row first |
| The last line was saved without a line break (as in the staff template's example) | a line break is added first, so the new row starts on its own line |
| A row is damaged (wrong number of fields, bad date or level, missing players) | it is skipped and its line number is reported; the other rows load (NFR-12). The file is never rewritten, only appended to |
| A damaged row starts with a game ID | that ID is not given to a new game |
| The file cannot be written (read-only, locked) | the results screen still opens, followed by a warning that the game could not be saved (NFR-11) |
| The JAR is copied alone into a new folder | it starts and opens its H2 database; no other file is needed (T3-07) |

## 3(d) What the user can do (Rakan's additions)

- **Players:** every completed game is kept automatically. Nothing extra to do.
- **Viewing the history:** the Game History screen (Shafeek, T3-05, PR #165, merged 15/12) reads this file through `HistoryStore`, newest first, with a level filter.
- **The file can be opened in Excel** or a text editor: it follows the course template exactly.

## 3(e) How we tested it (Rakan's additions)

- **Design:** Rakan's share of the tests report is in `Iteration3/docs/N3-04_Tests_Rakan.md`:
  - 3 White Box tests, each with its control-flow graph as an image in `Iteration3/docs/images/` and the test case's path in blue;
  - 3 Black Box tests (FR-63, NFR-12, FR-48), with equivalence classes and boundaries;
  - the JUnit table for `HistoryStore`: 17 tests, each with its actual result.
- **Automated, actual runs:**
  - `HistoryStoreTest` **17/17**. They cover the staff template read and continued, Hebrew names, commas and quotes, damaged rows, IDs after a damaged row, a blank file, a missing file, and a thousand games;
  - `GameControllerTest`: a finished game is saved once; a game left early is not saved; a failed save still shows the results and then a warning; leaving during the game-over pause keeps the game;
  - `FatJarTest` **3/3**. It checks the manifest, the contents and the class versions, and that a copy of the JAR **alone** in a new folder whose name has a space finds the H2 driver and runs a query;
  - `Iteration3/test.sh` on #158: **740/740, 0 skipped** (13/12), and **768/768** after merging `iteration-3` in (14/12); on #159: **720/720**, with both `test.sh` and `test.bat`.
- **Regression tests checked against the old code:** the two tests added after the review of #158 (leaving during the pause; IDs after a damaged row) were run against the old behaviour and failed, exactly those two, and pass on the fix.
- **The release:**
  - `tools/make_iteration3_zip.py` builds `iteration3_Sharks.zip` from a clean `git archive` of a commit;
  - it builds the JAR, checks it, runs all the tests in the staged copy and stops if any fails, then prints the file count and the SHA-256;
  - trial run on #159: 218 files, JAR 2,961,960 bytes.
- **Manual playthrough (16/12, Rakan's computer):** a ZIP of `iteration-3` `2a902ac` (282 files, **891/892** in the staged copy, 1 opt-in skip), unzipped to a new folder:
  - a game left early from the board: **nothing saved**, no `data/` folder was created (FR-03, FR-63);
  - a full 2-player Easy game with Hebrew names, played to the end: Game History showed **1 game** (ID 1, Easy, 16/12/2026; 18:22:40, the two names, duration 00:13:00), and `data/Game.csv` had the template header and the row `1,easy,16/12/2026;18:22:40,עגכע,גכע,,,00:13:00`. The Hebrew letters are stored as UTF-8 (checked code point by code point);
  - **started with `java -jar`, not `run.bat`:** on this computer Avast quarantined `run.bat` when it was double-clicked, and then blocked running it from any folder. On 15/12, before that, the same `run.bat` passed checks 3, 4a and 4c here (T3-09). The file only changes to its folder and starts `javaw -jar EducationalLudo.jar`; this is a false positive. It is listed under known limitations.
- **Trial build before the cut-off (19/12):** `tools/make_iteration3_zip.py` on `iteration-3` `442973c` (after #167 and #186): 310 files, fat JAR with H2, Java 17 class files, **967/968** tests in the staged copy (1 opt-in skip), 0 failed.
- **The release candidate** is built **once**, from the last `iteration-3` commit before the release PR, and that same file is checked and submitted (rule on #149). Its commit, SHA-256 and the T3-09 results of every computer are in the release part of this report, which is generated after the checks, and on issue #146. This file is inside the ZIP, so it cannot name its own SHA-256.
- **Trial on computer 2 (15/12, not the release candidate):** Rakan's computer, Windows 11, en-US, ANSI code page **1252**, Java 25.0.1. A trial ZIP of `iteration-3` `c19751c` (248 files, **809/810** in the staged copy, 1 opt-in skip), checked with Shafeek's `tools/t3_09_check_windows.ps1` (#175, merged 15/12) and `-OtherLetters`; exit code 0:
  - `run.bat` from a plain folder, from `משחק שרקים` and from `Тест_Ωμέγα`: **PASS**, the game window in 1.46–1.68 s, still running 3 s later;
  - a double-click from a plain folder: **PASS**, 1.82 s;
  - a double-click from `משחק שרקים` or `Тест_Ωμέγα`: "FAIL, as expected": Java's launcher can't open a JAR whose path has letters code page 1252 doesn't have. This is the known limitation from Iteration 2: on such a computer, start the game with `run.bat`.

  The full table is on issue #146.

## Known limitations (Rakan's features)

- **An antivirus can block `run.bat`.** On one team computer (Avast), `run.bat` was quarantined as soon as it was double-clicked. Then start the game with a double-click on `EducationalLudo.jar`, or with `java -jar EducationalLudo.jar` from the program's folder. Both use the same JAR and the same `data/` folder.
- **A double-click on the JAR doesn't work from a folder whose name has letters the Windows code page lacks**, for example Hebrew letters on an English Windows (T3-09, row 4b). Then use `run.bat`, or a folder with an English name.
- **`Game.csv` has no byte-order mark**, as in the staff template. Notepad shows the Hebrew names correctly. Excel opened by a double-click may not; use Data → From Text/CSV with UTF-8.

_AI assistance: Rakan's sections were drafted with Claude Code for Rakan from the repository, the PRs and actual test runs; Rakan reviews them before they go into the Word report._

---

# Shafeek's sections: the Game History screen (T3-05) and the JAR on two computers (T3-09)

**Owner:** Shafeek Saif. Every status below is factual **as of 19/12/2026, evening**, from GitHub. The terms (implemented, in review, merged) are the ones defined at the top of this report.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Game History screen, newest first, level filter, damaged rows reported (Shafeek, T3-05) | yes, PR #165 | approved by Mohamed 13/12 on `d65fcde`, after it was updated onto #158; retargeted to `iteration-3` after #158 merged, and approved again by Mohamed 15/12 on `662e07d`; CI green on 3 systems | **yes**, 15/12 |
| Route from the main menu to the screen (Shafeek, T3-05, in Rakan's `NavigationController`, agreed on #158) | yes, in PR #165 | with #165 | **yes**, 15/12, with #165 |
| JAR on two computers, part 1: start-up checks 0–4 as a script, with a self-test (Shafeek, T3-09) | yes, PR #175 | changes requested by Mohamed 14/12, fixed in `79260ed`; approved by Rakan and Mohamed; CI green on 3 systems | **yes**, 15/12 |
| JAR on two computers, part 2: the release-candidate check on three computers (Shafeek, T3-09) | the procedure (`T3-09_TwoComputers.md`, section 4), this text and the README's start-up advice, in a docs-only PR opened 19/12 | in review (19/12) | before the release build, as #149 requires for anything in the ZIP. The check itself runs on the built ZIP; its results are on #146 and at the start of the final report (3(e) below) |

## 3(a) How to run the system (Shafeek's additions)

- **Nothing new to install or start.** The screen is part of the game and uses no new library. It opens from **Game History** on the main menu.
- **Where the games come from:** the screen reads `data/Game.csv` next to the JAR through Rakan's `HistoryStore` (T3-02). It is the same store the game saves to at game over.
  - The file is read again **every time the screen is shown**. A game that has just ended is listed at once, without a restart.
  - A `Game.csv` copied in by hand, for example the staff template's, is listed the same way.
- **Checked on 13/12 in the real window:**
  - the JAR built from #165 was in a folder named `משחק שרקים` (Hebrew letters and a space). It was loaded from inside that folder by its relative name, as `run.bat` does, and a scratch driver clicked through the real menu;
  - `data/Game.csv` had 7 rows in the staff template;
  - the screens were captured from the screen with `java.awt.Robot` (Figures S-1 and S-2).
- **Which way to start the game, by computer (T3-09).** The same JAR runs everywhere; only the way it is started can matter:
  - **Windows with Hebrew (code page 1255):** a double-click on `EducationalLudo.jar`, `run.bat`, or `java -jar EducationalLudo.jar`, from any folder.
  - **Windows without Hebrew** (for example English, code page 1252): `run.bat` from any folder. A double-click works only when the folder's path has no Hebrew letters (Rakan's 3(a); section 2 of `T3-09_TwoComputers.md`).
  - **An antivirus blocks `run.bat`:** `java -jar EducationalLudo.jar` from a Command Prompt in the program's folder (Rakan's known limitations).
  - **macOS:** `sh run.sh` or `java -jar EducationalLudo.jar` in Terminal. Not checked by hand: no Mac was available.
- **Checking a copy of the program (T3-09):** `tools/t3_09_check_windows.ps1` in the repository (not in the ZIP) checks a release ZIP on any Windows computer. It checks the ZIP's SHA-256, unzips it into new folders, starts the game by double-click and with `run.bat`, and saves its results to `t3_09_results.md`. The command is in section 4 of `T3-09_TwoComputers.md`.

## 3(b) Inputs (Shafeek's additions)

| Screen | Input | Rules |
|---|---|---|
| Game History | the level filter: All, Easy, Medium, Hard | one choice at a time. All is chosen at first, and a choice stays when the screen is shown again (FR-50) |
| Game History | **Main Menu** button | back to the main menu |

The data shown is the history file described in Rakan's 3(b). The screen never writes to it.

## 3(c) Expected results in the different scenarios (Shafeek's additions)

| Scenario | Expected result |
|---|---|
| Open Game History with completed games | one row per completed game, **newest first** (FR-49). The columns are those of the staff template: Game ID, Difficulty, Date & Time, 1st to 4th Place, Duration. The count reads "6 games" (Figure S-1) |
| Two games ended in the same second | the one with the higher game ID, saved later, comes first |
| A 2- or 3-player game | the unused places are shown as "–" |
| Hebrew names, or a name with a comma | shown as written (Figure S-1: `שפיק`, `Lee, Jr`) |
| Choose a level | only the games of that level, still newest first; the chip is highlighted and the count reads, for example, "2 of 6 games" (FR-50, Figure S-2) |
| Choose a level that has no games | "No completed Hard games yet." instead of an empty table |
| No completed games yet, or no `Game.csv` | "No completed games yet." |
| Damaged rows in the file | the valid rows are listed. A notice under the table names the skipped lines: "1 damaged row in the history file was skipped (line 5)." The first five line numbers are listed and the rest counted (NFR-12) |
| The file exists but cannot be read (an I/O error) | "The game history could not be read." The program keeps running, and Main Menu still works (NFR-11) |
| 1,000 games in the file | the screen opens in **267–300 ms** (5 runs, 12/12), far within the 2 s of NFR-06 |
| A game ends, then Game History is opened | the new game is the first row under All, and under its own level's filter. Under another level's filter it is not listed |

![Figure S-1: Game History, all levels, from a 7-row Game.csv with a damaged row on line 5](images/N3-05_GameHistory_all.png)

![Figure S-2: Game History filtered to Medium: 2 of 6 games, still newest first](images/N3-05_GameHistory_medium.png)

## 3(d) What the user can do (Shafeek's additions)

- **See every completed game**, newest first, with its level, end time, finishing order and duration.
- **Filter by level** (All, Easy, Medium, Hard) and go back to the main menu.
- **The screen only reads the history.** Games cannot be edited or deleted from it.
- **To start an empty history,** delete `data/Game.csv` (Rakan's 3(a)), but **copy or rename it first**, for example to `Game.backup.csv`. Deleting it removes every saved game, and there is no undo.

## 3(e) How we tested it (Shafeek's additions)

- **Design:** Shafeek's share of the tests report is in `Iteration3/docs/T3-05_TestDesign.md` (merged with #165):
  - 2 White Box tests: WB-S-01 on `GameHistoryQuery.games` and WB-S-02 on the empty-table message. Each has its control-flow graph as an image, with the test case's path in blue.
  - 3 Black Box tests: FR-49, FR-50 and NFR-06, with equivalence classes and boundaries.
  - The JUnit table for `GameHistoryQuery`: 12 tests, each with its actual result.
- **Automated, actual runs:**
  - `GameHistoryQueryTest` **12/12**, `GameRecordTest` **6/6** and `GameHistoryViewTest` **10/10**;
  - `NavigationControllerTest.gameHistoryOpensItsScreen`: the menu opens the screen on the store the game saves to, a real file with a damaged row lists two games and reports "line 3", and Main Menu goes back;
  - `Iteration3/test.sh` on #165: **769/769, 0 skipped** (13/12, after merging #158's review fixes). On 15/12, #165's last commit `662e07d` merged with `iteration-3` `c19751c`: **838 passed, 0 failed, 1 skipped**, and CI green on Windows, macOS and Linux before it merged;
  - after #165 merged, `iteration-3` at `7cbfa60` (15/12 evening, also with #160): **853 passed, 0 failed, 1 skipped**. The skipped test is the opt-in check of the predefined administrator password.
- **Do the tests find faults?** On 12/12, 14 faults were put into the code one at a time, and every one made at least one test fail (the table is in the test design).
- **NFR-06, end to end:** a `Game.csv` with 1,000 games was read, checked, sorted, laid out and painted in **267–300 ms** in 5 runs, each in a new JVM (Windows 11, JDK 23).
- **In the real window (13/12):** the JAR from #165 was started from a Hebrew-named folder and driven by component names; Figures S-1 and S-2 are its captures. Recorded results:
  - All: "6 games", with "1 damaged row in the history file was skipped (line 5).";
  - Medium: "2 of 6 games";
  - Main Menu: the menu is shown again.
- **T3-09, the JAR on two computers: checks 0–4 by a script.** The procedure is in `T3-09_TwoComputers.md`, section 4. `tools/t3_09_check_windows.ps1` (#175, merged 15/12) records the computer and compares the ZIP's SHA-256 with the published one. Then it starts the game in newly unzipped folders, by double-click and with `run.bat`: from a plain folder, from `משחק שרקים`, and with `-OtherLetters` from `Тест_Ωμέγα`.
  - A start passes only if the window "Educational Ludo - Team Sharks" appears within 20 s and the game is still running 3 s later, with no other window.
  - The script does not check the database: the program creates `data/sharks.mv.db` on first use (the first game or the administrator login), not at start-up. Checks 7–10 cover it by hand.
  - The script closes only the processes it started.
  - Its self-test (`tools/t3_09_selftest/`) checks 37 expectations on three stand-in releases: 0 failed, on Shafeek's computer and on Mohamed's (#175). The script's first version failed 24 of them, and those faults were fixed before it merged.
- **T3-09, checks 5–10 by hand:** a game at each level to the results screen; this screen after it (the new game first, the level filter); a restart that keeps the history and the questions; the administrator lock and a question change; and deleting `data/`.
- **T3-09 trials (15/12, a ZIP of `iteration-3` `c19751c`, not the release candidate):**
  - computer 1 (Shafeek: Windows 11, he-IL, code page 1255, Java 23): every start passed in 1.18–1.33 s. Only the double-click from `Тест_Ωμέγα` failed, as expected;
  - computer 2 (Rakan: Windows 11, en-US, code page 1252, Java 25): `run.bat` passed from all three folders in 1.46–1.68 s, and the double-click from the plain folder in 1.82 s. The double-click from `משחק שרקים` and from `Тест_Ωμέγα` failed, as expected (#146);
  - all the times are far under NFR-01's 5 s. These trials checked the start only, not this screen.
- **T3-09 rehearsal (19/12, computer 1, not the release candidate):** a ZIP of the planned release merge (`iteration-3` `442973c` with #176, #177 and #163; the same tree as `b7efe2b` with #177): 314 files, **995/996** tests in the staged copy (1 opt-in skip).
  - The script's exit code was 0: every start passed in 0.98–1.06 s, and only the double-click from `Тест_Ωμέγα` failed, as expected.
  - An earlier run the same evening with `-ExpectDatabase` failed checks 2–4, because the database is created on first use. So that option is not used for the release candidate (`T3-09_TwoComputers.md`, section 4a).
- **T3-09 on the release candidate:** Rakan builds it once from `iteration-3` (T3-07) and publishes its commit and SHA-256 on #146. That same file is checked and submitted. If anything in `Iteration3/` changes after it is built, it is built and checked again (agreed on #149). Checks 0–4 run on three computers:
  - 1, Shafeek's (code page 1255, Java 23);
  - 2, Rakan's (code page 1252, Java 25). There the game is also started with `java -jar` from a Command Prompt, because Avast blocks `run.bat`;
  - 3, Mohamed's (Java 17.0.17, the lower limit of NFR-21).
- **Where the release candidate's results are:** this file is inside the ZIP, and the ZIP is fixed before the checks run, so the results are not written here.
  - Each computer posts the table from its `t3_09_results.md` on #146.
  - The final report (`tools/make_iteration3_report_docx.py --final`) puts those tables and checks 5–10 under "Which results are which", at its start. It refuses to build unless at least two computers confirm the published SHA-256 with no unexpected failure.

## Known limitations (Shafeek's features)

- **One fixed order:** newest first. Clicking a column header does not sort by that column.
- **No search and no paging:** every game is in one scrolling table. Up to 1,000 games, the screen opens within the 2 s of NFR-06. Beyond 1,000, no time is promised.
- **The timestamp:** Date & Time is shown as `DD/MM/YYYY; HH:MM:SS`, for example `11/12/2026; 23:10:00`, as in the staff template's header. It is 24-hour time, read from the clock of the computer that saved the game, with no time zone. A history file copied from a computer in another time zone shows that computer's times. The file itself stores the same value without the space after ';' (`11/12/2026;23:10:00`).
- **macOS was not checked by hand (NFR-21).** No team member has a Mac. CI builds the code and runs every test on `macos-latest` with Java 17 (#152), but the JAR from the ZIP was never started on macOS.

_AI assistance: Shafeek's sections were drafted with Claude Code for Shafeek from the repository, the PRs and actual test runs; Shafeek reviewed them before they went into the Word report._
