# T3-05 test design: Game History screen (Shafeek Saif)

This document holds Shafeek's share of the Assignment 6 tests, in the fields the brief requires and in the same layout as Mohamed's `T3-03_TestDesign.md`, so the SM can merge the shares into `iteration3_tests_Sharks`.
- **White Box:** 2 tests (proposed split 3/3/2; pending team approval).
- **Black Box:** 3 tests (proposed split 2/3/3).
- **JUnit:** the 12 unit tests of the chosen class, `GameHistoryQuery`.

The code under test is on branch `feature/shafeek/T3-05-game-history`, stacked on T3-02 (#158): `Iteration3/src/Model/GameHistoryQuery.java`, `GameRecord.java` (shared with T3-02) and `Iteration3/src/View/GameHistoryView.java`. The screen reads Rakan's `HistoryStore`.

**Status of every test below: designed and automated as JUnit.**

**Runs (all actual):**
- 09/12/2026: all passed, `Iteration3/test.sh` 744/744 (before the shared `GameRecord`).
- 12/12/2026: all passed again on the branch rebased on T3-02, `Iteration3/test.sh` **766/766**, 0 skipped, 0 aborted.
- 13/12/2026: all passed again after merging #158's review fixes (`37f051d`), `Iteration3/test.sh` **769/769**, 0 skipped, 0 aborted.

The "Actual result" lines below come from the 12/12 run; the 13/12 run gave the same results.

---

## White Box

### WB-S-01: the games of one level, newest first

- **Description:** asked for the Medium games, the query keeps the two Medium games of a five-game history and skips the other three.
- **Code under test:** `GameHistoryQuery.games`, lines 47–52, and `shows`, lines 74–76, which `games` calls for every game. It has 4 logical operations, within the brief's limit of 5: `level == null` in `games`, the loop over the games, and `level == null || difficulty == level` in `shows`. The listing writes line 51 in two parts.

```java
47  public List<GameRecord> games(Difficulty level) {
48      if (level == null) {                                        // D1
49          return newestFirst;                                     // N1
50      }
51      return newestFirst.stream().filter(r -> shows(r, level))   // D2 (loop: another game?), then D3a/D3b
                .toList();                                          // N4 (return the kept games)
52  }

74  public static boolean shows(GameRecord game, Difficulty level) {
75      return level == null || game.difficulty() == level;         // D3a || D3b -> N2 (keep) / N3 (skip)
76  }
```

- **Control-flow graph:**

```mermaid
flowchart TD
    D1{"D1: level == null?"} -- T --> N1["N1: return every game"]
    D1 -- F --> D2{"D2: another game?"}
    D2 -- T --> D3a{"D3a: level == null?"}
    D3a -- T --> N2["N2: keep the game"]
    D3a -- F --> D3b{"D3b: game's level == level?"}
    D3b -- T --> N2
    D3b -- F --> N3["N3: skip the game"]
    N2 --> D2
    N3 --> D2
    D2 -- F --> N4["N4: return the kept games"]
```

![Control-flow graph of WB-S-01](images/WB-S-01_games.png)

_The image is the same graph, for the Word report: the test case's path is in blue (nodes and edges), the other edges are grey. Drawn by `images/draw_wb_graphs_t305.py`, sized to fit a page (at 15 cm wide, 13.2 cm tall)._

- **Coverage type:** branch coverage. This test covers **D1-F, D2-T (5 times), D2-F, D3a-F, D3b-T and D3b-F**.
  - D1-T is covered by JU-S-04 (`games(null)`).
  - D3a-T cannot be reached through `games`, because a null level returns at D1 before the loop. It is reached through `count(null)` (JU-S-04) and `shows(game, null)` (JU-S-12).
  - Together, the three tests cover every feasible edge.
- **Test case:**
  - **Input:** the five games of JU-S-01: 1001 Easy (01/12), 1002 Medium (02/12), 1003 Hard (03/12), 1004 Medium (04/12) and 1005 Easy (05/12). They are given in a mixed order. Then call `games(MEDIUM)`.
  - **Expected output:** `[1004, 1002]`.
  - **Path:** D1 (F) → [D2 (T) → D3a (F) → D3b → N2 or N3] × 5, keeping 1004 and 1002 and skipping 1005, 1003 and 1001 → D2 (F) → N4.
- **Actual result:** `[1004, 1002]`. **Pass.**
- **Developer:** Shafeek Saif.
- **Automated as:** JU-S-06.

### WB-S-02: the message shown instead of an empty table

- **Description:** a history with one Easy game, filtered to Hard, shows "No completed Hard games yet." instead of an empty table.
- **Code under test:** `GameHistoryView.emptyMessage`, lines 266–274. It has 3 logical operations: `readFailed`, `filter == null` and `query.isEmpty()`, joined by `||`.

```java
266  private String emptyMessage() {
267      if (readFailed) {                                        // D1
268          return "The game history could not be read.";        // N1
269      }
270      if (filter == null || query.isEmpty()) {                 // D2a || D2b
271          return "No completed games yet.";                    // N2
272      }
273      return "No completed " + filter.label() + " games yet."; // N3
274  }
```

- **Control-flow graph:**

```mermaid
flowchart TD
    D1{"D1: history could not be read?"} -- T --> N1["N1: 'could not be read'"]
    D1 -- F --> D2a{"D2a: no level chosen?"}
    D2a -- T --> N2["N2: 'No completed games yet.'"]
    D2a -- F --> D2b{"D2b: history empty?"}
    D2b -- T --> N2
    D2b -- F --> N3["N3: 'No completed (level) games yet.'"]
```

![Control-flow graph of WB-S-02](images/WB-S-02_emptyMessage.png)

_The image is the same graph, for the Word report: the test case's path is in blue (nodes and edges), the other edges are grey. Drawn by `images/draw_wb_graphs_t305.py`, sized to fit a page (at 15 cm wide, 11.4 cm tall)._

- **Coverage type:** branch coverage, with each condition of the `||` taken both ways. This test covers **D1-F, D2a-F and D2b-F**.
  - D1-T is covered by `GameHistoryViewTest.anUnreadableHistory`.
  - D2a-T is covered by `emptyStates` (empty history, All).
  - D2b-T is covered by `emptyStates` (empty history, Hard). This design found that this edge had no test, so the check was added.
  - Together, the tests give 100% branch coverage of `emptyMessage`.
- **Test case:**
  - **Input:** the screen's source holds one game, 1001, Easy, 01/12/2026. The screen is shown, and then the Hard chip is chosen (`setFilter(HARD)`).
  - **Expected output:** the table is hidden, the message reads "No completed Hard games yet.", and the Easy chip would show the table again.
  - **Path:** D1 (F) → D2a (F) → D2b (F) → N3.
- **Actual result:** the message card is shown with "No completed Hard games yet."; with Easy chosen, the table is shown again. **Pass.**
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.emptyStates`.

---

## Black Box

### BB-S-01: completed games, newest first (FR-49)

- **Description:** the Game History screen lists the completed games with the newest first, in the columns of the history template.
- **Requirement (SRS FR-49, full text):** "The system shall allow players to view previously completed games, newest first, through the Game History screen."
- **Equivalence classes:**

| Input condition | Valid classes | Invalid classes |
|---|---|---|
| Number of completed games | EC1: none · EC2: one · EC3: two or more | – |
| End times of the games | EC4: all different · EC5: two or more in the same second | – |
| A row of the history file | EC6: a valid record | EC7: a damaged row: not listed, and the screen reports its line number (NFR-12) |

- **Test case:**
  - **Input:** five games saved oldest first: 1001 Easy 01/12, 1002 Medium 02/12, 1003 Hard 03/12, 1004 Medium 04/12 and 1005 Easy 05/12, each at 20:15:00, with 2 to 4 players. Open the screen.
  - **Expected output:** the rows are 1005, 1004, 1003, 1002, 1001. The first row is Easy, "05/12/2026; 20:15:00", with Rakan, Noa and Mohamed, an empty 4th place shown as "–", and the duration 00:33:25. The count reads "5 games".
  - **Class of each input value:** five games → **EC3**; five different times → **EC4**; all records valid → **EC6**.
- **Actual result:** rows 1005, 1004, 1003, 1002, 1001; the first row as expected; "5 games". **Pass.**
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.newestFirstInTheTemplateColumns`. The other classes are covered elsewhere: EC1 by `emptyStates`, EC5 by JU-S-02, and EC7 by `GameHistoryViewTest.damagedRowsAreReported` and `NavigationControllerTest.gameHistoryOpensItsScreen` (a real file with a damaged row on line 3: two games listed, "line 3" reported).

### BB-S-02: filter by level (FR-50)

- **Description:** choosing a level shows only the games of that level, still newest first.
- **Requirement (SRS FR-50, full text):** "The Game History screen should allow filtering games by difficulty level."
- **Equivalence classes:**

| Input condition | Classes |
|---|---|
| Level chosen | EC1: All · EC2: a level that has games · EC3: a level that has no games |
| History | EC4: empty · EC5: not empty |

- **Test case:**
  - **Input:** the five games of BB-S-01; click the Medium chip.
  - **Expected output:** the rows are 1004 and 1002, newest first; the count reads "2 of 5 games"; the Medium chip is selected.
  - **Class of each input value:** Medium → **EC2**; five games → **EC5**.
- **Actual result:** rows 1004 and 1002; "2 of 5 games"; Medium selected. **Pass.**
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.theChipsFilterByLevel`, which also covers EC1 and Hard with one game. EC3 and EC4 are covered by `emptyStates`.

### BB-S-03: the history opens within 2 seconds for 1,000 games (NFR-06)

- **Description:** with 1,000 completed games in the history file, the screen opens within 2 seconds.
- **Requirement (SRS NFR-06, full text):** "Saving a game shall take at most 1 second; Game History shall open within 2 seconds for up to 1,000 games." This test covers the second part. Saving a game belongs to T3-02 (`HistoryStoreTest`).
- **Equivalence classes:**

| Input condition | Classes |
|---|---|
| Number of games in the history | EC1: 0 · EC2: 1 to 1,000 (must open within 2 s) · EC3: more than 1,000 (no time is promised) |

- **Test case:**
  - **Input:** a `Game.csv` in the staff template with 1,000 games, 1001 to 2000, a minute apart, with the levels in turn and 2 to 4 players. Open the screen end to end: `HistoryStore.load` reads and checks the file, the query sorts it, and the screen is laid out at 1264×721 and painted.
  - **Expected output:** all 1,000 rows, game 2000 first, no damaged-row notice, in under 2,000 ms.
  - **Class of each input value:** 1,000 games → **EC2**, at its upper boundary.
- **Actual result:** 267–300 ms in 5 runs, each in a new JVM (Windows 11, JDK 23, 12/12/2026), with all 1,000 rows and game 2000 first. **Pass.** (On 09/12, from memory without the file: 230–260 ms.)
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.opensWithinTwoSecondsForAThousandGames`.

---

## JUnit: the chosen class `GameHistoryQuery` (`test/Model/GameHistoryQueryTest.java`)

All 12 tests ran on 09/12/2026 and again on 12/12/2026. "Actual value" is what the run produced.

| Test ID | Description | Expected value | Actual value | Result | Developer |
|---|---|---|---|---|---|
| JU-S-01 | Newest first, from a mixed order (FR-49) | `[1005, 1004, 1003, 1002, 1001]` | as expected | pass | Shafeek Saif |
| JU-S-02 | Same second: the higher game ID first (FR-49) | `[1007, 1006, 1005]` | as expected | pass | Shafeek Saif |
| JU-S-03 | The time decides the order, not the ID (FR-49) | 1009 (one second later) before 1010 | as expected | pass | Shafeek Saif |
| JU-S-04 | No level chosen: every game (FR-50) | 5 games, `count(null)` = 5 | as expected | pass | Shafeek Saif |
| JU-S-05 | One level: only its games (FR-50) | Easy `[1005, 1001]`, Hard `[1003]`, Medium only Medium | as expected | pass | Shafeek Saif |
| JU-S-06 | One level, still newest first (FR-49, FR-50) | Medium `[1004, 1002]` | as expected | pass | Shafeek Saif |
| JU-S-07 | A level without games (FR-50) | Hard: empty list, count 0; history not empty | as expected | pass | Shafeek Saif |
| JU-S-08 | Empty history | `isEmpty()`, no games, every count 0 | as expected | pass | Shafeek Saif |
| JU-S-09 | Level counts add up | Easy 2 + Medium 2 + Hard 1 = 5 | as expected | pass | Shafeek Saif |
| JU-S-10 | The query keeps its own copy | 5 games after the caller clears its list; returned lists cannot be changed | as expected | pass | Shafeek Saif |
| JU-S-11 | A missing history or game is refused (NFR-11) | `NullPointerException` for null and for a null game | as expected | pass | Shafeek Saif |
| JU-S-12 | The filter rule (FR-50) | no level → shown; own level → shown; other level → hidden | as expected | pass | Shafeek Saif |

**Supporting tests, not counted in the 10+:**
- `GameRecordTest` (6): blank places, finishing order, the copy of the places, damaged places, damaged fields, and the text formats of SRS 3.6.
- `GameHistoryViewTest` (10): template columns, chips, re-reading on show, empty states, unreadable history, the damaged-row notice (NFR-12), Main Menu, the painted pills, the smallest window, and NFR-06 from a 1,000-game file.
- `NavigationControllerTest.gameHistoryOpensItsScreen` (1): the menu opens the screen on the store the game saves to, and Main Menu goes back.

**Do the tests find faults?** On 12/12, 14 faults were put into the code one at a time, and each one failed at least one test (run over `GameHistoryQueryTest`, `GameRecordTest`, `GameHistoryViewTest`, `HistoryStoreTest`, `NavigationControllerTest` and `GameControllerTest`, 64 tests):

| Fault put into the code | Tests that failed |
|---|---|
| oldest first instead of newest first | 10 |
| no tie-break on the game ID | JU-S-02 |
| no level chosen shows nothing | 11 |
| the filter shows every level | 8 |
| the returned list can be changed | JU-S-10 |
| no check for a name after an empty place (`GameRecord`) | 2: `GameRecordTest`, `HistoryStoreTest` |
| a one-player game accepted (`GameRecord`) | 3: `GameRecordTest`, `HistoryStoreTest` (2) |
| the history is not read again on show | 9 |
| the filter is reset on show | 1: re-reading on show |
| a failing source is not caught | 1: the NFR-11 test |
| the place columns are shifted by one | 1: the template columns |
| the damaged-row notice is never shown | 2: the NFR-12 screen test and the menu test |
| the menu shows the old Iteration 3 notice again | 1: `gameHistoryOpensItsScreen` |
| the screen reads another store than the game saves to | 1: `gameHistoryOpensItsScreen` |

AI assistance: Claude (Anthropic) helped write this code, its tests and this document (SRS R-8, SDP [9]). Shafeek reviews every test and must be able to explain each one.
