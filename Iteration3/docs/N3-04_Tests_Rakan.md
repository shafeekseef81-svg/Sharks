# N3-04 Tests report: Rakan's part (White Box, Black Box, JUnit)

Developer: **Rakan Ziyan**. Code: T3-02 (`HistoryStore`, `GameController.gameOver` / `finishGame`), PR #158, after the fixes for Mohamed's review.
Plan split (ITERATION3_PLAN.md, section 6): Rakan designs **3 White Box** and **3 Black Box** tests, and **10+ JUnit**
tests for one class (`HistoryStore`).

Every test case below is also run by a JUnit test, named in its row, so its actual result is reproducible with
`test.bat` / `./test.sh`.

---

## White Box

### WB-R1: appending a row to the history file (`HistoryStore.append`)

**Description:** decides what is written before the new row and how: a blank file (missing, empty, or only a BOM and
blank lines) gets the header and is replaced; a file whose last line has no line break (edited by hand, like the
staff template) gets one first; otherwise the row is only appended.

**Code fragment** (`Iteration3/src/Model/HistoryStore.java`, lines 199–215); logical operations: `!= null`, `blank`,
`!`, `blank ? :` (4):

```java
private void append(GameRecord record) throws IOException {
    Path folder = file.getParent();                                   // N1
    if (folder != null) {                                             // N2
        Files.createDirectories(folder);                              // N3
    }
    StringBuilder out = new StringBuilder();                          // N4
    boolean blank = isBlank();                                        // N4
    if (blank) {                                                      // N5
        out.append(HEADER).append(NEWLINE);                           // N6
    } else if (!endsWithLineBreak()) {                                // N7
        out.append(NEWLINE);                                          // N8
    }
    out.append(format(record)).append(NEWLINE);                       // N9
    Files.writeString(file, out, UTF_8, CREATE,
            blank ? TRUNCATE_EXISTING                                 // N10 -> N11
                  : APPEND);                                          //     -> N12
}                                                                     // N13 (exit)
```

**Control-flow graph:**

```mermaid
flowchart TD
    N1 -->|E1| N2
    N2 -->|E2 T| N3
    N2 -->|E3 F| N4
    N3 -->|E4| N4
    N4 -->|E5| N5
    N5 -->|E6 T| N6
    N5 -->|E7 F| N7
    N6 -->|E8| N9
    N7 -->|E9 T| N8
    N7 -->|E10 F| N9
    N8 -->|E11| N9
    N9 -->|E12| N10
    N10 -->|E13 T| N11
    N10 -->|E14 F| N12
    N11 -->|E15| N13
    N12 -->|E16| N13
```

![Control-flow graph of WB-R1](images/WB-R1_append.png)

_The image is the same graph, for the Word report: the test case's path is in blue (nodes and edges), the other edges are grey. Drawn by `images/draw_wb_graphs.py`, sized to fit a page (at 15 cm wide, at most 19 cm tall)._

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N2 | |
| E2 / E3 | N2 → N3 / N4 | the path has a folder: T / F |
| E4, E5 | N3 → N4, N4 → N5 | |
| E6 / E7 | N5 → N6 / N7 | the file is blank: T / F |
| E8 | N6 → N9 | |
| E9 / E10 | N7 → N8 / N9 | the last line has no line break: T / F |
| E11, E12 | N8 → N9, N9 → N10 | |
| E13 / E14 | N10 → N11 / N12 | blank: replace the file / append |
| E15, E16 | N11 → N13, N12 → N13 | |

**Coverage type:** branch coverage. This test case covers the branch that only a hand-edited file reaches (E7 then
E9), which the other tests do not.

**Edges covered by the test case:** E1, E2, E4, E5, E7, E9, E11, E12, E14, E16.

**Test case:**

| Input | Expected output | Path in the graph |
|---|---|---|
| `data/Game.csv` holds the staff template exactly: the header, CRLF, then `1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04` **without** a last line break. Save: Hard, 11/12/2026 09:05:07, `Mor, Noy, Safa, Muhammed`, `01:05:04`. | A CRLF is added after `01:05:04`, then the row `2,hard,11/12/2026;09:05:07,Mor,Noy,Safa,Muhammed,01:05:04` and CRLF. The header is not written again; game ID 2. | N1 → N2 → N3 → N4 → N5 → N7 → N8 → N9 → N10 → N12 → N13 |

**Actual:** as expected (JUnit `HistoryStoreTest.readsTheStaffTemplate`, passed).

---

### WB-R2: quoting a name for CSV (`HistoryStore.escape`)

**Description:** a field is written as it is, unless it has a comma or a double quote; then it is quoted and its quotes
are doubled (RFC 4180), so a player's name cannot break the row.

**Code fragment** (`Iteration3/src/Model/HistoryStore.java`, lines 253–259); logical operations: `< 0`, `&&`, `< 0` (3):

```java
private static String escape(String field) {
    String oneLine = field.replace('\r', ' ').replace('\n', ' ');     // N1
    if (oneLine.indexOf(',') < 0                                      // N2
            && oneLine.indexOf('"') < 0) {                            // N3
        return oneLine;                                               // N4
    }
    return '"' + oneLine.replace("\"", "\"\"") + '"';                 // N5
}
```

**Control-flow graph:**

```mermaid
flowchart TD
    N1 -->|E1| N2
    N2 -->|E2 T: no comma| N3
    N2 -->|E3 F: comma| N5
    N3 -->|E4 T: no quote| N4
    N3 -->|E5 F: quote| N5
```

![Control-flow graph of WB-R2](images/WB-R2_escape.png)

_The image is the same graph, for the Word report: the test case's path is in blue (nodes and edges), the other edges are grey. Drawn by `images/draw_wb_graphs.py`, sized to fit a page (at 15 cm wide, at most 19 cm tall)._

**Coverage type:** branch (condition) coverage. This case makes the first condition true and the second false: a
name without a comma but with a quote. Only such a name reaches E5.

**Edges covered by the test case:** E1, E2, E5.

**Test case:**

| Input | Expected output | Path in the graph |
|---|---|---|
| `Ann "A"` (no comma, two quotes) | `"Ann ""A"""` | N1 → N2 → N3 → N5 |

**Actual:** as expected; the row holds `"Ann ""A"""` and reads back as `Ann "A"` (JUnit
`HistoryStoreTest.commaAndQuoteInNames`, passed).

---

### WB-R3: game over: save at once, results after the pause (`GameController.gameOver`, `finishGame`)

**Description:** at game over the clock stops and the game is saved to the history at once, at most once. The results
open after a 1-second pause, unless the players left the board during it; the saved game is kept either way
(review of #158). If the save failed, a warning follows the results (NFR-11).

**Code fragment** (`Iteration3/src/Controller/GameController.java`, lines 363–369, 376–383, and the check in `later`,
lines 401–408); logical operations: `saved ? :`, `==`, `!= null` (3):

```java
private void gameOver() {
    stopClock();                                                      // N1
    String duration = GameClock.format(model.clock().elapsedMillis()); // N1
    String failure = saved ? null                                     // N2 -> N3
                           : saveToHistory(duration);                 //    -> N4
    saved = true;                                                     // N5
    later(GAME_OVER_DELAY_MS, () -> finishGame(duration, failure));   // N5
}
// in later(...), after the pause:  if (game == generation)          // N6: the board was not left
private void finishGame(String duration, String failure) {
    stop();                                                           // N7
    nav.showResults(model.ranking(), model.difficulty(), duration);   // N7
    if (failure != null) {                                            // N8
        nav.info("Game History", "The game could not be saved ...",   // N9
                Icons.Type.WARNING);
    }
}                                                                     // N10 (exit)
```

**Control-flow graph:**

```mermaid
flowchart TD
    N1 -->|E1| N2
    N2 -->|E2 T: already saved| N3
    N2 -->|E3 F: not saved yet| N4
    N3 -->|E4| N5
    N4 -->|E5| N5
    N5 -->|E6 pause| N6
    N6 -->|E7 T: still on the board| N7
    N6 -->|E8 F: board left| N10
    N7 -->|E9| N8
    N8 -->|E10 T: save failed| N9
    N8 -->|E11 F: saved| N10
    N9 -->|E12| N10
```

![Control-flow graph of WB-R3](images/WB-R3_gameOver.png)

_The image is the same graph, for the Word report: the test case's path is in blue (nodes and edges), the other edges are grey. Drawn by `images/draw_wb_graphs.py`, sized to fit a page (at 15 cm wide, at most 19 cm tall)._

**Coverage type:** branch coverage. This case covers the "not saved yet" branch of N2, the "still on the board"
branch of N6 and the "save failed" branch of N8. The "board left" branch E8 is covered by
`GameControllerTest.leavingDuringTheGameOverPauseKeepsTheGame`.

**Edges covered by the test case:** E1, E3, E5, E6, E7, E9, E10, E12.

**Test case:**

| Input | Expected output | Path in the graph |
|---|---|---|
| An Easy game, 2 players (Rakan, Mohamed), seed 11, played to the end and not left. The history file is set to a path inside a regular file (`not-a-folder/Game.csv`), so it cannot be written. | The results screen opens, then a warning dialog whose text contains "could not be saved". | N1 → N2 → N4 → N5 → N6 → N7 → N8 → N9 → N10 |

**Actual:** as expected (JUnit `GameControllerTest.failedSaveStillShowsTheResults`, passed).

---

## Black Box

### BB-R1: a completed game's row (FR-63)

**Description:** the row written for a completed game, for any number of players.

**Requirement (SRS 3.6, FR-63):** "Each completed game shall be appended as one record with the required fields in
order, leaving empty places blank (R-4, Q48)." Required fields, in order: gameID, difficulty,
timestamp(DD/MM/YYYY; HH:MM:SS), 1st_place_name, 2nd_place_name, 3rd_place_name, 4rd_place_name,
game_duration(HH:MM:SS).

**Equivalence classes:**

| Input | Valid classes | Invalid classes |
|---|---|---|
| Number of players in the ranking | EC1: 2 players; EC2: 3 players; EC3: 4 players | EC4: 0 or 1 player; EC5: 5 or more |
| Player name | EC6: letters and digits; EC7: has a comma or a quote; EC8: Hebrew letters | (empty names are refused at setup, FR-06) |
| Level | EC9: Easy, Medium or Hard | |

**Test case:**

| Input | Class of each input | Expected output |
|---|---|---|
| Easy; ranking `Rakan, Shafeek`; ended 11/12/2026 09:05:07; duration `00:12:30`; empty history | players: EC1; names: EC6; level: EC9 | One row: `1,easy,11/12/2026;09:05:07,Rakan,Shafeek,,,00:12:30`; 3rd and 4th places blank |

**Actual:** as expected (JUnit `HistoryStoreTest.twoPlayersLeaveEmptyPlacesBlank`, passed).

---

### BB-R2: missing and damaged history files (NFR-12)

**Description:** what the game does with a history file that is missing or has damaged rows.

**Requirement (SRS 3.5.1, NFR-12):** "A missing history file shall be recreated with its header row; damaged records
shall be skipped and reported."

**Equivalence classes:**

| Input | Valid classes | Invalid classes |
|---|---|---|
| The file | EC1: has the template header; EC2: missing (recreated on the next save) | EC3: wrong header (reported, kept) |
| A row | EC4: a complete record; EC5: an empty line (ignored) | EC6: wrong number of fields; EC7: ID not a number; EC8: unknown level; EC9: impossible date; EC10: fewer than two players or a name after an empty place; EC11: duration not HH:MM:SS; EC12: unclosed quote |

**Test case:**

| Input | Class of each input | Expected output |
|---|---|---|
| A file with the header, line 2 `1,easy,01/12/2026;10:00:00,A,B,,,00:10:00`, line 3 `4,expert,01/12/2026;10:00:00,A,B,,,00:10:00` | file: EC1; line 2: EC4; line 3: EC8 | Game 1 is read; line 3 is skipped and reported as damaged line 3; the next game ID is 2 |

**Actual:** as expected. The JUnit test runs this case with one row of every invalid class (EC6–EC12) in the same
file: the valid rows are read and exactly the damaged line numbers are reported
(`HistoryStoreTest.damagedRowsSkippedAndReported`, passed).

---

### BB-R3: only completed games are saved (FR-48)

**Description:** how a game ends decides whether it is saved.

**Requirement (SRS, FR-48):** "Completed games shall be saved in CSV format as specified in section 3.6;
unfinished games shall not be saved (R-4, Q86)."

**Equivalence classes:**

| Input | Valid classes | Invalid classes |
|---|---|---|
| How the game ends | EC1: played to the end (saved once); EC2: left before the end, confirmed with Leave Game (not saved); EC3: a new game started instead (not saved); EC6: played to the end, then left during the 1-second pause before the results (saved once, results not shown) | |
| The history file | EC4: can be written | EC5: cannot be written (results shown, then a warning, NFR-11) |

**Test case:**

| Input | Class of each input | Expected output |
|---|---|---|
| Easy, 2 players, seed 11; 30 rolls and moves (the game is not over); leaving the game is confirmed (Leave Game); then a new game | end: EC2 then EC3; file: EC4 | The main menu opens; no history file is created |

**Actual:** as expected (JUnit `GameControllerTest.unfinishedGameIsNotSaved`, passed).

---

## JUnit: `HistoryStore` (17 tests, `Iteration3/test/Model/HistoryStoreTest.java`)

Run with `./test.sh` on 13/12/2026: **17/17 passed** (all tests in the project: 740/740).

| Test ID | Description | Expected | Actual | Result | Developer |
|---|---|---|---|---|---|
| HS-01 | First save creates `data/` and the file | The file starts with the staff template's header, character for character, and CRLF | Header and CRLF as expected | Pass | Rakan |
| HS-02 | A 4-player row has the fields in order | `1,hard,11/12/2026;09:05:07,Mor,Noy,Safa,Muhammed,01:05:04` | The same row | Pass | Rakan |
| HS-03 | A 2-player game | 3rd and 4th places blank (`,,`); 2 players read back | As expected | Pass | Rakan |
| HS-04 | Level written in lowercase | `easy`, `medium`, `hard` | `easy`, `medium`, `hard` | Pass | Rakan |
| HS-05 | Game IDs after reopening the store | IDs 1, 2, then 3 from a new store | 1, 2, 3 | Pass | Rakan |
| HS-06 | Save and read back | The same record; seconds only (no nanoseconds) | Equal records | Pass | Rakan |
| HS-07 | Names with a comma or a quote | Quoted on disk; read back unchanged | `"Lee, Jr"`, `"Ann ""A"""` on disk; read back unchanged | Pass | Rakan |
| HS-08 | Hebrew names | UTF-8 on disk; read back unchanged | As expected | Pass | Rakan |
| HS-09 | The staff template file itself | Its example row is read as game 1 (with the space after the time); the next save adds the missing line break and gets ID 2 | As expected | Pass | Rakan |
| HS-10 | Missing file | Empty history; the next save recreates the header and starts at ID 1 | As expected | Pass | Rakan |
| HS-11 | Damaged rows | Valid games 1 and 11 read; damaged lines 3, 4, 5, 6, 7, 8, 9, 11 reported; next ID 12 | As expected | Pass | Rakan |
| HS-16 | A damaged row's ID (review of #158) | Rows 1 (valid) and 2 (bad duration): line 3 reported; the next game gets ID 3, not 2 | Line 3 reported; ID 3 | Pass | Rakan |
| HS-17 | A file with only a BOM and blank lines (review of #158) | Replaced by the header and the new row; no damaged lines | As expected | Pass | Rakan |
| HS-12 | Wrong header | Line 1 reported; the old content kept; the save appends after it | As expected | Pass | Rakan |
| HS-13 | Invalid games refused | 1 player or 5 players: `IllegalArgumentException`; no level: `NullPointerException`; no file created | As expected | Pass | Rakan |
| HS-14 | Singleton | `getInstance()` returns the same object, for `data/Game.csv` next to the program | As expected | Pass | Rakan |
| HS-15 | 1,000 games (NFR-06) | Save under 1 s, read under 2 s; ID 1001; 1,001 games read | Both under the limits; ID 1001; 1,001 games | Pass | Rakan |

The four `GameControllerTest` history tests (`finishedGameIsSavedToTheHistory`,
`leavingDuringTheGameOverPauseKeepsTheGame`, `unfinishedGameIsNotSaved`, `failedSaveStillShowsTheResults`) also
passed in the same run.
