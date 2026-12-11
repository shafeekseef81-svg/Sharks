# N3-04 Tests report: Rakan's part (White Box, Black Box, JUnit)

Developer: **Rakan Ziyan**. Code: T3-02 (`HistoryStore`, `GameController.finishGame`), PR #158, commit `4229a55`.
Plan split (ITERATION3_PLAN.md, section 6): Rakan designs **3 White Box** and **3 Black Box** tests, and **10+ JUnit**
tests for one class (`HistoryStore`).

Every test case below is also run by a JUnit test, named in its row, so its actual result is reproducible with
`test.bat` / `./test.sh`.

---

## White Box

### WB-R1: appending a row to the history file (`HistoryStore.append`)

**Description:** decides what is written before the new row: the header for a new or empty file, a line break for a
file whose last line has none (edited by hand, like the staff template), or nothing.

**Code fragment** (`Iteration3/src/Model/HistoryStore.java`, lines 172–185); logical operations: `!= null`, `!`, `||`,
`== 0`, `!` (5):

```java
private void append(GameRecord record) throws IOException {
    Path folder = file.getParent();                                   // N1
    if (folder != null) {                                             // N2
        Files.createDirectories(folder);                              // N3
    }
    StringBuilder out = new StringBuilder();                          // N4
    if (!Files.exists(file)                                           // N5
            || Files.size(file) == 0) {                               // N6
        out.append(HEADER).append(NEWLINE);                           // N7
    } else if (!endsWithLineBreak()) {                                // N8
        out.append(NEWLINE);                                          // N9
    }
    out.append(format(record)).append(NEWLINE);                       // N10
    Files.writeString(file, out, UTF_8, CREATE, APPEND);              // N11 (arguments shortened)
}
```

**Control-flow graph** (the `||` is split into its two conditions, N5 and N6):

```mermaid
flowchart TD
    N1 -->|E1| N2
    N2 -->|E2 T| N3
    N2 -->|E3 F| N4
    N3 -->|E4| N4
    N4 -->|E5| N5
    N5 -->|E6 T| N7
    N5 -->|E7 F| N6
    N6 -->|E8 T| N7
    N6 -->|E9 F| N8
    N7 -->|E10| N10
    N8 -->|E11 T| N9
    N8 -->|E12 F| N10
    N9 -->|E13| N10
    N10 -->|E14| N11
```

| Edge | From → To | Condition |
|---|---|---|
| E1 | N1 → N2 | |
| E2 / E3 | N2 → N3 / N4 | folder exists in the path: T / F |
| E4, E5 | N3 → N4, N4 → N5 | |
| E6 / E7 | N5 → N7 / N6 | file missing: T / F |
| E8 / E9 | N6 → N7 / N8 | file empty: T / F |
| E10 | N7 → N10 | |
| E11 / E12 | N8 → N9 / N10 | last line has no line break: T / F |
| E13, E14 | N9 → N10, N10 → N11 | |

**Coverage type:** branch coverage. This test case covers the branch that only a hand-edited file reaches
(E9 then E11), which the other tests do not.

**Edges covered by the test case:** E1, E2, E4, E5, E7, E9, E11, E13, E14.

**Test case:**

| Input | Expected output | Path in the graph |
|---|---|---|
| `data/Game.csv` holds the staff template exactly: the header, CRLF, then `1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04` **without** a last line break. Save: Hard, 11/12/2026 09:05:07, `Mor, Noy, Safa, Muhammed`, `01:05:04`. | A CRLF is added after `01:05:04`, then the row `2,hard,11/12/2026;09:05:07,Mor,Noy,Safa,Muhammed,01:05:04` and CRLF. The header is not written again; game ID 2. | N1 → N2 → N3 → N4 → N5 → N6 → N8 → N9 → N10 → N11 |

**Actual:** as expected (JUnit `HistoryStoreTest.readsTheStaffTemplate`, passed).

---

### WB-R2: quoting a name for CSV (`HistoryStore.escape`)

**Description:** a field is written as it is, unless it has a comma or a double quote; then it is quoted and its quotes
are doubled (RFC 4180), so a player's name cannot break the row.

**Code fragment** (`Iteration3/src/Model/HistoryStore.java`, lines 214–220); logical operations: `< 0`, `&&`, `< 0` (3):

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

### WB-R3: game over: save, then results (`GameController.finishGame`)

**Description:** at game over, the game is saved to the history and the results are shown. A game that is not over is
never saved. If the save fails, the results still appear, followed by a warning (NFR-11).

**Code fragment** (`Iteration3/src/Controller/GameController.java`, lines 354–366); logical operations: `!`, `!= null` (2):

```java
private void finishGame() {
    stop();                                                           // N1
    if (!model.isGameOver()) {                                        // N2
        return;                                                       // N3
    }
    String duration = GameClock.format(model.clock().elapsedMillis()); // N4
    String failure = saveToHistory(duration);                         // N5
    nav.showResults(model.ranking(), model.difficulty(), duration);   // N6
    if (failure != null) {                                            // N7
        nav.info("Game History", "The game could not be saved ...",   // N8
                Icons.Type.WARNING);
    }
}                                                                     // N9 (exit)
```

**Control-flow graph:**

```mermaid
flowchart TD
    N1 -->|E1| N2
    N2 -->|E2 T: not over| N3
    N2 -->|E3 F: over| N4
    N3 -->|E4| N9
    N4 -->|E5| N5
    N5 -->|E6| N6
    N6 -->|E7| N7
    N7 -->|E8 T: save failed| N8
    N7 -->|E9 F: saved| N9
    N8 -->|E10| N9
```

**Coverage type:** branch coverage. This case covers the "game over" branch of N2 and the "save failed" branch of N7.

**Edges covered by the test case:** E1, E3, E5, E6, E7, E8, E10.

**Test case:**

| Input | Expected output | Path in the graph |
|---|---|---|
| An Easy game, 2 players (Rakan, Mohamed), seed 11, played to the end. The history file is set to a path inside a regular file (`not-a-folder/Game.csv`), so it cannot be written. | The results screen opens, then a warning dialog whose text contains "could not be saved". | N1 → N2 → N4 → N5 → N6 → N7 → N8 → N9 |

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
| How the game ends | EC1: played to the end (saved once); EC2: left before the end, confirmed with Leave Game (not saved); EC3: a new game started instead (not saved) | |
| The history file | EC4: can be written | EC5: cannot be written (results shown, then a warning, NFR-11) |

**Test case:**

| Input | Class of each input | Expected output |
|---|---|---|
| Easy, 2 players, seed 11; 30 rolls and moves (the game is not over); leaving the game is confirmed (Leave Game); then a new game | end: EC2 then EC3; file: EC4 | The main menu opens; no history file is created |

**Actual:** as expected (JUnit `GameControllerTest.unfinishedGameIsNotSaved`, passed).

---

## JUnit: `HistoryStore` (15 tests, `Iteration3/test/Model/HistoryStoreTest.java`)

Run with `./test.sh` on 11/12/2026 at commit `4229a55`: **15/15 passed** (all tests in the project: 737/737).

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
| HS-12 | Wrong header | Line 1 reported; the old content kept; the save appends after it | As expected | Pass | Rakan |
| HS-13 | Invalid games refused | 1 player or 5 players: `IllegalArgumentException`; no level: `NullPointerException`; no file created | As expected | Pass | Rakan |
| HS-14 | Singleton | `getInstance()` returns the same object, for `data/Game.csv` next to the program | As expected | Pass | Rakan |
| HS-15 | 1,000 games (NFR-06) | Save under 1 s, read under 2 s; ID 1001; 1,001 games read | Both under the limits; ID 1001; 1,001 games | Pass | Rakan |

The three `GameControllerTest` tests used in WB-R3 and BB-R3 (`finishedGameIsSavedToTheHistory`,
`unfinishedGameIsNotSaved`, `failedSaveStillShowsTheResults`) also passed in the same run.
