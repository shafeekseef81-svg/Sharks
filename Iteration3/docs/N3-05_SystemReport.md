# N3-05: Iteration 3 system report (source for `iteration3_report_Sharks`)

This continues the Iteration 1 and 2 report (`Iteration3/docs/N2-04_SystemReport.md`). It follows the same structure, 3(a) to 3(e), and covers only what Iteration 3 adds.

Each owner writes their own section. This version holds Mohamed's sections: the question database, the administrator login and question management. **Every status below is factual as of 14/12/2026, from GitHub:**
- **Implemented:** the code and tests exist on the PR branch named.
- **In review:** the PR waits for its required approval.
- **Merged:** the code is in `iteration-3`.
- **Locally integrated:** combined and tested in a separate worktree, not pushed.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Encrypted H2 question database, seed, fallback (Mohamed, T3-01) | yes, PR #160 | changes requested by Rakan 13/12 (an edit could empty a level), fixed in `bf793c6`; **approved by Rakan 13/12**; merges after #154, which it contains | no |
| Administrator login with PBKDF2 and lockout (Mohamed, T3-03) | yes, PR #154 | Rakan reviewed; the predefined password was checked privately (`584accb`); Rakan's approval still waiting on 14/12 | no |
| Question management and Change Password (Mohamed, T3-04) | yes, PR #157 | changes requested by Shafeek and Rakan 12/12, fixed in `ed39178`; **approved by both 13/12**; merges after #160 | no |
| `data/` next to the program (Mohamed, I3-11) | yes, PR #156 | Rakan approved | **yes**, 11/12 |
| Wiring into the running game: menu → login → questions; games use the database (D-E) | yes, PR #169 (draft) | D-E approved in principle by Rakan 13/12; he reviewed `6efd7c2` the same day (his three conditions are met) and approves after the rebase onto `iteration-3`, once #157 and #165 have merged | no |
| Fat JAR with H2 (Rakan, T3-07) | yes, PR #159 | Mohamed approved | **yes**, 13/12 |
| Game history CSV (Rakan, T3-02) | yes, PR #158 | fixes pushed; **approved by Mohamed 13/12** on `37f051d`, but GitHub dismissed the approval automatically; on 14/12 the branch update that lets it be recorded is still to come | no |
| Game History screen (Shafeek, T3-05) | yes, PR #165 | **approved by Mohamed 13/12**, after it was updated onto #158; stacked on #158, so it is retargeted and approved again after #158 merges | no |
| 45 course questions, 15 per level (all, T3-08) | yes, PRs #157, #166, #167 | #157 and #167 approved; #166: changes requested 13/12 (exact course references; Q-042's source to be clarified against Lecture 01), no new push by 14/12. `iteration-3` has 36 questions; 40 is reached only when #157 and #166 merge | no |
| UI port, CI on 3 systems, deterministic animation test (Mohamed) | yes, PRs #151, #152, #153 | Shafeek approved | **yes**, 13/12 |
| Cards taller than the window scroll (Mohamed, T3-06) | yes, PR #155 | Shafeek approved | **yes**, 13/12 |
| JAR on two computers, part 1: start-up checks as a script (Shafeek, T3-09) | yes, PR #175 | changes requested by Mohamed 14/12 (a start that fails right after its window opens must not pass; the script must close only what it started; stop on a SHA-256 mismatch; a failure exit code) | no |
| System report sections of Rakan and Shafeek (N3-05) | yes, PRs #168 and #174 (#174 stacked on #168) | both approved by Mohamed (13/12 and 14/12); #168 has no CI run yet, and #174 is approved again after its retarget | no |
| Bonus "Tabletop Reef": 3D dice, piece motion, sound, accessibility, victory sequence (Mohamed, B6-B10) | yes, PRs #171, #172, #173, #176, #177 | #172 approved by Shafeek; **#171 and #173 re-approved by Shafeek 14/12**; #176 and #177: changes requested by Shafeek 14/12 (a control and the victory animation are cut off at an edge) | #172 **yes**, 13/12; the others no |

**Which results are which.** Every test result in this section comes from a PR branch or from a local integration, between 08/12 and 13/12. **None comes from the release candidate:** the release ZIP is built after the feature freeze (17/12, T3-07), and its checks on two computers (T3-09) are added here with their actual results. Until then, the numbers below are historical evidence, not release results.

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
- **Not yet done:** the release candidate, and the JAR on a second computer and on macOS (T3-09, Shafeek). Until then, NFR-10 and NFR-21 are reported as not verified for Iteration 3.

## Known limitations (Mohamed's features)
- **The login lock** (3 failures → 30 s) is kept in memory: a restart of the program clears it. It uses a monotonic clock, so changing the computer's clock does not end it.
- **Wrong current passwords** in Change Password are not rate-limited; the dialog needs an open administrator session first.
- **An existing database is never re-seeded:** questions added to the program later (for example Q-040..Q-045) reach only a new `data/sharks.mv.db`. The administrator can add them through Question Management.
- **Two copies at once:** both can run, because no lock is held between actions. If both use the database at the very same moment, one action can fail with an error; the file is kept as it is. This is not covered by an automated test.

---

_Sections still to be written by their owners: game history (Rakan, T3-02; Shafeek, T3-05) and the release checks (T3-07, T3-09)._

_AI assistance: this section was drafted with Claude Code for Mohamed from the repository, the PRs and actual test runs; Mohamed reviews it before it goes into the Word report._
