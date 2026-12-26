# B16 – Mutation testing and coverage report (bonus, Assignment 7)

Owner: Rakan Ziyan. Date: 26/12/2026, on `main` at `0db2a7a` (B12–B15 and B17 merged). Branch: `feature/rakan/B16-qa`.

This is QA work beyond what the assignments asked for. Coverage shows which lines the tests *run*. Mutation
testing shows whether the tests would *notice* if a line were wrong: PIT makes small changes to the code
(a "mutant", for example `<` becomes `<=` or a `return` value becomes `null`) and runs the tests again. If a
test fails, the mutant is "killed". If all tests still pass, the mutant "survived" and the tests have a gap.

## 1. How to run it again

From `Iteration3/`, in Git Bash (Windows) or a terminal (macOS/Linux):

```
sh tools/qa/run_qa.sh            # both
sh tools/qa/run_qa.sh coverage   # JaCoCo only, about 1 minute
sh tools/qa/run_qa.sh mutation   # PIT only, about 1 minute
```

- The first run downloads the tools from Maven Central into `tools/qa/lib/` (git-ignored) and checks each file
  against a fixed SHA-256 value. A file that does not match is deleted and the script stops.
- Versions: PIT 1.31.1 with its JUnit 5 plugin 1.2.3; JaCoCo 0.8.16.
- Reports: `build/qa/jacoco-html/index.html`, `build/qa/jacoco.csv`, `build/qa/pit/index.html`,
  `build/qa/pit/mutations.xml`. All of `build/` is git-ignored.
- Nothing in the game changes: `build.sh`, `test.sh`, `lib/`, the JAR and the submission ZIP are as before.

## 2. What was measured

| | Coverage (JaCoCo) | Mutation testing (PIT) |
|---|---|---|
| Classes | the whole program | 8 Model classes: `HistoryStore`, `GameHistoryQuery`, `GameRecord`, `GameClock`, `PlayerStatistics`, `HistoryExporter`, `StandardSquareRules`, `StandardMoveEngine` |
| Tests | the whole suite (1120 tests) | the Model tests (`Model.*Test`) |
| Why these classes | – | the game history (Game.csv, statistics, export), the game clock and the two core rule classes: the places where a wrong `<` or a lost line would give a wrong result without a crash |

## 3. Mutation testing: before and after

"Before" is the code at the start of B16 (24/12, after B12–B15). "After" adds 9 new test methods (7 in
`HistoryStoreTest`, 2 in `PlayerStatisticsTest`) and two stronger assertions (`HistoryExporterTest`,
`GameRecordTest`). It was run again on 26/12 on `main` with B17 merged, with exactly the same result. No game
code was changed.

| Class | Mutants | Killed before | Killed after | Not killed now, and why |
|---|---:|---:|---:|---|
| HistoryStore | 74 | 56 (76%) | **72 (97%)** | 2 – see 3.2 |
| PlayerStatistics | 40 | 34 (85%) | **37 (93%)** | 3 equivalent |
| HistoryExporter | 22 | 21 (95%) | **22 (100%)** | – |
| GameRecord | 17 | 16 (94%) | **17 (100%)** | – |
| GameHistoryQuery | 14 | 13 (93%) | 13 (93%) | 1 equivalent |
| GameClock | 25 | 21 (84%) | 21 (84%) | 3 equivalent, 1 dead code |
| StandardMoveEngine | 82 | 71 (87%) | 71 (87%) | 7 equivalent, 4 dead code |
| StandardSquareRules | 11 | 9 (82%) | 9 (82%) | 2 dead code |
| **Total** | **285** | **241 (85%)** | **262 (92%)** | 16 equivalent, 7 dead code |

- Test strength (killed out of the mutants that some test runs) went from **87% to 94%**.
- The 3 `split` mutants of HistoryStore marked TIMED_OUT are counted as killed: they turn a loop into an
  endless loop and the test is stopped.
- **Every mutant still alive was checked by hand.** Each one is either equivalent (no test can tell it apart,
  because the program behaves the same) or in code that nothing calls. So no real gap is left in these 8
  classes.

### 3.1 Gaps found and closed (examples)

| Mutant that survived | What it showed | New test |
|---|---|---|
| HistoryStore line 172: the BOM check removed | A Game.csv saved again by Excel starts with a byte order mark. Nothing checked that its header is still recognised. | `byteOrderMarkBeforeTheHeader`, `byteOrderMarkBeforeAFirstRow` |
| HistoryStore line 190 | A damaged row like `41` (no comma) was never tested. The next game must get ID 42, not reuse 41. | `damagedRowWithoutComma` |
| HistoryStore line 231 | A file that ends with LF only or CR only (edited on macOS/Linux or by hand) was never tested. | `fileEndingWithLfOrCr` |
| HistoryStore line 255 | A name that *starts* with a comma or a quote must be quoted; only names with them inside were tested. | `nameStartingWithCommaOrQuote` |
| HistoryStore lines 286–308 | The CSV reader `split` was tested only through whole files. Five boundary cases (`a,`, a quoted last field, an unclosed quote, text after a closing quote, a quote inside an unquoted field) had no test of their own. | `splitRules` |
| HistoryStore line 136 | The "more than 4 players" check was never reached. | `moreThanFourPlayersIsRefused` |
| PlayerStatistics line 74 | In a full tie the name decides the order. No test had the names in reverse order of first appearance, so the name rule could be removed unnoticed. | `fullTieIsOrderedByName` |
| PlayerStatistics line 166 | `59` minutes/seconds was never tested as valid, so `< 60` → `<= 59`-style changes survived. | `fiftyNineIsTheLastValidMinuteAndSecond` |
| HistoryExporter line 114 | A trailing space must be quoted so Excel keeps it; only a leading space was tested. | one assertion in `rfc4180Quoting` |
| GameRecord, the "place follows an empty place" check | The error message could name the wrong place and no test noticed. | the message is now checked in `damagedPlacesAreRefused` |

### 3.2 Mutants that cannot be killed (with reasons)

**Equivalent mutants (16).** The program behaves the same with and without the change:

| Class, line | Change | Why it is equivalent |
|---|---|---|
| StandardMoveEngine 107 | the `finished()` guard removed | a finished piece gets 0 steps from `HomePathRules.canReach` anyway, so there is still no move |
| StandardMoveEngine 117, 132 | `target < 0` → `target <= 0` | a target is progress (≥ 0) + steps (≥ 1), so it is never 0 |
| StandardMoveEngine 132 | the `target < 0` check removed | with target −1 the loop in `firstBlocked` does not run, so the result is still "no move" |
| StandardMoveEngine 120, 137 | `firstBlocked(...) < 0` → `<= 0`, `blocked >= 0` → `> 0` | `firstBlocked` returns −1 or a value after the piece (≥ 1), never 0 |
| StandardMoveEngine 217 | the "from the castle" check removed | `Board.cellAt(color, -1)` already returns null |
| GameClock 86 | the "already paused" check removed | pausing again stores the same paused time |
| GameClock 117 | the "not running" check of `stop()` removed | stopping a clock that is not running changes no reading |
| GameClock 144 | `>` → `>=` | it stores a value equal to the one already stored |
| GameHistoryQuery 48 | the "all levels" shortcut removed | the filter with no level keeps every row, so the list is the same |
| HistoryStore 190 | `comma < 0` → `comma <= 0` | with a comma at index 0 both versions read a non-number and return 0 |
| PlayerStatistics 84 | the null check of each game removed | sorting the list throws the same `NullPointerException` one line later |
| PlayerStatistics 136 (×2) | `wins > 0` → `>= 0` / `true` | when a level has games its first player won at least one; when it has none the list is empty |

**One mutant hidden by the Singleton (HistoryStore 102, `getInstance`).** PIT runs many mutants in one Java
process, so the static `instance` field can already be set by an earlier run. The existing test `singleton`
would kill the mutant in a fresh process. This is a known PIT limit with Singletons, not a test gap.

**Dead code (7 mutants with no coverage).** Nothing in the program or the tests calls these package-private
getters, so they are reported here and not tested:
`StandardMoveEngine.board()`, `players()`, `squareRules()`, `homePathRules()`; `StandardSquareRules.board()`,
`players()`; `GameClock.timeSource()`. They can be deleted in a later clean-up (see 5).

## 4. Coverage (JaCoCo, whole suite, on `main` with B16)

| | Lines | Branches |
|---|---:|---:|
| **Whole program** | **94.1%** (9083/9651) | **86.0%** (2992/3480) |
| Model | 96.2% | 93.1% |
| Controller | 94.1% | 84.6% |
| View | 94.7% | 81.8% |
| View.components | 91.0% | 79.7% |

Methods: 92.8% (1627/1753). (On 24/12, before B17 was merged: lines 92.4%, branches 83.1%.)

Classes from Assignment 7:

| Class | Lines | Branches |
|---|---:|---:|
| HistoryStore | 100% (was 97.6%) | 97.2% (was 86.8%) |
| PlayerStatistics (B14) | 100% | 91.7% |
| HistoryExporter (B15) | 94.3% | 96.4% |
| StatisticsView (B14) | 100% | 94.1% |
| HowToPlayView (B12) | 100% | 96.8% |
| PauseMenu (B13) | 98.7% | 75.0% |
| GameHistoryView | 100% | 100% |
| NavigationController | 92.8% | 80.4% |
| GameController | 99.0% | 81.8% |
| MatchReplayer (B17, Mohamed) | 100% | 96.2% |
| ReplayView (B17, Mohamed) | 99.7% | 95.2% |

Lowest classes with at least 20 lines (all are drawing code that tests do not paint):
`QuestionFormDialog.CorrectDot` 40%, `GameSetupView.DifficultyCard` 43%, `ReplayView.Marks` 50%,
`QuestionFormDialog.RoundedArea` 53%, `CustomPanel` 67%, `Icons` 71%.

## 5. Findings for the team

1. **A test writes a real database file.** `QuestionSurpriseLatencyTest` builds `new NavigationController()`,
   which opens the real H2 database, so every test run leaves `build/classes/data/sharks.mv.db`. All other
   navigation tests use in-memory stores. Suggested fix: use the same isolated setup as
   `NavigationControllerTest`.
2. **Unused code:** the 7 getters in 3.2. They are harmless, but deleting them would make the classes smaller.
3. **PauseMenu branches 75%:** the tests always open the pause card with the sound on, so the other side of
   `!Sfx.isMuted()` is never run.
4. **GUI drawing** (`paintComponent` of small custom components) is the main part of the code that no test
   runs. This is expected for Swing; the screens themselves are checked by the manual checklist.

## 6. Limits

- PIT mutates only the 8 Model classes above and runs only the Model tests. The GUI and controllers are
  measured by coverage only (mutating Swing code with timers gives slow and unstable results).
- GUI coverage moves by a few tenths of a percent between runs, because some screens use timers.
- The numbers are from Windows 11, Java 17, on 26/12/2026. A run on another computer can differ slightly in
  the GUI classes; the Model numbers are stable.
