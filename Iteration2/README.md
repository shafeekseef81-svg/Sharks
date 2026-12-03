# Educational Ludo – Iteration 2 (Team Sharks)

Iteration 2 of the Educational Ludo Game, for Assignment 5 of *Software Engineering and Software Quality
Assurance* at the University of Haifa (due 06/12/2026). The goal of this iteration is complete, unit-tested
gameplay on all three levels (SDP 5.2.1, US-2.1 to US-2.4): Medium and Hard boards with Boost/UltraBoost
dice, Double Blocks, question and surprise squares with chained effects, and the State pattern for turn
phases.

**Current state: Iteration 2 is complete.** A full game can be played on Easy, Medium and Hard, with
questions, surprises and chained effects. The production code is frozen for submission. The work started
from the final Iteration 1 code (a full Easy game, 380 JUnit tests), which stays frozen as submitted.
Tasks, owners and deadlines: [`docs/ITERATION2_PLAN.md`](docs/ITERATION2_PLAN.md) and the `iteration-2`
issues on GitHub.

## Build, test, run

| | Windows | macOS / Linux / Git Bash |
|---|---|---|
| Build `EducationalLudo.jar` | `build.bat` | `./build.sh` |
| Build + run all JUnit tests | `test.bat` | `./test.sh` |
| Start the game | `run.bat` | `./run.sh` |

- Requires Java 17 or later (a JDK to build and run the tests). The code is compiled with `--release 17`
  and needs no internet connection.
- **The submission ZIP includes a prebuilt `EducationalLudo.jar`.** Start the game with `run.bat` or by
  double-clicking the JAR; no build is needed. In Git, `EducationalLudo.jar` and `build/` are not stored:
  build them with `build.bat` (`run.bat` also builds the JAR when it is missing).
- **We recommend unzipping into a folder whose path has no Hebrew letters**, for example `C:\Sharks\`.
  On the release check (N2-06, #118), on Rakan's computer (system locale en-US, ANSI code page 1252),
  double-clicking `EducationalLudo.jar` from a path with Hebrew letters failed with *Unable to access
  jarfile*, and a first double-click on `run.bat` from that folder did not open the game. On Mohamed's
  computer (he-IL, code page 1255), both started the game from a Hebrew-letter path. From a path without
  Hebrew letters, both starts worked on both computers.

## Tests

JUnit 5 runs through `lib/junit-platform-console-standalone-1.10.2.jar`, taken from Maven Central with
SHA-1 `552303cce67dc3485ded393d744c0f6b5cae355b`. This JAR is used only for the tests and is not packed
into the game JAR. Tests live in `test/`, in the same packages as the code they test.

Most test names (`@DisplayName`) carry the SRS ID they verify. The requirement-to-test coverage is in
[`docs/T2-14_RTM_Coverage.md`](docs/T2-14_RTM_Coverage.md). Rule tests are written by a member who did
not implement the rule (SDP 5.3.4, Definition of Done).

## Packages and ownership

The package names follow the assignment: `Model`, `View`, `Controller`.

| Package | Content | Owner |
|---|---|---|
| `Model` | Game data and rules, no GUI code (NFR-08) | By file, see below |
| `View`, `View.components` | Swing screens and widgets, no game rules | Mohamed Zereny |
| `Controller` | `Main`, `NavigationController`, `GameController` | Rakan Ziyan |

| `Model` file(s) | Owner | Task |
|---|---|---|
| `GameModel`, `GameEvent`, `GameListener`, `Move` (shared contracts) | Rakan | T27 |
| `TurnManager`, `StandardTurnManager`, `Dice`, `RandomDice` | Rakan | T11, T12 |
| `MoveEngine`, `StandardMoveEngine` | Rakan | T16 |
| `GameSettings`, `Piece`, `Player` | Rakan | T04 |
| `ProtectionSquarePlacer` | Rakan | T08 |
| `Difficulty` / `LevelConfig`, `Board`, `BoardFactory`, `Square`, `SquareType`, `Cell`, `Direction` | Shafeek | T07 |
| `SquareRules`, `StandardSquareRules` | Shafeek | T17 |
| `HomePathRules`, `StandardHomePathRules` | Shafeek | T18 |
| `RankingTracker`, `StandardRankingTracker` | Shafeek | T23 |
| `GameClock` | Mohamed | T24 |

New in Iteration 2 (one design pattern per member, see
[`docs/design_patterns/`](docs/design_patterns/)):

| `Model` file(s) | Owner | Task |
|---|---|---|
| `DiceStrategy`, `RegularDiceStrategy`, `BoostDiceStrategy`, `UltraBoostDiceStrategy`, `SpecialDiceStrategy` (Strategy) | Shafeek | T2-04 |
| `SquareEffect`, `MoveStepsEffect`, `ReturnToCastleEffect`, `JumpToFinishEffect`, `EffectMover`, `EffectQueue` (Command) | Shafeek | T2-10 |
| `TurnState`, `AwaitingRollState`, `AwaitingMoveState`, `MovedState`, `GameOverState` (State) | Rakan | T2-13 |
| `ResolvingState` (State, the phase while effects resolve) | Shafeek | T2-10 |
| `QuestionFactory`, `EasyQuestionFactory`, `MediumQuestionFactory`, `HardQuestionFactory`, `Question`, `QuestionBank`, `QuestionDeck`, `QuestionResult`, `CourseQuestions` (Factory Method) | Mohamed | T2-08 |
| `SurpriseFactory`, `SurpriseOutcome`, `SurprisePrompt`, `SurpriseResult`, `OpponentTargets` | Mohamed | T2-09 |

The question and surprise cards (`QuestionDialog`, `SurpriseDialog`) are in `View` (Mohamed, T2-11).

The interfaces (`Dice`, `MoveEngine`, `SquareRules`, `HomePathRules`, `RankingTracker`, `TurnManager`,
`GameListener`, `GameEvent`, `Move`, `GameModel`) are the **shared contracts**. Any change to them needs
the agreement of all three members.

### How the parts talk to each other

```
View --(Actions: roll, select piece, answer, leave)--> GameController --> GameModel (facade)
GameModel --> TurnManager --> Dice, MoveEngine --> SquareRules, HomePathRules, Board
                         \--> RankingTracker, TurnState (phase), EffectQueue (square effects)
GameModel --> QuestionFactory (question squares), SurpriseFactory (surprise squares)
GameModel --(GameEvent, Observer)--> View refreshes;  GameController runs the animations and opens the cards
```

Each level's dice come from its `DiceStrategy` (in `LevelConfig`).

## What came from the Assignment 3 prototype

Reused after review, with only the package changed:
- `Board`, `BoardFactory`, `Square`, `SquareType`, `Cell`, `Direction`, `Difficulty`, `PlayerColor`
- `DiceRoll`, `DieType`, `MoveResult`, `TurnPhase`, `GameSettings`
- all `View.components`
- the screens `MainMenuView`, `GameSetupView`, `GameBoardView`, `GameResultsView`, `ConfirmDialog`, `ScreenView`

Changes made in Phase A:
- `Piece.setProgress` is now package-private.
- The demo-only ranking `Player.totalProgress` was removed.
- The prototype demo panel was removed.
- The results screen no longer refers to the history record (that is Iteration 3).
- `GameState` and `PrototypeGameController` were **not** reused; they are replaced by the new contracts (SDP 6.1).

Added in Iteration 2: Medium and Hard, Boost/UltraBoost dice, Double Blocks, question and surprise squares
with their cards, and chained effects (see the tables above).

Not part of Iteration 2, and kept out of this tree:
- History, administrator and question management (Iteration 3).
- `DemoData` and the prototype `devtools`.

One rule question is still open with the course staff: D1, whether a Double Block forms on a start square
at all (Q7/Q35, [`docs/T2-15_PO_Decisions.md`](docs/T2-15_PO_Decisions.md)).

The prototype self-test does **not** count as verification of this product.
