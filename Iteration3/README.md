# Educational Ludo (Team Sharks): final version

The Educational Ludo Game of *Software Engineering and Software Quality Assurance* at the University of Haifa,
as submitted for Assignment 7. It is the Iteration 3 code of Assignment 6 (question database, administrator
login and question management, game history, 45 course questions) with the bonus features B12 to B22 and the
Premium Ocean design. The folder and some documents keep the name *Iteration 3*, because they were written then.

What changed last: [`docs/RC4_NOTES.md`](docs/RC4_NOTES.md). The bonus features, with where to see each one, are in
the separate document `Sharks_bonus.pdf`.

Tasks, owners and deadlines: [`docs/ITERATION3_PLAN.md`](docs/ITERATION3_PLAN.md) and the `iteration-3`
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
  On a Windows whose ANSI code page has no Hebrew letters (for example an English Windows, code page
  1252), Java's launcher cannot open the JAR by a double-click from a path with Hebrew letters: it shows
  *Unable to access jarfile* or a "Java Virtual Machine Launcher" window instead of the game. **Use
  `run.bat` there**: it starts the JAR by its relative name. T3-09's check on 15/12 (a trial ZIP of
  `iteration-3`, Rakan's computer, en-US, code page 1252, #146): `run.bat` opened the game from
  `משחק שרקים` in 1.46 s, and the double-click from that folder failed as described. On a Hebrew Windows
  (code page 1255), both starts work from such a folder. From a path without Hebrew letters, both starts
  worked on both computers. (In Iteration 2, a first double-click on `run.bat` from a Hebrew folder did
  not open the game on that computer; T3-09 did not reproduce it.)
- **If `run.bat` is blocked** (on 16/12, one team computer's antivirus quarantined it when it was
  double-clicked; the file only changes to its own folder, checks for Java and starts the JAR), start the
  game from a command prompt opened in the program's folder:

  ```
  cd /d <the unzipped iteration3_Sharks folder>
  java -jar EducationalLudo.jar
  ```

  This starts the JAR by its relative name, as `run.bat` does, so it also works from a folder with Hebrew
  letters. Checked on 17/12 with a trial ZIP of `iteration-3` (Windows 11, code page 1255, Java 17): the
  game window opened from a plain folder and from `משחק שרקים`. On code page 1252 it is the same start
  as `run.bat`'s (change to the folder, then the relative name), which passed there from `משחק שרקים`
  (above). It uses the same JAR and the same `data/` folder as `run.bat`. We have not changed any antivirus setting, and we do not know whether every
  antivirus product treats the file the same way.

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

New in Iteration 3:

| File(s) | Owner | Task |
|---|---|---|
| `Model`: `SharksDatabase`, `DataFolder`, `DataStoreException`, `QuestionRepository`, `H2QuestionRepository`, `QuestionValidator` | Mohamed | T3-01 |
| `Model`: `HistoryStore` (Singleton), `GameRecord` | Rakan | T3-02 |
| `Model`: `AdminAccount`, `AdminAccountStore`, `H2AdminAccountStore`, `AdminAuthenticator`, `PasswordHasher`, `PasswordPolicy`; `View`: `AdminLoginView`, `ChangePasswordDialog`; `Controller`: `AdminLoginController` | Mohamed | T3-03 |
| `View`: `QuestionManagementView`, `QuestionFormDialog`; `Controller`: `QuestionManagementController` | Mohamed | T3-04 |
| `Model`: `GameHistoryQuery`; `View`: `GameHistoryView` | Shafeek | T3-05 |
| Fat JAR with H2 in `build.*` and `test.*`; `tools/make_iteration3_zip.py` (in the repository) | Rakan | T3-07 |
| New questions in `CourseQuestions`: Q-037 to Q-039 | Mohamed | T3-08 |
| New questions in `CourseQuestions`: Q-040 to Q-042 | Shafeek | T3-08 |
| New questions in `CourseQuestions`: Q-043 to Q-045 (PR #167) | Rakan | T3-08 |
| `tools/t3_09_check_windows.ps1` and `tools/t3_09_selftest/` (in the repository): the start-up checks on two computers | Shafeek | T3-09 |

Optional bonus features (not required by the assignment) belong to the member who wrote them, whatever
package their files are in:
- **Mohamed:** the "Tabletop Reef" look: 3D dice (B6, #171), piece motion (B7, #172), synthesised sounds
  with a Sound switch (B8, #173, `View/components/Sfx`), reduced motion and accessibility (B9, #176), the
  victory sequence (B10, #177); fair answer cards (B4, #163); smart question rotation (#184).
- **Shafeek:** emojis and player chat (B11, #178): `Model/ChatLog`, `ChatMessage`, `Emoji`;
  `View/ChatBar`, `EmojiPicker`, `components/EmojiIcons`, `components/ReactionLayer`;
  `Controller/ChatController`.

Added for Assignment 7:
- **Mohamed:** match replay (B17), answer card with explanations and Bug Hunter (B18), Sharks Lab (B19), The Tide
  (B20), the Premium Ocean design.
- **Rakan:** How to Play (B12), pause menu (B13), statistics (B14), Excel export (B15), mutation testing and
  coverage (B16), music and sound (B22).
- **Shafeek:** the secondary screens (B21) and the swimming movement of the sharks (#205).

The encrypted database and `Game.csv` are kept in a `data/` folder next to `EducationalLudo.jar`, created
when the program first needs it.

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

Kept out of this tree: `DemoData` and the prototype `devtools`.

One rule question is still open with the course staff: D1, whether a Double Block forms on a start square
at all (Q7/Q35, [`docs/T2-15_PO_Decisions.md`](docs/T2-15_PO_Decisions.md)).

The prototype self-test does **not** count as verification of this product.
