# Code handover: how this program works and how to change it

Team Sharks, Educational Ludo. Written for the team that receives this code (Assignment 8). Paths are relative to
`Iteration3/`. AI assistance (academic disclosure): drafted with Claude Code (Anthropic) from the source code, for
Team Sharks to review.

## 1. First ten minutes

| Do | Windows | macOS / Linux / Git Bash |
|---|---|---|
| Build `EducationalLudo.jar` | `build.bat` | `./build.sh` |
| Build and run every test | `test.bat` | `./test.sh` |
| Play | `run.bat` | `./run.sh` |

Java 17 or later (a JDK to build). No internet connection is needed: H2 and JUnit are in `lib/`. The program keeps
its database and `Game.csv` in a `data/` folder next to the JAR; delete that folder to start clean.
Skipped or "aborted" tests: one test needs the administrator password in `SHARKS_ADMIN_PASSWORD`; some checks of
keyboard focus abort on a machine whose window never gets the focus. Neither is a failure.

## 2. The shape of the code (MVC)

| Folder | Holds | Rule |
|---|---|---|
| `src/Model` | Board, pieces, turns, dice, questions, surprises, storage | No Swing. `test/Architecture/MvcDependencyTest` enforces it |
| `src/View`, `src/View/components`, `src/View/ocean` | Screens, cards, board drawing | No game rules |
| `src/Controller` | `Main`, `NavigationController` (screens), `GameController` (one running game) | Connects the two |

`Model.GameModel` is the one door into the game: the controller calls it, and it reports changes to listeners with
`GameEvent`. Design patterns: Strategy (`DiceStrategy`), State (`TurnState` and its five states), Command
(`SquareEffect` and `EffectQueue`), Factory Method (`QuestionFactory`), Singleton (`HistoryStore`).

## 3. The life of one move

1. `GameController.roll()` → `GameModel.roll()` → `StandardTurnManager` → the current `TurnState` → `Dice`.
2. `GameModel.legalMoves()` asks `MoveEngine` (`StandardMoveEngine`), which asks `SquareRules` (capture,
   protection) and `HomePathRules` (the finish). The controller highlights those pieces.
3. A click: `GameController.pieceSelected(piece)` → `GameModel.move(piece)` → `StandardTurnManager.applyMove`.
4. `EffectQueue.start(result)`: if the piece stopped on a question or surprise square, the turn enters
   `ResolvingState` and the controller opens a card (`GameController.resolveEffect`).
5. The answer or outcome becomes a `SquareEffect` run by `EffectMover`; it may reach another special square, which
   the queue handles the same way. Each square activates once per chain.
6. `GameController.afterMove` decides: game over, another roll, or the next turn.

Positions are a piece's *progress* along its own colour's path, not board coordinates:
`Board.cellAt(color, progress)` gives the cell, and `Board.squareAt(cell)` its `Square`.

## 4. Where to change things

| To change | Start here |
|---|---|
| Board size, number of each special square, dice per level | `Model/LevelConfig` |
| Where special squares are placed | `Model/BoardFactory` (`placeSpecialSquares`), `Model/ProtectionSquarePlacer` |
| Capture and protection | `Model/StandardSquareRules`, `Model/SquareType.isProtected()` |
| Movement and Double Blocks | `Model/StandardMoveEngine`, `Model/EffectMover` |
| Surprise outcomes | `Model/SurpriseOutcome`, `Model/SurpriseFactory` |
| Board drawing and legend | `View/components/BoardComponent.drawSquare`, `View/GameBoardView`, `View/HowToPlayView` |

## 5. Adding a new kind of square: checklist

1. `Model/SquareType`: add the value and decide whether `isProtected()` includes it.
2. `Model/Square`: add any data the square needs (it already carries an arrow direction and a question level;
   setters are package-private).
3. `Model/LevelConfig`: how many of them each level has.
4. `Model/BoardFactory`: place them. Choose from plain, unused track squares (`type() == TRACK && !isTinted()`,
   as `placeSpecialSquares` does). Use the `Random` that is passed in, so a seeded game stays repeatable.
5. `Model/EffectQueue`: `reach()` decides which squares activate. Note that only a `STEPS` move that changed
   progress gets there (dice, question and surprise moves; not castle exit or jumps).
6. `Model/EffectMover` + a new `SquareEffect`: how the piece is moved. Block and capture rules live here.
7. **Two places assume "question, otherwise surprise"** and need a new branch if your square waits in the queue:
   `Controller/GameController.resolveEffect` and `Model/MatchReplayer` (it re-runs finished matches).
8. `View`: draw it in `BoardComponent.drawSquare`, add it to the legend in `GameBoardView` and to the texts in
   `HowToPlayView`.
9. Tests: copy the style of `test/Model/EffectResolutionTest` and `test/Model/SquareEffectTest`, using
   `FixedDice` and `PiecePlacement` to set up exact positions. Then run the whole suite.

## 6. Good to know

- A test or tool that builds `NavigationController` should use in-memory stores (`test/Controller/IsolatedNavigation`)
  so it does not write to `data/`.
- Set `View.components.Animations.instant = true` in tests to skip animations.
- Questions are stored encrypted in H2; the built-in ones are in `Model/CourseQuestions`.
- `classDiagram_Sharks.pdf` in the repository root is from Iteration 1 and does not show the later classes.
  Section 2 above is current.
- File owners are listed in `README.md`. Questions about the code: the team's contact person in the course sheet.
