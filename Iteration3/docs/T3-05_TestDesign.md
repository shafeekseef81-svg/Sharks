# T3-05 test design: Game History screen (Shafeek Saif)

This document holds Shafeek's share of the Assignment 6 tests, in the fields the brief requires. It is material for `iteration3_tests_Sharks`, and the SM reviews it before it goes into the report.
- **White Box:** 2 tests (proposed split 3/3/2; pending team approval).
- **Black Box:** 3 tests (proposed split 2/3/3).
- **JUnit:** the 12 unit tests of the chosen class, `GameHistoryQuery`.

The code under test is on branch `feature/shafeek/T3-05-game-history`: `Iteration3/src/Model/GameHistoryQuery.java`, `GameRecord.java` and `Iteration3/src/View/GameHistoryView.java`.

**Status of every test below: designed and automated as JUnit. All passed on 09/12/2026 (`Iteration3/test.sh`: 744/744, 0 skipped, 0 aborted).**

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

- **Coverage type:** branch coverage. This test covers **D1-F, D2-T (5 times), D2-F, D3a-F, D3b-T and D3b-F**.
  - D1-T is covered by JU-S-04 (`games(null)`).
  - D3a-T cannot be reached through `games`, because a null level returns at D1 before the loop. It is reached through `count(null)` (JU-S-04) and `shows(game, null)` (JU-S-12).
  - Together, the three tests cover every feasible edge.
- **Test case:**
  - **Input:** the five games of JU-S-01: 1001 Easy (01/12), 1002 Medium (02/12), 1003 Hard (03/12), 1004 Medium (04/12) and 1005 Easy (05/12). They are given in a mixed order. Then call `games(MEDIUM)`.
  - **Expected output:** `[1004, 1002]`.
  - **Path:** D1 (F) → [D2 (T) → D3a (F) → D3b → N2 or N3] × 5, keeping 1004 and 1002 and skipping 1005, 1003 and 1001 → D2 (F) → N4.
- **Developer:** Shafeek Saif.
- **Automated as:** JU-S-06.

### WB-S-02: the message shown instead of an empty table

- **Description:** a history with one Easy game, filtered to Hard, shows "No completed Hard games yet." instead of an empty table.
- **Code under test:** `GameHistoryView.emptyMessage`, lines 217–225. It has 3 logical operations: `readFailed`, `filter == null` and `query.isEmpty()`, joined by `||`.

```java
217  private String emptyMessage() {
218      if (readFailed) {                                        // D1
219          return "The game history could not be read.";        // N1
220      }
221      if (filter == null || query.isEmpty()) {                 // D2a || D2b
222          return "No completed games yet.";                    // N2
223      }
224      return "No completed " + filter.label() + " games yet."; // N3
225  }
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

- **Coverage type:** branch coverage, with each condition of the `||` taken both ways. This test covers **D1-F, D2a-F and D2b-F**.
  - D1-T is covered by `GameHistoryViewTest.anUnreadableHistory`.
  - D2a-T is covered by `emptyStates` (empty history, All).
  - D2b-T is covered by `emptyStates` (empty history, Hard). This design found that this edge had no test, so the check was added.
  - Together, the tests give 100% branch coverage of `emptyMessage`.
- **Test case:**
  - **Input:** the screen's source holds one game, 1001, Easy, 01/12/2026. The screen is shown, and then the Hard chip is chosen (`setFilter(HARD)`).
  - **Expected output:** the table is hidden, the message reads "No completed Hard games yet.", and the Easy chip would show the table again.
  - **Path:** D1 (F) → D2a (F) → D2b (F) → N3.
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
| A game in the history | EC6: a valid record | EC7: a damaged record: not shown (NFR-12; the file is read by T3-02) |

- **Test case:**
  - **Input:** five games saved oldest first: 1001 Easy 01/12, 1002 Medium 02/12, 1003 Hard 03/12, 1004 Medium 04/12 and 1005 Easy 05/12, each at 20:15:00, with 2 to 4 players. Open the screen.
  - **Expected output:** the rows are 1005, 1004, 1003, 1002, 1001. The first row is Easy, "05/12/2026; 20:15:00", with Rakan, Noa and Mohamed, an empty 4th place shown as "–", and the duration 00:33:25. The count reads "5 games".
  - **Class of each input value:** five games → **EC3**; five different times → **EC4**; all records valid → **EC6**.
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.newestFirstInTheTemplateColumns`. The other classes are covered elsewhere: EC1 by `emptyStates`, EC5 by JU-S-02 and EC7 by `GameRecordTest`.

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
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.theChipsFilterByLevel`, which also covers EC1 and Hard with one game. EC3 and EC4 are covered by `emptyStates`.

### BB-S-03: the history opens within 2 seconds for 1,000 games (NFR-06)

- **Description:** with a history of 1,000 completed games, the screen opens within 2 seconds.
- **Requirement (SRS NFR-06, full text):** "Saving a game shall take at most 1 second; Game History shall open within 2 seconds for up to 1,000 games." This test covers the second part. Saving a game belongs to T3-02.
- **Equivalence classes:**

| Input condition | Classes |
|---|---|
| Number of games in the history | EC1: 0 · EC2: 1 to 1,000 (must open within 2 s) · EC3: more than 1,000 (no time is promised) |

- **Test case:**
  - **Input:** 1,000 games, 1001 to 2000, a minute apart, with the levels in turn and 2 to 4 players. Open the screen: read the games, sort them, lay out the screen at 1264×721 and paint it.
  - **Expected output:** all 1,000 rows, game 2000 first, in under 2,000 ms.
  - **Actual output:** 230–260 ms in 5 runs, each in a new JVM (Windows 11, 09/12/2026).
  - **Class of each input value:** 1,000 games → **EC2**, at its upper boundary.
- **Developer:** Shafeek Saif.
- **Automated as:** `GameHistoryViewTest.opensWithinTwoSecondsForAThousandGames`.
- **Limit:** the games come from memory. Reading the CSV file is part of T3-02, and it is measured end to end once the history store is merged.

---

## JUnit: the chosen class `GameHistoryQuery` (`test/Model/GameHistoryQueryTest.java`)

All 12 tests ran on 09/12/2026. "Actual value" is what the run produced.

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
- `GameRecordTest` has 6 tests: blank places, order, stripping, damaged places, damaged fields and the text formats of SRS 3.6.
- `GameHistoryViewTest` has 9 tests: template columns, chips, re-reading on show, empty states, unreadable history, Main Menu, the painted pills, the smallest window and NFR-06.

**Do the tests find faults?** 11 faults were put into the code one at a time, and each one failed at least one test:

| Fault put into the code | Tests that failed |
|---|---|
| oldest first instead of newest first | 9 |
| no tie-break on the game ID | JU-S-02 |
| no level chosen shows nothing | 6 |
| the filter shows every level | 8 |
| no check for a name after a blank place | GameRecordTest |
| a one-player game accepted | GameRecordTest |
| the history is not read again on show | 1 |
| the filter is reset on show | 1 |
| the returned list can be changed | JU-S-10 |
| a failing source is not caught | the NFR-11 test |
| the place columns are shifted by one | 3 |
