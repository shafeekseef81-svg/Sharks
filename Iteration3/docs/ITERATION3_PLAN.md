# Iteration 3 plan (Assignment 6)

Team Sharks. Prepared 08/12/2026 by Mohamed Zereny, Scrum Master in Iteration 3 (retrospective `Iteration2/docs/N2-07_Retrospective.md`, section 5), for the Iteration 3 planning meeting (task N3-01).
**This is a proposal:** the team split (section 5) and the open decisions (section 8) are confirmed or changed at the planning meeting.
Sources:
- the Assignment 6 brief (`Exercise6-Iter3.pdf`, published 07/12/2026);
- the SRS (`Assignment3_Prototype/Sharks_SRS.pdf`) and SDP 5.2.1;
- the Iteration 2 retrospective.

Claude (Anthropic) helped draft this plan, as recorded in SRS R-8 and SDP [9]; the team reviews and decides it.

**Submission: 20/12/2026 23:59.**

## 1. What Assignment 6 requires

| # | Deliverable | Required name |
|---|---|---|
| 1 | Source that compiles and runs from a run file. **The game runs from a JAR; a JAR that does not work gets 0.** The game's questions must be in a **database**, and the JUnit tests must be in the code. | folder `iteration3_Sharks` |
| 2 | Scrum report of the iteration. **Same file, continued.** | `iteration3_scrumReport_Sharks` |
| 3 | System report (Word or PDF): a. how to run it; b. inputs; c. expected results in different scenarios; d. what the player can do; e. how we tested it. **Continue the Iteration 1 + 2 report.** | `iteration3_report_Sharks` |
| 4 | Tests report (Word or PDF): White Box, Black Box and JUnit results (section 6) | `iteration3_tests_Sharks` |

Other requirements:
- **Code:** every View screen works, and the full game flow works: login, questions, winner, every level, everything in the project description.
- **Questions:** complete the bank to **40** original questions from the course topics (development methods, requirements, surveys, architecture, testing, maintenance). Question files are compared with other groups' and with earlier years'.
- **Grading:** the group grade covers working, complete code, test quality, and the reports and their consistency. The personal grade covers personal contribution to the code and development, **including the questions**; the quality of personal tests; and participation in meetings and teamwork.

## 2. Roles

| Member | Iteration 3 role |
|---|---|
| Mohamed Zereny | Scrum Master + Developer |
| Rakan Ziyan | Product Owner + Developer |
| Shafeek Saif | Developer |

## 3. Scope: what Iteration 2 left for Iteration 3

| Story | SRS IDs | State after Iteration 2 |
|---|---|---|
| US-3.1 Game history | FR-48, FR-49, FR-50 (optional), FR-63, NFR-06, NFR-09 (Singleton), NFR-12 | Not implemented; the menu option opens a notice |
| US-3.2 Secure administrator login | FR-02, FR-51–FR-55, FR-65, NFR-15–NFR-17 | Not implemented |
| US-3.3 Question management in a database | FR-56–FR-62, FR-64, NFR-18 | 36 questions hard-coded in `Model/CourseQuestions` |
| US-3.4 One stable JAR | NFR-10, NFR-21, NFR-22 | Windows only; no dependencies yet |

## 4. Technical decisions (proposed)

- **Database: H2, embedded, in file mode, encrypted with `CIPHER=AES`.**
  - It is pure Java, so one JAR runs on Windows and macOS with no server (NFR-21).
  - Its AES file encryption satisfies NFR-18, with the key inside the program.
  - It holds two tables: `questions` (FR-64) and `admin` (username, salt, hash; FR-65).
  - The database file is `data/` in the program folder (NFR-22). If it is missing, it is created and seeded. If it is damaged, the game still starts with the built-in questions (NFR-11).
  - The SRS 3.1.3 sentence "no database" is updated (SRS v1.1), because the brief now requires one.
- **History: CSV**, with the staff template's header in order (FR-63). It is managed by a **Singleton** `HistoryStore` (NFR-09).
- **Login:** salted PBKDF2 with `javax.crypto`; 3 failures lock the login for 30 s; one general error message (NFR-16, NFR-17, FR-53).
- **One fat JAR.** `build.*` unpacks the H2 JAR into the game JAR, so `java -jar EducationalLudo.jar` needs nothing else.
- **`GameModel`** gets a constructor that takes the `QuestionBank`; the old constructor stays (a change request to the owner).
- **The draft PRs #132 and #134** edited `Iteration2/`. They are ported onto `Iteration3/` as new PRs, and the old ones are closed with links. PR #133 duplicates #134 and is closed.

## 5. Tasks (proposed owners)

Feature branches come from `iteration-3`, and PRs go into `iteration-3`, stacked at most one level. Rule tests are written by a member other than the code author.

| ID | Task | Owner | Reviewer(s) | Depends on | Due |
|---|---|---|---|---|---|
| N3-01 | Iteration 3 setup: `Iteration3/` copy, this plan, labels, issues | Mohamed | Rakan | – | 09/12 |
| N3-02 | Port #132 (NFR-05/NFR-03 timing, widget tests) and #134 (UI redesign, piece chat) | Mohamed | Shafeek | N3-01 | 09/12 |
| N3-03 | CI: GitHub Actions runs `test.sh` and builds the JAR on every PR | Mohamed | Shafeek | N3-01 | 10/12 |
| T3-01 | Question database: H2 repository, seed, fallback, validation, `GameModel` bank injection (FR-56, FR-61, FR-64, NFR-18) | Mohamed | Rakan, Shafeek | N3-01 | 11/12 |
| T3-02 | `HistoryStore` Singleton, CSV record, save at game over (FR-48, FR-63, NFR-06, NFR-12) | Rakan | Mohamed | N3-01 | 11/12 |
| T3-03 | Admin authentication and login screen (FR-02, FR-51–FR-54, FR-65, NFR-15–NFR-17) | Mohamed | Rakan, Shafeek | T3-01 | 12/12 |
| T3-04 | Question management screen (FR-57–FR-62) | Mohamed | Shafeek | T3-03 | 14/12 |
| T3-05 | Game History screen, newest first, level filter (FR-49, FR-50) | Shafeek | Mohamed | T3-02 | 14/12 |
| T3-06 | Scrolling for cards taller than the window (open item from #100) | Mohamed | Shafeek | N3-02 | 14/12 |
| T3-07 | Fat JAR in `build.*` and `test.*`; release ZIP with SHA-256 | Rakan | Mohamed | T3-01 | 15/12 |
| T3-08 | Bank at ≥40 questions: each member writes original questions | All | All | T3-01 | 15/12 |
| T3-09 | JAR on two computers; macOS if available (NFR-10, NFR-21) | Shafeek | Rakan | T3-07 | 18/12 |
| N3-04 | Tests report: 8 White Box, 8 Black Box, JUnit tables | All | SM | T3-04 | 19/12 |
| N3-05 | System report and Scrum report (continued files) | All, SM edits | PO | all | 19/12 |
| N3-06 | Release PR `iteration-3` → `main` | SM | All three approve | all | 19/12 |

## 6. Tests required by the brief

**White Box: 8 in total.** The brief also says each partner designs 2. Proposed split:
- Mohamed 3, Rakan 3, Shafeek 2.
- Each test documents the Test ID, description, code fragment, control-flow graph, coverage type (statement or branch) and edges covered, one test case (input, expected output, graph path), and the developer.

**Black Box: 8 in total.** Proposed split:
- Mohamed 2, Rakan 3, Shafeek 3.
- Each test documents the Test ID, description, full requirement text, equivalence classes, one test case, the class of each input, and the developer.

The brief recommends choosing code or requirements with at most 5 logical operations.

**JUnit:** each member chooses one class and writes **at least 10** distinct tests for it. The results go in the table:

| Test ID | Description | Expected | Actual | Result | Developer |
|---|---|---|---|---|---|

Proposed classes:
- Mohamed: `AdminAuthenticator`.
- Rakan: `HistoryStore`.
- Shafeek: his choice.

Only tests that were actually run are reported as run. Proposed, manual and automated tests are labelled separately.

## 7. Schedule

| Date | Milestone |
|---|---|
| 09/12 | Planning meeting: split and decisions agreed; N3-01..N3-03 |
| 11/12 | Question database and history store merged |
| 14/12 | All screens merged |
| 15/12 | Fat JAR, 40 questions |
| 17/12 | **Feature freeze**; manual Easy/Medium/Hard playthroughs, admin and history flows |
| 18/12 | Release-candidate JAR tested on two computers |
| 19/12 | Reports final, release PR, ZIP and SHA-256 |
| 20/12 | Buffer; submission |

## 8. Decisions for the planning meeting

1. **H2 with AES** as the database, adding `lib/h2-*.jar` and making the build a fat JAR (Rakan owns `build.*`).
2. **"Login" in the brief** is read as the SRS administrator login; there are no player accounts. Ask the course staff if unsure.
3. **The task split** in section 5, and the White Box / Black Box split in section 6.
4. **Change requests:** a `GameModel` constructor with a `QuestionBank`; the `NavigationController` routes to login, question management and history; the history save in `GameController`.
5. **How many new questions each member writes**, and which topics.
