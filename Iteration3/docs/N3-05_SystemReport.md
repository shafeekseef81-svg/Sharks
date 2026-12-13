# N3-05: Iteration 3 system report (source for `iteration3_report_Sharks`)

This continues the Iteration 1 and 2 report (`Iteration3/docs/N2-04_SystemReport.md`). It follows the same structure, 3(a) to 3(e), and covers only what Iteration 3 adds.

Each owner writes their own section. This version holds Mohamed's sections: the question database, the administrator login and question management. **Every status below is factual as of 13/12/2026, evening:**
- **Implemented:** the code and tests exist on the PR branch named.
- **In review:** the PR waits for its required approval.
- **Merged:** the code is in `iteration-3`.
- **Locally integrated:** combined and tested in a separate worktree, not pushed.

| Feature (owner) | Implemented | Reviewed | Merged |
|---|---|---|---|
| Encrypted H2 question database, seed, fallback (Mohamed, T3-01) | yes, PR #160 | changes requested by Rakan 13/12 (an edit could empty a level), fixed in `bf793c6`; **approved by Rakan 13/12**; merges after #154, which it contains | no |
| Administrator login with PBKDF2 and lockout (Mohamed, T3-03) | yes, PR #154 | Rakan reviewed; the predefined password was checked privately (`584accb`); approval waiting | no |
| Question management and Change Password (Mohamed, T3-04) | yes, PR #157 | changes requested by Shafeek and Rakan 12/12, fixed in `ed39178`; **approved by both 13/12**; merges after #160 | no |
| `data/` next to the program (Mohamed, I3-11) | yes, PR #156 | Rakan approved | **yes**, 11/12 |
| Wiring into the running game: menu → login → questions; games use the database (D-E) | yes, PR #169 (draft) | D-E approved in principle by Rakan 13/12; PR review waiting | no |
| Fat JAR with H2 (Rakan, T3-07) | yes, PR #159 | Mohamed approved | **yes**, 13/12 |
| Game history CSV (Rakan, T3-02) | yes, PR #158 | fixes pushed; **approved by Mohamed 13/12** on `37f051d`; branch update requested so GitHub records the approval | no |
| Game History screen (Shafeek, T3-05) | yes, PR #165 | **approved by Mohamed 13/12**, after it was updated onto #158 | no |
| 45 course questions, 15 per level (all, T3-08) | yes, PRs #157, #166, #167 | #157 and #167 approved; #166: changes requested 13/12 (exact course references; Q-042's source to be clarified against Lecture 01) | no |
| UI port, CI on 3 systems, deterministic animation test (Mohamed) | yes, PRs #151, #152, #153 | Shafeek approved | **yes**, 13/12 |
| Cards taller than the window scroll (Mohamed, T3-06) | yes, PR #155 | Shafeek approved | **yes**, 13/12 |
| Bonus "Tabletop Reef": 3D dice, piece motion, sound, accessibility, victory sequence (Mohamed, B6-B10) | yes, PRs #171, #172, #173, #176, #177 | #172 approved by Shafeek; #173 approved, then the approval was dismissed when `iteration-3` was merged in (re-approval requested); #171 fixed after review; #176 and #177 waiting | #172 **yes**, 13/12; the others no |

**Locally integrated, 13/12:** every open Iteration 3 PR above, combined in one worktree (`79f3a9f`, not pushed): `test.sh` **887 passed, 1 skipped, 0 failed**. With the Tabletop Reef bonus PRs added (`local/studio-demo-reef`, not pushed): **907 passed, 1 skipped, 0 failed**. With every bonus as well (Learning Loop, fair answer cards, answer-key audit; `local/studio-demo-full`, not pushed, a demonstration only): **959 passed, 1 skipped, 0 failed**. That build also has two local-only changes that are in no PR: the answer statistics wired into the game, and six Learning Loop and audit tests limited to Q-001..Q-039, because Q-040..Q-045 have no explanation yet. The 39 Learning Loop explanations are AI-drafted and not yet reviewed by Mohamed. The skipped test is an opt-in check of the predefined password, which runs only when a team member provides it privately.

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
| Database locked by a second copy of the program | not treated as damaged; the action reports an error and nothing is lost |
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
- **Not yet done:** the JAR on a second computer and on macOS (T3-09, Shafeek). Until then, NFR-21 is reported as not verified.

## Known limitations (Mohamed's features)
- **The login lock** (3 failures → 30 s) is kept in memory: a restart of the program clears it. It uses a monotonic clock, so changing the computer's clock does not end it.
- **Wrong current passwords** in Change Password are not rate-limited; the dialog needs an open administrator session first.
- **An existing database is never re-seeded:** questions added to the program later (for example Q-040..Q-045) reach only a new `data/sharks.mv.db`. The administrator can add them through Question Management.
- **One copy of the program at a time:** a second copy finds the database locked; the action reports an error and nothing is lost.

---

_Sections still to be written by their owners: game history (Rakan, T3-02; Shafeek, T3-05) and the release checks (T3-07, T3-09)._

_AI assistance: this section was drafted with Claude Code for Mohamed from the repository, the PRs and actual test runs; Mohamed reviews it before it goes into the Word report._
