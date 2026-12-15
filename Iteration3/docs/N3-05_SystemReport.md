# N3-05: Iteration 3 system report (source for `iteration3_report_Sharks`)

This continues the Iteration 1 and 2 report (`Iteration3/docs/N2-04_SystemReport.md`). It follows the same structure, 3(a) to 3(e), and covers only what Iteration 3 adds.

Each owner writes their own section. This version holds Mohamed's sections: the question database, the administrator login and question management. **Every status below is factual as of 15/12/2026, from GitHub:**
- **Implemented:** the code and tests exist on the PR branch named.
- **In review:** the PR waits for its required approval.
- **Merged:** the code is in `iteration-3`.
- **Locally integrated:** combined and tested in a separate worktree, not pushed.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Administrator login with PBKDF2 and lockout (Mohamed, T3-03) | yes, PR #154 | approved by Rakan on `584accb`; the predefined password was checked privately | **yes**, 14/12 |
| Encrypted H2 question database, seed, fallback (Mohamed, T3-01) | yes, PR #160 | changes requested by Rakan 13/12 (an edit could empty a level), fixed in `bf793c6`. After #154, GitHub reported a conflict caused by the history (several merge bases): `iteration-3` merged in on 14/12 (`728e835`), **approved again by Rakan**; CI green on 3 systems after GitHub's runner queue had cancelled its macOS check twice before it started | **yes**, 15/12 |
| Question management and Change Password (Mohamed, T3-04) | yes, PR #157 | approved by Shafeek and Rakan 13/12 on `ed39178`. On 15/12 #160 and `iteration-3` were merged in (`f1f4961`, no conflicts), so both approvals must be given again | no |
| `data/` next to the program (Mohamed, I3-11) | yes, PR #156 | Rakan approved | **yes**, 11/12 |
| Wiring into the running game: menu → login → questions; games use the database (D-E) | yes, PR #169 (draft) | Rakan's three conditions are met; it keeps `saved = false` for a second game in the same window (test added 14/12). It is updated and marked ready after #157 and #166 merge | no |
| Fat JAR with H2 (Rakan, T3-07) | yes, PR #159 | Mohamed approved | **yes**, 13/12 |
| Game history CSV (Rakan, T3-02) | yes, PR #158 | approved by Mohamed on `810707d` | **yes**, 14/12 |
| Game History screen (Shafeek, T3-05) | yes, PR #165 | retargeted after #158, approved again by Mohamed on `662e07d` | **yes**, 15/12 |
| 45 course questions, 15 per level (all, T3-08) | yes, PRs #157, #166, #167 | #166 approved on `d0a6329` (course references checked against the lecture slides); #167 approved again on `598101a` after Rakan resolved its conflict with #166. In the local integration: 45 questions, 15 per level, no duplicate text, and the workbook's T3-08 sheet matches the code (0 differences). `iteration-3` still has 36 questions until #157, #166 and #167 merge | no |
| UI port, CI on 3 systems, deterministic animation test (Mohamed) | yes, PRs #151, #152, #153 | Shafeek approved | **yes**, 13/12 |
| Cards taller than the window scroll (Mohamed, T3-06) | yes, PR #155 | Shafeek approved | **yes**, 13/12 |
| Setup screen fits the smallest window (Mohamed, Task 03 layout) | yes, PR #179 | opened 14/12; CI failed on Linux and macOS (wider fonts than Segoe UI), fixed 15/12 (`9fdf3dc`) with sizes measured from the font and a test that also runs with Verdana; CI green on 3 systems; re-review requested | no |
| JAR on two computers, part 1: start-up checks as a script (Shafeek, T3-09) | yes, PR #175 | changes requested by Mohamed 14/12; fixed in `79260ed`; approved by Rakan and Mohamed (Mohamed also ran its self-test: 0 of 37 expectations failed) | **yes**, 15/12 |
| System report sections of Rakan and Shafeek (N3-05) | yes, PRs #168 and #174 | #168 approved by Mohamed on `5d8605c`; #174 retargeted 15/12 and waits for a push by Shafeek, so its CI can run, then for approval | #168 **yes**, 15/12; #174 no |
| Report statuses and the tests report (Mohamed, N3-05) | yes, PR #170 | approved by Shafeek and Rakan | **yes**, 15/12 |
| Bonus "Tabletop Reef": 3D dice, piece motion, sound, accessibility, victory sequence (Mohamed, B6-B10) | yes, PRs #171, #172, #173, #176, #177 | all approved by Shafeek; #176 and #177 after their fixes (`0bcb46b`, `35094c8`). They are merged only after the mandatory PRs | #172 **yes**, 13/12; the others no |

**Which results are which.** Every test result in this section comes from a PR branch or from a local integration, between 08/12 and 13/12. **None comes from the release candidate:** the release ZIP is built after the feature freeze (17/12, T3-07), and its checks on two computers (T3-09) are added here with their actual results. Until then, the numbers below are historical evidence, not release results.

**Locally integrated, 15/12 (a trial, not the release candidate):** `iteration-3` at `61ecacb` with every open mandatory PR (#160, #157, #166, #167, #169, #174, #179) and the Tabletop Reef bonus PRs (#171, #173, #176, #177), in one worktree (`local/integration-15-12`, `e0beab7`, not pushed): `test.sh` **924 tests: 923 passed, 0 failed, 1 skipped**. Its JAR was copied alone into a new folder and started twice with a separate data folder: the encrypted database was created next to it with 45 questions; a test question added through the code and the administrator password set for the trial were both still there after the restart, as was the one finished game in `Game.csv`.

**Locally integrated, 13/12 (historical, not the release candidate):** every open Iteration 3 PR above, combined in one worktree (`79f3a9f`, not pushed): `test.sh` **887 passed, 1 skipped, 0 failed**. With the Tabletop Reef bonus PRs added (`local/studio-demo-reef`, not pushed): **907 passed, 1 skipped, 0 failed**. With every bonus as well (Learning Loop, fair answer cards, answer-key audit; `local/studio-demo-full`, not pushed, a demonstration only): **959 passed, 1 skipped, 0 failed**. That build also has two local-only changes that are in no PR: the answer statistics wired into the game, and six Learning Loop and audit tests limited to Q-001..Q-039, because Q-040..Q-045 have no explanation yet. The 39 Learning Loop explanations are AI-drafted and not yet reviewed by Mohamed. The skipped test is an opt-in check of the predefined password, which runs only when a team member provides it privately.

---

## 3(a) How to run the system, with libraries and versions (Iteration 3 additions)

- **Java:** 17 or later, as in Iteration 2.
- **New library:** H2 Database Engine **2.5.252**, which is embedded and pure Java. Rakan's build (#159) unpacks it into `EducationalLudo.jar`, so the JAR still runs on its own: `java -jar EducationalLudo.jar`, or by double-clicking it.
- **Data files:** on the first start, the program creates `data/sharks.mv.db` **next to the JAR** (NFR-22). The file is encrypted with AES (NFR-18); the key is inside the program. It holds the questions and the administrator account (username, salt, PBKDF2 hash; never the password).
  - Checked on 11/12: the JAR was copied alone into a folder named `משחק שרקים`, which has Hebrew letters and a space. The database was created there, seeded with the questions, and survived a restart.
  - Checked again on 13/12 with the locally integrated JAR: `data/sharks.mv.db` is created next to it in the same kind of folder, and the menu, a Medium game, Game History, the login and Question Management open in the real window.
  - **Known limit (Shafeek and Rakan, #161):** on a computer whose Windows code page has no Hebrew letters (for example 1252, en-US), a double-click or `java -jar` with the full path cannot start the JAR from a Hebrew-named folder; `run.bat` works, because it starts the JAR by its relative name. Our checks so far ran on code page 1255. The second computer is T3-09 (Shafeek).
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
  - the time from starting the JAR to the game window belongs to **NFR-01**. T3-09's script (#175, under review) measured 0.81–1.67 s on computer 1 with a trial ZIP of 13/12, not the release candidate (Shafeek's figures);
  - **NFR-02** is measured by the automated board-timing tests of Iteration 2 (T2-14), which still run in `test.sh`.
- **Setup screen on other systems (15/12):** `GameSetupLayoutTest` checks the smallest window (1006×593) and the standard one with 2, 3 and 4 players, with the computer's own font and again with every wider font installed (Verdana, DejaVu Sans, Helvetica Neue). It found the Linux and macOS failures of #179 on Windows, with Verdana, before the fix.
- **Not yet done:** the release candidate, and the JAR on a second computer and on macOS (T3-09, Shafeek). Until then, NFR-10 and NFR-21 are reported as not verified for Iteration 3.

## Known limitations (Mohamed's features)
- **The login lock** (3 failures → 30 s) is kept in memory: a restart of the program clears it. It uses a monotonic clock, so changing the computer's clock does not end it.
- **Wrong current passwords** in Change Password are not rate-limited; the dialog needs an open administrator session first.
- **An existing database is never re-seeded:** questions added to the program later (for example Q-040..Q-045) reach only a new `data/sharks.mv.db`. The administrator can add them through Question Management.
- **Two copies at once:** both can run, because no lock is held between actions. If both use the database at the very same moment, one action can fail with an error; the file is kept as it is. This is not covered by an automated test.

---

_Sections still to be written by their owners: the Game History screen (Shafeek, T3-05) and the check on a second computer (Shafeek, T3-09). Rakan's sections (T3-02, T3-07) follow Mohamed's._

_AI assistance: this section was drafted with Claude Code for Mohamed from the repository, the PRs and actual test runs; Mohamed reviews it before it goes into the Word report._

---

# Rakan's sections: the game history (T3-02) and the fat JAR and release (T3-07)

**Owner:** Rakan Ziyan. Every status below is factual **as of 14/12/2026**. The terms (implemented, in review, merged) are the ones defined at the top of this report.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Game history CSV, saved at game over (Rakan, T3-02) | yes, PR #158 | changes requested 11/12; fixed 13/12 (`6c3ea29`); Mohamed approved `37f051d` 13/12. The approval was dismissed when `iteration-3` moved; `iteration-3` merged in 14/12 (`810707d`), re-approval pending | no |
| Fat JAR with H2, release script (Rakan, T3-07) | yes, PR #159 | Mohamed approved 11/12 | **yes**, 13/12 |
| Game History screen (Shafeek, T3-05) | yes, PR #165, stacked on #158 | Mohamed approved 13/12 | no (waits for #158) |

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
- **Viewing the history:** the Game History screen (Shafeek, T3-05, PR #165) reads this file through `HistoryStore`, newest first, with a level filter.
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
- **Not yet done:**
  - a manual playthrough with `run.bat` that checks the row in `data/Game.csv`;
  - the final ZIP, which is built **once**, from the merged `iteration-3`, at release (N3-06);
  - the JAR on a second computer (T3-09, Shafeek). Part 1, the check script and a trial on computer 1, is in PR #175 (in review).

  These will be added here with their actual results.

_AI assistance: Rakan's sections were drafted with Claude Code for Rakan from the repository, the PRs and actual test runs; Rakan reviews them before they go into the Word report._
