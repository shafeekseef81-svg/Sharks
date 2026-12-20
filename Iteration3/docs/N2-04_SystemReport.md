# N2-04: Iteration 2 system report (source for `iteration2_report_Sharks`)

Task **N2-04** · Issue [#70](https://github.com/shafeekseef81-svg/Sharks/issues/70) · Owner: **Mohamed Zereny** · Reviewer: Shafeek Saif · Due 05/12/2026

Deliverable 3 of Assignment 5: a Word or PDF file named `iteration2_report_Sharks`, **continuing the
Iteration 1 report** (`iteration1_report_Sharks.docx` / `.pdf` in the repository root). The sections below
follow the brief's required structure 3(a)–3(e).

**Status 29/11/2026: the production code freeze has been reached. All Iteration 2 code is merged; the
measured content below is final except for the items listed in section 6.** Every statement here is either
measured and marked as such, or marked **TODO** with what is still needed. Nothing is assumed, and no
screenshot, measurement or playthrough is recorded that was not actually taken.

Baseline for everything measured here: `iteration-2` at
**`9ada921f7b83e29d8121f07a77759a7272733f6c`** (`9ada921`), the merge of **#107**. The last **production**
merge is **`898c81f`** (**#123**); everything after it is documentation. Baseline suite: **717 tests
found, 717 passed, 0 failed, 0 skipped, 0 aborted** (61 containers) - re-run on the merged baseline itself
on 02/12/2026 with `Iteration2/test.sh` on Temurin 17.0.17+10, and independently by Shafeek Saif, who
measured the same. Per package: **Model 542, View 154, Controller 17, Architecture 4**.

**The submitted release (03/12/2026)** is `iteration2_Sharks.zip`, built once by Rakan Ziyan from
**`379e7c2`** (the merge of #100; documentation only after `898c81f`): **214 files, 717/717 in the staged
copy, JAR 262,869 bytes, SHA-256 `da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`**,
checked on both release computers. See "The final release, on both computers" in 3(e).

**Both question-card defects are fixed in the submitted code.** **#119** (01/12) made the card show every
one of the 36 course questions in full, and **#123** (02/12) made every one of the **144** answers fit its
button, including the correct answer of Q-036. Both were Product-Owner approved exceptions to the code
freeze, each with a regression test that fails on the old code. The suite went 709 -> 711 -> **717**.

Verified independently on the merged code: **144 of 144 answers fit**, and no question text or
correct-answer line is cut. See "A third rendering defect" and "A fourth, narrower cut" in 3(e).

The pull requests still open are **#118** (the final release record), **#127** (this report) and **#128** (the final Scrum Report and retrospective figures).
**Production development is complete.**

**The whole feature scope of Iteration 2 is merged**, in **49 reviewed pull requests** (#74-#126, counted from the merged list on 02/12). The last feature
merges were **#115** (the UiKit wrapped-label fix, +4 View tests) and **#116** (Javadoc only) on 29/11,
after **#111** (the No Answer fix), **#99** and **#103** (the acceptance evidence) on 25/11. Sections
3(b)-3(d) therefore state player-visible behaviour as fact rather than as a plan: a player can reach every
Iteration 2 rule in a build made from `iteration-2`.

Two earlier release risks named by this report are closed. **#97** lowered the NFR-04 animation budget to
1200 ms; the evidence is kept in the NFR-04 subsection of 3(e), because it is the reason the budget is
1200 ms and a grader will ask. **#95** added the independent effect tests SDP 5.3.4 requires, which
discharged the caveat that the **D4** ratification used to carry.

---

## 3(a) How to run the system, with libraries and versions

### Requirements

| | Version | Verified |
|---|---|---|
| Java (JDK or JRE) to run | **17 or later** | yes - built and run on Temurin **17.0.17+10** on 21/11/2026 |
| JDK to build | **17 or later**; compiled with `javac --release 17` | yes - `javac 17.0.17` |
| Operating system | Windows 10/11, macOS or Linux | Windows 11 Pro on both release computers: computer 1 (Rakan Ziyan, en-US) and computer 2 (Mohamed Zereny, he-IL, 10.0.26300), final ZIP verified on both 03/12 |
| Internet connection | **not needed**, for building or running | yes - the build uses no network |

### Libraries

| Library | Version | Used for | Shipped in the game JAR? |
|---|---|---|---|
| Java Standard Library, **Swing** (`javax.swing`) and **AWT 2D** | part of the JDK (17) | the whole user interface and all drawing | n/a - part of Java |
| `junit-platform-console-standalone` | **1.10.2**, SHA-1 `552303cce67dc3485ded393d744c0f6b5cae355b`, from Maven Central, stored in `Iteration2/lib/` | running the JUnit 5 tests only | **no** |

**There is no other third-party library.** No build tool (no Maven or Gradle), no external service, no
database. The game is plain Java plus Swing, built by a shell script and a batch file.

### Running it

The submitted folder is `iteration2_Sharks`. From inside it:

| Action | Windows | macOS / Linux / Git Bash |
|---|---|---|
| **Start the game** | double-click **`run.bat`** | `./run.sh` |
| Build `EducationalLudo.jar` | `build.bat` | `./build.sh` |
| Build and run every test | `test.bat` | `./test.sh` |

- **Start the game with `run.bat`, by double-clicking it.** The assignment requires a run file that works on
  a double-click; a run file that does not start that way disqualifies the assignment.
- **Why `run.bat` is the documented way in, even though the JAR is also checked:** on Windows a path containing Hebrew letters made
  `java -jar "C:\...\עבודה 4\...\EducationalLudo.jar"` fail with *Unable to access jarfile*. The scripts
  change into their own folder and use a relative path, so they work regardless of the folder name. This was
  found in Iteration 1 and is the reason the run file is what the README tells a user to start.
- **A double-click on `EducationalLudo.jar` is nevertheless a required release check in its own
  right** — row 6 of the official N2-06 checklist (`Iteration2/docs/N2-06_Release.md`), separate from
  row 5 for `run.bat`. A failure there is a finding to be recorded with its exact message and path,
  not something to be explained away by the Hebrew-path note above: N2-06 row 4 (`java -jar` from a
  Hebrew path) **passed** on computer 1 in the 16/11 dry run.
- `EducationalLudo.jar` and `build/` are **not** stored in Git; `build.bat` recreates them. Verified
  21/11/2026: the JAR builds from a clean tree, `Main-Class: Controller.Main`, 120 classes.

**Done on the final ZIP (03/12):** the double-click start of **both** `run.bat` (N2-06 row 5) **and**
`EducationalLudo.jar` (N2-06 row 6) passed on **both** release computers - by hand by Rakan Ziyan on
computer 1; on computer 2 by a script-driven real Explorer double-click, and then **by hand** by Mohamed
Zereny. See "The final release, on both
computers" in 3(e).

---

## 3(b) Inputs and game scenarios

All input is by mouse and keyboard through the Swing interface. There is no file, command-line or network
input.

### Inputs

| Screen | Input | Values accepted | Verified |
|---|---|---|---|
| Main menu | click | New game, (Iteration 3: history, administrator), exit | yes - `MainMenuViewTest`, `ScreenNavigationTest` |
| Game setup | **level** | **Easy, Medium, Hard** - all three selectable since T2-01 (FR-05) | yes - `GameSetupViewTest`, acceptance test of T2-15 |
| Game setup | **number of players** | 2, 3 or 4 | yes - `SetupAcceptanceTest`, `SettingsValidationTest` |
| Game setup | player names | non-blank text, one per player | yes - `SetupInputIndependentTest` |
| Game board | **roll** | a click on the dice | yes - `GameControllerTest` |
| Game board | **choose a piece** | a click on one of the highlighted pieces | yes - `LegalMoveHighlightTest`, `GameControllerTest` |
| Game board | leave the game | a click, then a confirmation | yes - `ScreenNavigationTest` |
| Question dialog | **one of four answers**, or the **No Answer** button (decision D3) | 0-3, or an explicit no-answer which counts as wrong | yes - `QuestionDialogTest` (23 tests), T2-11 (#91) merged as `12a01b6` |
| Surprise dialog | **which opponent piece to move** | one of the offered pieces, chosen by the active player and never auto-selected (FR-40) | yes - `SurpriseDialogTest` (16 tests), T2-11 (#91) merged as `12a01b6` |

### Game scenarios

| # | Scenario | State |
|---|---|---|
| 1 | A complete **Easy** game, 2-4 players | verified in Iteration 1 (380 tests) and still passing |
| 2 | A complete **Medium** game: 17x17 board, 1 outer ring, 116 track squares, Boost die | **verified automatically** - section 3(e) |
| 3 | A complete **Hard** game: 19x19 board, 2 outer rings, 188 track squares, UltraBoost die | **verified automatically** - section 3(e) |
| 4 | **Double Blocks**: forming one, being stopped by an opponent's, breaking it | **verified automatically** - section 3(e) |
| 5 | **Questions**: a question of the square's level, a right and a wrong answer | **verified automatically** on `iteration-2` since #92 merged - section 3(e) |
| 6 | **Surprises**: each of the six outcomes, and moving an opponent's piece | **verified automatically** since #90 and #92 merged; all six outcomes are drawn in the full-game runs - section 3(e) |
| 7 | **Chained effects**: an effect landing on another special square | **verified automatically** since #92 merged, but **rare in natural play** - the systematic coverage is the scripted tests of T2-12 (#95), section 3(e) |
| 8 | **Turn phases** refusing an illegal action | **verified automatically** - T2-13 (#79, `c689a85`) gave the states; #92 is what ever enters `RESOLVING`, and it is merged |

---

## 3(c) Expected results in the different scenarios

Verified board and dice values, read from `Model.LevelConfig` on 21/11/2026:

| Level | Grid | Outer rings | Track squares | Home path | Start | Protection | Arrow | Question (per level) | Surprise | Dice | Movement | Question steps |
|---|---|---|---|---|---|---|---|---|---|---|---|---|
| Easy | 15x15 | 0 | 52 | 6 | 4 | 4 | 4 | 0 (0) | 0 | Regular (1-6) | the Regular value | 1 |
| Medium | 17x17 | 1 | 116 | 6 | 4 | 8 | 8 | 6 (2) | 2 | Regular + **Boost** (1-3) | Regular x (Boost - 1) | 2 |
| Hard | 19x19 | 2 | 188 | 6 | 4 | 12 | 12 | 9 (3) | 3 | Regular + **UltraBoost** (1-6) | Regular x (UltraBoost - 1) | 3 |

### Expected results, by scenario

**Scenario 2-3, Medium and Hard play (verified).**
- The chosen level's board appears with exactly the counts in the table above, the special squares placed at
  random, and a legend (FR-10–FR-12, FR-14).
- Each roll shows both dice. The movement is Regular x (special - 1) (FR-17). A special **1 therefore gives a
  movement of 0 and moves nothing** - on Medium this happens on roughly a third of all rolls and on Hard
  roughly a sixth (measured, section 3(e)). This is the formula the SRS specifies; it is noted here because a
  player will notice it.
- **The longest movement from the level's own dice is 12 on Medium** (Regular 6 x (Boost 3 - 1)) **and 30
  on Hard** (Regular 6 x (UltraBoost 6 - 1)). On Medium that 12 is **not** the overall bound: the
  `EXTRA_ROLL` surprise rolls Regular + UltraBoost on *every* level (SRS Table 2, Q27), so a Medium move can
  reach the same 30. Measured on `06e2ab2`, the longest Medium surprise-roll movement actually seen is
  **24**. The NFR-04 animation budget caps by distance and not by level, so it covers this.
- A Regular 6 brings a piece out of its castle onto its start square and grants an extra roll; three Regular
  6s in a row cancel the third roll and end the turn (FR-19, FR-21, FR-22).
- A piece landing on an unprotected square holding a single opponent piece captures it, and the captured
  piece returns to its castle. Start, protection and surprise squares are protected; question squares are
  **not** (FR-26, FR-27).
- The game ends when all but one player have all four pieces home. The results screen shows the ranking in
  finishing order and the duration (FR-43–FR-45, FR-47).

**Scenario 4, Double Blocks (verified).** Two or more pieces of one colour on one track square form a Double
Block. An opponent cannot land on it or pass it; if that is a player's only possible move, the piece stops on
the square before it. The block ends as soon as one of the two pieces moves away (FR-28–FR-30).
**Known limitation, player-visible:** an opponent Double Block standing on a player's **start square** keeps
that player's pieces in their castle even on a Regular 6. **This is what FR-19 specifies**, which states the
exception itself: a Regular 6 places a piece on its starting square *"unless an opponent Double Block
occupies that square (R-4, Q40)"*. It is therefore not a case of one requirement overriding another, and the
implemented behaviour matches the requirement text.

It remains decision **D1** in `T2-15_PO_Decisions.md`, and **D1 is still OPEN**, for a different reason: the
course-staff answers **Q7/Q35** are reported to say that two pieces on a start square do not form a Double
Block there at all, in which case FR-19's exception could never apply. Those answers are not reproduced
anywhere in this repository, so the point needs authoritative staff resolution and cannot be settled by the
Product Owner alone. **The lock-out must still be accepted explicitly by the Product Owner** for Iteration 2
before this report is final. Full discussion: D1 in the decision register.

**Scenario 5, questions (verified).** A piece stopping on a question square shows all players a question
**of that square's level** — not the board's — with four answers. A correct answer moves the piece forward
1, 2 or 3 steps by that level and a wrong one moves it back the same number; the dialog then says whether it
was right and names the correct answer. No question repeats until its level's deck is used up
(FR-34–FR-37). A capture on an unprotected question square happens before the question (FR-38).
**Decision D3 is DECIDED (21/11): the dialog has an explicit "No Answer" button**, and choosing it counts as
a wrong answer. Evidence: `QuestionDialogTest` (23 tests), `QuestionFactoryTest` (18),
`EffectResolutionTest` (13), `SquareEffectTest` (21).

**Scenario 6, surprises (verified).** Landing on a surprise square triggers exactly **one** outcome (FR-39).
For "move an opponent" the **active player** chooses which opponent piece moves, and nothing is
auto-selected (FR-40). **Decision D2 is DECIDED (21/11): a SKIP_TURN or EXTRA_ROLL falls on the active
player**, never on the owner of the piece that landed on the square, even when an effect chain set it off
with an opponent's piece. Evidence: `SurpriseFactoryTest` (47 tests), `SurpriseDialogTest` (16),
`SurpriseOutcomeTest` (14).

**Scenario 7, chains (verified).** A question or surprise movement activates any special square it lands on,
obeying the ordinary movement and blocking rules, with a guard against an endless chain (FR-41, FR-42). A
backward movement **stops at** the piece's start square rather than wrapping or being cancelled (FR-32).
**Decision D4 is OPEN for ratification only** — the behaviour is implemented and matches FR-32; what is
outstanding is the Product Owner's formal sign-off. The caveat this used to carry is **discharged**: #95
merged on 23/11 (`5decd43`), so FR-32 is no longer tested only by the author of the code under test.
**D5 is likewise OPEN for ratification only**: an EXTRA_ROLL and a SKIP_TURN can both arise in one **turn**,
but never in one **chain**. Evidence: `EffectResolutionTest`, `SquareEffectTest`, and
`EffectChainIndependentTest` (25 tests, merged).

**Scenario 8, turn phases (verified).** Moving before rolling, or rolling twice without moving, is refused,
and a roll is refused while a special square is still waiting to be resolved (phase `RESOLVING`). Evidence:
`TurnStateTest` (9 tests, NFR-09).

---

## 3(d) What the player can do

| The player can | State |
|---|---|
| Start a new game and choose **Easy, Medium or Hard** | **works** (FR-05) |
| Choose 2, 3 or 4 players and name them | **works** |
| Roll the dice, and see both dice on Medium and Hard | **works** (FR-16) |
| See which pieces may legally move, highlighted after a roll | **works** (FR-24) |
| Choose which piece to move, and watch it move square by square | **works** (FR-20, NFR-04) |
| Bring a piece out of its castle with a Regular 6, and roll again | **works** (FR-19, FR-21) |
| Capture an opponent's piece on an unprotected square | **works** (FR-26) |
| Be stopped by, and form, a Double Block | **works** (FR-28–FR-30) |
| Bring pieces up the home path and finish them exactly | **works** (FR-18, FR-31) |
| See the game clock and the elapsed time | **works** (FR-46, FR-47) |
| Finish a game and see the ranking and duration | **works** (FR-43–FR-45, FR-47) |
| Leave a game, with a confirmation | **works** |
| **Answer a question on a question square, or decline with "No Answer"** | **works** (FR-34–FR-38, decision D3) - #89, #91, #87/#92 all merged |
| **Receive a surprise, and choose which opponent piece to move** | **works** (FR-39–FR-42, decision D2) - #90, #91, #87/#92 all merged |
| **See one effect set off another, as a chain** | **works** (FR-41, FR-42) |
| See the history, or manage questions as an administrator | not in Iteration 2 - Iteration 3 (FR-56–FR-64) |

---

## 3(e) How we tested it, and the actual evidence

### Method

- **JUnit 5**, run by `Iteration2/test.sh` or `test.bat` through the standalone console JAR. **Most tests'
  `@DisplayName` names the requirement, decision or course answer they verify - 612 of the 709** - so the
  test output is itself a large part of the traceability evidence. The remaining 97 are the ones with no
  single requirement to name: constructor and argument validation, helper classes and pattern-structure
  checks (for example "isPassable refuses null arguments", "Context: RandomDice rolls with the strategy of
  the level it is given"). Counted on the frozen baseline `fb6d66b` from the test sources, where each of
  the 709 executed tests has exactly one `@DisplayName` (709 annotations for 709 tests, a 1:1 mapping that
  was checked), matching `FR-nn`, `NFR-nn`, `Qnn`, `Dn`, `US-n` or `Table 2`:

  ```bash
  cd Iteration2 && ./test.sh                      # 709/709 on fb6d66b (717/717 on 9ada921)
  java -jar lib/junit-platform-console-standalone-1.10.2.jar execute \
       --class-path "build/classes;build/test-classes" --scan-class-path \
       --details=none --reports-dir=/tmp/reports
  # then count display-name lines matching FR-nn, NFR-nn, Dn/decision or Qnn
  ```

  The console's `--details=tree` output **truncates** long display names, so counting from it undercounts;
  the XML report is the reliable source. The traceability claim that does not depend on this count is the
  RTM below: `GAPS: none` for FR-15..FR-47.
- **Rule tests are written by a member who did not implement the rule** (SDP 5.3.4). Tests whose names begin
  "independent" are that second pair of eyes.
- **Acceptance tests** play complete games through the `GameModel` facade with the real dice, the real random
  boards and all the real rule classes - no stubs - with fixed seeds so any failure reproduces exactly.
- **View tests** run off-screen: a component is laid out and painted into a `BufferedImage`, so the drawing
  and the animation are tested without a visible window.
- **Manual tests** cover what automation cannot: the double-click start, the real on-screen animation timing,
  and the look of the board and dialogs. The script is `Iteration2/docs/T2-15_AcceptancePlan.md`, section 4.

### Measured results

All figures Java 17 (Temurin 17.0.17+10), `Iteration2/test.sh`, measured **28/11/2026** unless a row says
otherwise.

| What | Tests | Result |
|---|---|---|
| **`iteration-2` `9ada921` - the submitted baseline (last production merge `898c81f`, #123)** | **717** | **717 found, 717 passed, 0 failed, 0 skipped, 0 aborted** (61 containers, 02/12) |
| `5256402` (#122), before #123 | 711 | 711 passed, 0 failed, 0 aborted (02/12) |
| `af9f605` (#117 merge), before #119 | 709 | 709 passed, 0 failed, 0 aborted (01/12) |
| `fb6d66b`, the code freeze | 709 | 709 passed, 0 failed, 0 aborted (29/11) |
| the same commit, measured independently by Shafeek Saif | 709 | 709 passed, 0 failed, 0 aborted |
| `06e2ab2` before #115 and #116 | 705 | 705 passed, 0 failed |
| `071cf90` before the three merges of 25/11 (#111, #99, #103) | 685 | 685 passed, 0 failed |
| `4640416` on 23/11, after #81, #97, #98 and #102 | 660 | 660 passed, 0 failed |
| `1d47f2d` (23/11) | 656 | 656 passed, 0 failed |

The suite grew from **433** on 21/11 (`6e13bcf`) through 531, 540, 656, 685 and 705 to **709**, because
tasks merged and not because tests changed. The three merges of 25/11 account for 20 of them: **#111** +5
(`NoAnswerVisibilityTest`), **#99** +7 and **#103** +8. The last **+4** are **#115**'s regression tests for
the UiKit wrapped-label defect, all in `View` (View 142 -> 146); **#116** is Javadoc only and adds none.

Each of those three was re-verified against `071cf90` before it merged, on its own and combined, in
throwaway worktrees: #99 alone **692/692**, #103 alone **693/693**, the two together **700/700**, and with
#111 as well **705/705** - which is exactly the figure the merged branch now gives. Nothing was pushed to
anyone else's branch.

### An integration failure the reviews caught (kept as a lesson, not as PR history)

Reviewing against the *integrated* system, and not only against a branch's own baseline, caught a break
that would otherwise have reached `iteration-2` days before CP1.

**What happened.** #99's seven acceptance tests passed on `iteration-2` and the whole suite was green. Run
against **`iteration-2` + #92**, **five of the seven failed**:

```
java.lang.IllegalStateException: Resolve the special square first (phase RESOLVING)
    at Model.ResolvingState.roll(ResolvingState.java:32)
    at Model.MediumHardAcceptanceTest.playToEnd(MediumHardAcceptanceTest.java:96)
```

Since #92, a move onto a question or surprise square leaves the turn in `RESOLVING` and the next `roll()`
is refused until the square is resolved; the acceptance loop rolled again regardless. There is no CI on
`iteration-2`, so whichever of #92 and #99 merged second would have broken the branch with nobody notified.
`playToEnd` now resolves every waiting square, and any chain it sets off, before taking the next turn. Both
PRs are merged and the branch is green at 709/709 on the frozen baseline.

**A rule came out of it, not just a fix.** The first run of the corrected loop failed with
`MEDIUM: the special die of the level is rolled ==> expected: <BOOST> but was: <ULTRA_BOOST>`. The
`EXTRA_ROLL` surprise rolls **Regular + UltraBoost whatever level is being played** (SRS Table 2, Q27;
`StandardTurnManager.SURPRISE_ROLL_DICE`). The assumption that a level only ever rolls its own dice is
false, and it had been written into an acceptance test.

**Player-visible consequence: a Medium game can produce a movement of more than 12.** The bound that holds
on Medium is the UltraBoost one, 6 x (6 - 1) = **30**, not 12. Measured on `06e2ab2`, the longest Medium
movement **from the level's own dice is 12** and the longest **surprise-roll** movement actually seen is
**24**; both are read from `MediumHardAcceptanceTest` by tightening its two bounds until they report the
value. The test's own javadoc records the same 24.

> An earlier revision of this report gave this figure as **25** in one place and **24** in another. The
> measured value on the merged baseline is **24**, and the 25 is withdrawn. The number that matters for
> NFR-04 is neither: the animation budget caps by **distance and not by level**, so the 30-square bound
> covers the Medium case as well.

Anywhere a text says "the longest Medium movement is 12" it needs the qualifier **"from the level's own
dice"**.


**Complete games actually played by the acceptance tests** (four players, random board, random legal choice,
measured 21/11/2026):

| Level | Seeds | Rolls per game | Moves per game | Captures | Rolls that moved nothing | Longest movement | Players finishing |
|---|---|---|---|---|---|---|---|
| Medium | 1-5, 2026 | 767-1153 | 516-788 | 19-41 | 258-402 | 12 | 3 of 4 |
| Hard | 1-5, 2026 | 485-644 | 371-488 | 4-17 | 72-105 | 30 | 3 of 4 |

So 12 complete Medium and Hard games ended with a winner and a full ranking.

**Complete games with questions, surprises and chained effects all live** (#103, on the #92 branch, measured
22/11/2026). These are the games that exercise US-2.3, which the games above cannot, because on plain
`iteration-2` a question or surprise square does nothing:

| Level | Seeds | Questions **asked** | Repeats within a game | Distinct ids **across** the games | Surprises | Chain steps | Players finishing |
|---|---|---|---|---|---|---|---|
| Hard | 1–5 | **94** | **0** | **34** | **22** | 2 | 3 of 4, every game |
| Medium | 1–3 | **81** | **0** | **36** | **22** | 3 | 3 of 4, every game |

The three columns are deliberately separate, because they are easy to conflate. The course bank holds
**36** questions, 12 of each level (`Model/CourseQuestions`), and each game builds its own decks. So **94**
is the number of questions *asked* over the five Hard games; **34** distinct ids appear among them, of the
36 that exist; and **0** questions repeated within any single game — which is the FR-37 property worth
claiming.

All six surprise outcomes are drawn across these games, so the outcome table of FR-39 is exercised end to
end rather than in part.

**Three limits of this evidence**, recorded because they decide what still needs covering:

* **The cross-player case of PO decision D2 never occurs naturally.** On `06e2ab2` the acceptance test
  prints `[T2-15 D2] turn outcomes reached by natural play: 7 (of which opponent-triggered, i.e. D2's
  cross-player half: 0)`. Across the wider set of games measured earlier the count was 26, also with **0**
  opponent-triggered. The figure moves with the seeds and the merged rule set; what does not move is the
  zero. The D2 check in the full-game tests is a standing guard over
  the common half; what covers the rare half is the scripted independent test described below — not the
  full-game runs. The acceptance test now asserts this limit explicitly, so the class cannot look as though
  it covers a case it never reaches.
* **Chained effects are rare in natural play** — 2 chain steps in five Hard games, longest chain 2 effects.
  The full-game runs show chains happen and terminate; they never approach the FR-42 chain guard, which the
  scripted chain tests cover.
* **No level's deck is ever used up**, so **FR-37's reshuffle is not reached by natural play.** The most
  questions of one level in one game is exactly **12**, the deck size. The full-game runs cover "no repeat
  until the level is exhausted"; `QuestionFactoryTest` covers "then shuffle again", because it can exhaust a
  deck on purpose.

**All of the above are automated games.** A Medium or Hard game played by a person from the menu to the
results screen is **TODO** and is script M1 and M2 of the acceptance plan; it must not be reported as done
until somebody has run it.

**Timing (NFR-02, NFR-04).**

* **NFR-02, the board appearing:** worst **78 ms** over 21 random Hard boards, against a 2000 ms limit
  (T2-14, #93, now merged).
* **NFR-04, the longest Hard movement — 30 squares.** This is the one requirement where a test found a real
  problem, and it is worth stating in full because it shows the method working.

  The T2-14 timing test passed when run on its own. But Rakan ran **nine test suites in parallel** on his
  computer, and the same 30-square move then took **2140 ms** — over the 2-second limit. That is the finding:
  not that the game is too slow normally, but that on a busy or slower computer the Iteration 1 animation
  budget of 1600 ms left too little headroom, because NFR-04 measures the budget *plus* the Swing timer's
  latency and the repaints of the final frame.

  I lowered the budget to **1200 ms** in **#97** (approved by Rakan). Measured off-screen, 10 runs per
  length, on an otherwise idle machine:

  | Movement | Before (1600 ms budget) | After (1200 ms budget) | Limit |
  |---|---|---|---|
  | 30 squares (longest Hard, FR-17) | 1649 ms | **1278 ms** | 2000 ms |
  | 6 squares (longest Easy) | 758 ms | 779 ms | 2000 ms |

  Under a deliberate 20-thread CPU load the 30-square move measured 1700 ms before and 1387–1526 ms after.
  Only moves longer than ten squares are capped at all, so short moves are unchanged.

  Shafeek's own T2-14 timing tests **pass with the new budget** (4/4), so the change fixes the risk his tests
  reported rather than merely coexisting with them.

  **Honest limit:** all of these runs are off-screen and therefore exclude the cost of painting a real
  window, which is what produced the 2140 ms. The fix lowers the one term the code controls by 400 ms; it is
  not a guarantee on every machine. **TODO:** time the 30-square movement on a real window with a stopwatch,
  on both release computers (script M2.4).

  The 30-square movement is **not** a corner case: it is the longest movement in every Hard game the
  acceptance tests play. And since #92 merged it is **not Hard-only** either — the `EXTRA_ROLL` surprise
  rolls the Regular and UltraBoost dice on every level (SRS Table 2, Q27), so a **Medium** game can reach the
  same bound. Measured over nine Medium games the longest surprise-roll movement was 24, against the 12 of
  Medium's own dice. The budget caps by distance and not by level, so it still covers this.

#### #97 was a release blocker for CP1 — the evidence, and how it was closed

> **Resolved on 23/11/2026.** #97 is **merged** into `iteration-2` as `1f099f2`. `MAX_MOVE_MILLIS` is 1200 ms
> in the baseline, confirmed at `src/View/components/BoardComponent.java:265`. On the CP1 candidate built
> from the new baseline, `View.TimingTest` passed **4/4 on three cold JVM runs** and
> `View.MovementAnimationTest` **15/15**. The evidence below is kept because it is why the budget is
> 1200 ms rather than 1600 ms, and because it is the clearest NFR-04 measurement we have.

**What the budget actually is.** For a 30-square movement the animation budget is `max(260, min(BUDGET,
steps * 120))`, which saturates at the cap:

| Build | Cap | Budget for 30 squares | Headroom under NFR-04's 2000 ms |
|---|---|---|---|
| `iteration-2` **without** #97 | 1600 ms | **1600 ms** | 400 ms |
| `iteration-2` **with** #97 | 1200 ms | **1200 ms** | **800 ms** |

The measured time is the budget *plus* the Swing timer's latency and the repaints of the final frame, so
that headroom is what absorbs a busy or slower machine. **#97 doubles it.**

**Shafeek measured the failure on his machine** (#106, T2-14 snapshot of 23/11), `TimingTest` on its own with
a cold JVM, three runs each:

| Build | 30-square move | Verdict |
|---|---|---|
| `iteration-2` without #97 | 1992, 2008, 2043 ms | **2 of 3 fail** |
| `iteration-2` with #97 | 1612, 1659, 1668 ms | pass |

**I could not reproduce the failure on my machine, and that is worth saying plainly rather than omitting.**
On the same plain `iteration-2` `1d47f2d`, without #97, `TimingTest` passed **4/4 on three cold runs** here.
That does not contradict Shafeek — it is the whole point of NFR-04. The limit is wall-clock time on a real
machine, so a faster or less loaded machine has margin that a slower one does not. **Two of our three
computers would ship a build that fails its own timing test**, and which computer runs the submission is not
something we control.

**Why the release script makes this blocking rather than cosmetic.** The ZIP script (#81) runs the whole
suite and **stops on any failed test**. So on a machine like Shafeek's, building the submission ZIP from an
`iteration-2` without #97 does not produce a ZIP with a warning — **it produces no ZIP at all.**

**This recommendation was carried out.** #97 was approved by both reviewers (@ziyanrakan33 22/11,
@shafeekseef81-svg 23/11) and merged on 23/11 as `1f099f2`. On the CP1 candidate built from the new
baseline, `View.TimingTest` passed **4/4 on three cold runs** and `View.MovementAnimationTest` **15/15**.

**This remains an off-screen measurement.** `TimingTest` measures the model and the animation budget, not a
real window being repainted on a real display. **NFR-04 is not closed until the 30-square Hard move is
timed with a stopwatch on screen**, which is row 10 of `docs/T2-15_ManualChecklist_CP1.md` and has not been
done by anyone yet.

### Requirements traceability, verified independently (NFR-14)

This was run with **the team's own tool**, `Iteration2/tools/rtm_coverage.py` (Shafeek, T2-14), not with a
re-implementation. The tool needs an SRS text dump, which is produced from the SRS already in the
repository:

```bash
pdftotext -layout Assignment3_Prototype/Sharks_SRS.pdf srs.txt
cd Iteration2 && python tools/rtm_coverage.py ../srs.txt test 15 47
```

`Assignment3_Prototype/Sharks_SRS.pdf` is the version that carries the numbered requirements FR-01…FR-65.
(`SRS_Sharks.docx` and `SRS_Sharks.pdf` at the repository root are the Assignment 2 version 1.0 and contain
**no FR identifiers at all**, which is worth knowing before anyone else goes looking for the requirement
text.)

**Result on the CP1 candidate: `GAPS: none` for FR-15…FR-47** — every requirement in the Iteration 2 range
is named by at least one test. This is the official tool's own verdict, so it corroborates the T2-14
snapshot (#106) directly rather than by a second method.

The thinnest rows on the candidate, by number of tests: **FR-47 (2)**, FR-38 (3), FR-32 (4), FR-36 (5),
FR-30 (6), FR-37 (6). Every other FR in the range has seven or more. FR-47 — the end-of-game summary screen
— is the thinnest in the whole range and is covered only by `GameControllerTest` and
`NavigationControllerTest`; it is also one of the things the manual checklist looks at (row 12).

**What #95 actually contributes, measured with the same tool.** Running it on the candidate *without* #95
gives `GAPS: none` as well, so **#95 fills no coverage hole.** What it changes is independence:

| FR | Tests without #95 | Whose tests those are | With #95 |
|---|---|---|---|
| **FR-32** backward movement | **2** — `EffectResolutionTest`, `SquareEffectTest` | **both Shafeek's**, who wrote the effect code under test → **no independent test at all** | 4 |
| FR-38 capture on a question square | 2 — `SpecialDiceGameTest`, `SquareEffectTest` | mostly Shafeek's | 3 |
| FR-41 effect movement obeys the rules | 4 — `SpecialDiceGameTest`, `SquareEffectTest` | mostly Shafeek's | 8 |
| FR-36 answer feedback | 4 — `QuestionDialogTest`, `SpecialDiceGameTest` | `QuestionDialogTest` is mine (T2-11) | 5 |

Authorship was taken from `git log --follow` on each file, not assumed. **FR-32 is the clear case: without
#95 it has no test written by anyone other than the author of the code it checks**, which is exactly what
SDP 5.3.4 asks for. That is the argument for merging #95 before CP1, and it is also why the **D4**
ratification in the decision register carries an explicit caveat until #95 lands — D4 is a statement about
FR-32 behaviour.

### Independent rule tests (SDP 5.3.4)

Every rule is tested by a member who did not implement it. Expected values are written out by hand from the
SRS — cells from the board's paths, step counts, ⌈R/2⌉, the Table 2 shares — and never read from the code
under test. Source: `Iteration2/docs/N2-04_Testing_Rakan.md` (PR #102, Rakan Ziyan), integrated here.

| Rules | Test class | Tests | Code author | PR | Status |
|---|---|---|---|---|---|
| Dice distribution, movement formula, routes (FR-16, FR-17, FR-25, NFR-13) | `DiceRouteIndependentTest` | 15 | Shafeek (T2-04) | #78 | merged |
| Double Block (FR-19, FR-28–FR-30) | `DoubleBlockIndependentTest` | 19 | Rakan (T2-06) | #85 | merged |
| Questions, surprises, chains (FR-32, FR-34–FR-42, Table 2, decision D2) | `EffectChainIndependentTest` | 25 | Mohamed (T2-08, T2-09), Shafeek (T2-10) | #95 | **merged** 23/11 (`5decd43`) |

How they work:

* **NFR-13:** 10,000 draws per level; each face of the Regular, Boost and UltraBoost dice must fall within 2
  percentage points of an equal share. The zero-movement share — a special die showing 1 — is checked against
  1/3 on Medium and 1/6 on Hard.
* **Routes (FR-25):** checked geometrically on every colour and level: the outer rings run clockwise; each
  colour turns inward only at its own arrow; a route passes every start square; the home path is private.
* **Special squares:** every scenario is played through the `GameModel` facade with the real board, rules,
  factories and effect queue — only the dice are scripted. Because the special squares are placed at random
  (FR-12), each test finds the first seeded board on which its scenario exists. Fixed seeds mean every failure
  reproduces exactly.

### Proof that the tests catch wrong rules (mutation checking)

A test that passes on its first run proves little. So each rule was broken on purpose in a copy of the code,
one at a time, and the suite run against each broken copy. **All eight broken copies were caught:**

| Rule broken on purpose | Caught by |
|---|---|
| FR-32: backward movement not stopped at the start square | `pushStopsOnTheStartSquare`, `wrongAnswerStopsOnTheStartSquare` |
| FR-41: effects ignore Double Blocks | `rightAnswerStopsBeforeABlock`, `wrongAnswerStopsBeforeABlockBehind`, `zeroStepsDoNotReactivate` |
| FR-42 (Q81): a zero-step effect counts as a movement | `zeroStepPushDoesNotActivateTheSquareUnderThePiece` |
| FR-42: only the first square of a chain is activated | `answerChainsIntoTheNextSquare` |
| FR-40: half the Regular die rounded down instead of up | `pushBackHalfTheDieRoundedUp` |
| Table 2 (Q27): the extra roll uses the level's dice | `extraRollOutsideTheRuleOfSix` |
| Table 2 (Q56): skip-the-next-turn keeps a pending 6 | `skipTheNextTurn` |
| PO decision D2: a turn surprise falls on the owner of the piece instead of the active player | `skipFromAnOpponentsPieceFallsOnTheActivePlayer` — **the only test in the suite that catches it** |

**One test was rewritten because of this check**, which is the clearest evidence it was worth doing: the first
Q81 test did *not* catch its broken copy, because the "each square once per chain" guard hid the fault. It was
replaced by a scenario in a fresh chain — an opponent standing on a question square, pushed into a Double
Block behind it.

The same method was applied to the Double Block tests (T2-07, #85): with blocking switched off, **16 of 19
fail**.

Two mutation checks of my own, in the same spirit:

* **D3:** removing the one line that disables the No Answer button on submission makes exactly 2 of the new
  `QuestionDialogTest` tests fail (#91).
* **NFR-04:** putting the animation budget back to 1600 ms makes the headroom test fail (#97).

### Double Block (T2-06, FR-19, FR-28–FR-30)

* **Author's tests:** `DoubleBlockEngineTest`, 20 tests — forming a block; blocking in both directions
  (`isPassable` is direction-free); stopping before a block only when no full move exists; a block on the very
  next cell giving no move; the castle exit onto a blocked start square; the forced break.
* **Independent tests:** `DoubleBlockIndependentTest` (Shafeek, T2-07, #85), 19 tests through the facade.
* **Reviews:** two Deep reviews (Shafeek, Mohamed).
* **Player-visible open point — decision D1, still OPEN.** An opponent's Double Block standing on a player's
  **start square** keeps that player's pieces in the castle even on a Regular 6.

  **This is what FR-19 specifies.** Quoted from `Assignment3_Prototype/Sharks_SRS.pdf`, extracted with
  `pdftotext -layout`:

  > **FR-19** A Regular 6 shall allow placing a piece on its starting square, ignoring the special die, or
  > moving an active piece, **unless an opponent Double Block occupies that square** (R-4, Q40).

  FR-19 states the exception itself and cites Q40 as its source, so the rule agrees with FR-29 and the code
  implements the requirement rather than choosing between two requirements. The reading is @ziyanrakan33's,
  from #102; it is recorded here because it was checked against the requirement text rather than a
  paraphrase. The behaviour is in the merged code: `StandardMoveEngine.moveFor` requires
  `isPassable(board.startCell(owner.color()), owner)` before a castle exit.

  **Why D1 is nevertheless still OPEN.** The open question is narrower: whether two same-player pieces on a
  **start** square form a Double Block *at all*. FR-28 defines a block as "two or more same-player pieces on
  one square" and makes no exception for start squares, which is why FR-19 needs its `unless` clause — but
  the course-staff answers **Q7/Q35** are reported to say that no block forms there, in which case the
  clause could never apply. **Q7/Q35 could not be verified from this repository**: the SRS cites the staff
  answers by number without reproducing their text, and the Q&A sheet is not in the repository. D1 therefore
  needs authoritative staff resolution and **is not closable by the Product Owner alone**. The game rule is
  unchanged meanwhile. Register: `Iteration2/docs/T2-15_PO_Decisions.md`.

### Release checks (N2-06, NFR-10)

The submission ZIP is built only by `tools/make_iteration2_zip.py` (#81). The script exports the versioned
files with `git archive`; builds the JAR with `--release 17`; checks `Main-Class: Controller.Main` and that
every class file is Java 17 (major version 61); runs the whole suite; and writes the ZIP with forward slashes
under one top folder, printing the file count, the test count and the SHA-256.

**The test gate was strengthened after my review of #81.** It previously accepted a run in which **no test
was discovered at all**, because the JUnit launcher exits 0 in that case and the summary still prints
`[ 0 tests failed ]` — so both the exit code and the text check passed on an untested build. The script now
parses the JUnit summary and stops if any test failed or was aborted, **or if no test ran**; tests also run
by default instead of only with a flag.

**Re-verified independently on 23/11 against 17 synthetic JUnit summaries**, driving the gate function
directly so that no build, JAR or ZIP was produced: a normal run and a run with skipped tests are accepted;
zero tests is blocked; 1, 10, 20 and 100 failures are each blocked; an aborted test with no failures is
blocked; and an empty output, a build log with no summary, a half-summary missing either count, a summary in
another language, and container counts without test counts are all blocked as unreadable. **All 17 behaved
correctly.**

The same exercise found **one remaining weakness, low severity**: the summary parser keeps the *last*
occurrence of each word, so a stale `[ 0 tests failed ]` printed *after* a genuine failure block would mask
it — a real summary followed by that line is accepted with `found 664, successful 600, failed 0`. It cannot
happen today, because `test.sh` runs the launcher once and prints one summary; it becomes reachable only if
the suite is ever split across two runs. A four-line consistency check closes it, and I verified the fix
keeps all 17 cases correct. It is raised on #81 as a suggestion, not a blocker.

| Run | Code | Tests | ZIP | Started from a path with Hebrew letters |
|---|---|---|---|---|
| Dry run, 16/11 | `iteration-2` `38e2e1d` (Iteration 1 code) | 380/380 | 106 files | yes |
| CP1 rehearsal, 21/11, all 16 open PRs merged locally | local merge `3b4039e` | 664/664 | 168 files, JAR 261,390 bytes | yes, no error output |
| Script check after the review fix, 22/11 | `iteration-2` `d445a38` | 531/531 | 142 files, JAR 222,254 bytes | — |
| **Integration rehearsals, 23/11**, four runs in isolated folders on rising baselines | `13bc5b3`, `a312868`, `0928117`, `1228597` | **700/700** each | 171–174 files, JAR 263,868 bytes in all four | — |
| **The release procedure run on plain `iteration-2`, 23/11** — i.e. exactly what CP1 would ship today, with nothing merged by hand | **`4640416`** | **660/660** | **168 files**, JAR 263,868 bytes, SHA-256 `a5d4bb3c…442d21` | — |
| **THE CP1 RELEASE RECORD — Rakan Ziyan's artifact, PR #109** | **`1880c58`** | **685/685** | **169 files**, JAR **261,533 bytes**, **SHA-256 `750414c8…2b7878248`** | — |
| My own build of the same commit (a **second build**, not the CP1 record) | `1880c58` | 685/685 | 169 files, JAR 263,868 bytes, SHA-256 `1b6a4999…7620918e`, 3,019,109 bytes | — |
| My own build after #104/#106/#108 (a **second build**) | `071cf90` | 685/685 | 169 files, JAR 263,868 bytes, SHA-256 `bb0a393d…1a6eda3d` | — |
| **Verification candidate** (NOT a submission artifact) — `071cf90` + #111 + #99 + #103 | `d434dba` | **705/705** | 175 files, JAR 263,841 bytes, SHA-256 `f3677b4b…c64ba8` | — |
| **RELEASE VERIFICATION on the frozen production baseline, 29/11** (NOT the submission artifact) | **`fb6d66b`** | **709/709** | **176 files**, JAR **263,954 bytes**, SHA-256 `b947c24f…ada16788`, 3,077,774 bytes | **yes** — extracted to a folder named `בדיקה-עברית` and started from there |
| **SUBMISSION CANDIDATE — Rakan Ziyan's build, PR #118, 30/11** | **`fb6d66b`** | **709/709** | **176 files**, JAR **261,618 bytes**, **SHA-256 `3502cc5d7835bd3daf9db21952a33fc86510c91a64e70810703deab10d5e654b`** | PASS without Hebrew letters; **the JAR double-click FAILS from a Hebrew-letter path** on his en-US machine |
| **THE FINAL SUBMISSION ARTIFACT** — Rakan Ziyan's build, PR #118, 03/12, built **once** from the merge commit of #100 | **`379e7c2`** | **717/717** | **214 files**, JAR **262,869 bytes**, **SHA-256 `da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`** (10,134,194 bytes); one file, copied to the second computer, never rebuilt there | PASS on both computers - see "The final release, on both computers" below |

**Which row is the CP1 record.** It is the first of the artifact rows: **Rakan Ziyan's ZIP from `1880c58`,
PR #109, SHA-256 `750414c8…`**, with checks 1–8 passed by hand on computer 1. That is the artifact the team
approved as the CP1 release record, and it is his work, not mine. The rows below it are **my own separate
builds** of the same and later commits; they corroborate that the script reproduces the structure and the
test count, but **they are not the CP1 artifact and must not be quoted as it**. The rehearsal rows above
are integration checks in throwaway folders.

**The #118 submission candidate is superseded.** Rakan Ziyan built it once from the frozen
code (#118): SHA-256 **`3502cc5d…`**, 176 files, JAR 261,618 bytes, 709/709 inside the staged copy, with
N2-06 rows 1-8 passed on his machine. **It contains the question-card defect** described above, because it
was built from the frozen code. **#119 and #123 are both merged**, so that file is not the one submitted.
Check 9 was never run on it.

**The copy of this file inside the submitted ZIP still reads `TODO` for the archive's own SHA-256.** That is
intentional and agreed by the team: an archive cannot contain its own checksum, and rebuilding it to
describe itself would produce a different file. The values are recorded here, in `N2-06_Release.md` (#118)
and in the submitted Word/PDF report, all of which sit outside the ZIP.

### The final release, on both computers (03/12/2026)

Built **once** by Rakan Ziyan with `python tools/make_iteration2_zip.py --ref 379e7c2`. `379e7c2` is the
merge of #100; no file under `Iteration2/` outside `docs/` has changed since `898c81f`, the last production
merge (#123).

| N2-06 row | Check | Computer 1 - Rakan Ziyan, en-US, code page 1252 | Computer 2 - Mohamed Zereny, he-IL, code page 1255 |
|---|---|---|---|
| hash | `Get-FileHash` before anything is opened | the build | **matches** `da28a6e6…6502eb`, on the received file and on the working copy |
| 1 | One top folder `iteration2_Sharks/`, forward slashes, no `build/` | PASS, 214 files | PASS, 214 entries, 0 backslashes, 0 `build/`, CRC test clean |
| 2 | `Main-Class: Controller.Main`, Java 17 class files | PASS, 262,869 bytes, major 61 | PASS, 262,869 bytes, all 152 class files major 61, `Created-By: 25.0.1 (Eclipse Adoptium)` |
| 3 | The suite inside the unzipped copy | PASS, 717/717 | PASS, **717/717**, 61 containers, 0 failed, 0 skipped, 0 aborted (Temurin 17.0.17+10) |
| 4 | `java -jar` from a Hebrew-letter path | PASS | PASS - window "Educational Ludo - Team Sharks", nothing on stdout or stderr |
| 5 | Double-click `run.bat` | PASS, by hand, path without Hebrew letters | PASS, real Explorer double-click driven by script, from a plain path **and** from a Hebrew-letter path; repeated **by hand** by Mohamed Zereny |
| 6 | Double-click `EducationalLudo.jar` | PASS, by hand, path without Hebrew letters | PASS, real Explorer double-click driven by script, from a plain path **and** from a Hebrew-letter path; repeated **by hand** by Mohamed Zereny |
| 7 | Easy, Medium and Hard start and accept a roll | PASS, by hand | PASS, script-driven: Easy Regular 2; Medium 2 × (1 − 1) = 0 steps; Hard 6 × (2 − 1) = 6 steps |
| 8 | A full game reaches the results screen | PASS, by hand | PASS, script-driven: a 2-player Medium game reached the results screen ("Game Completed!", 25:27 of game time, 400 driver turns). Its 12 cards - Easy, Medium and Hard questions, including **Q-036 with its correct answer A wrapped onto two lines**, and the surprises "Jump to the finish!" and "Skip your next turn" - all rendered in full |
| 10 | SHA-256 recorded | `da28a6e6…6502eb` | the same |

**NFR-02, the first game window after a double-click on the JAR.** Computer 1: **under 1 second**, by
stopwatch (Rakan Ziyan). Computer 2: **0.42-0.48 s** to the first painted window over 6 double-clicks,
window present after 0.36-0.39 s, timed by the script from the moment the double-click was sent. The
operating-system file cache was not flushed, so these are first-launch-of-a-session figures, not
after-reboot figures. Limit: 2 s. Mohamed Zereny's hand double-clicks opened the game almost
immediately; no stopwatch time was recorded for them, so the timed figures above are the script's.

**Who did what.** On computer 1 rows 5-8 were done **by hand** by Rakan Ziyan. On computer 2
Mohamed Zereny repeated both double-click launches (rows 5 and 6) **by hand** on the final ZIP, and the game
opened almost immediately each time. Every row on computer 2 was also done by my automation: genuine mouse and keyboard input on a real File Explorer window and the
real game window, but the clicks were chosen by a script, not by a person. Screenshots and logs of every
row are kept outside the repository and are not part of the submission.

**Two builds of the same commit are two different files.** Rakan's JAR is **261,618 bytes** and mine is
**263,954 bytes** from identical source, because the machines used different JDK builds, and the archive
also stores build timestamps. That is why it is built **once** by one person and **copied** — never
rebuilt to match a recorded hash.

**Why the 29/11 run is release *verification* and not the submission artifact.** It was produced by the
official script from the frozen production baseline, and every structural check passes on it. But
`make_iteration2_zip.py` exports `Iteration2`, and `Iteration2/docs/` is **inside the ZIP** (14 entries).
At the time of that 29/11 run the pull requests still open were documentation, and **#100 added files
under `Iteration2/docs/`** (`T2-15_AcceptanceRecord.md` and the `evidence/` screenshots). Merging it
therefore changed the ZIP's contents and its SHA-256. So this artifact proves the **code** is releasable; it is **not** the file to
submit, and its hash is **not** the hash the second computer should be given. The submission ZIP is built
once, after the documentation merges are agreed, and only then copied byte for byte.

Both ZIPs were opened and checked entry by entry: **all entries under the single top folder
`iteration2_Sharks/`, no backslash in any entry**, and `EducationalLudo.jar`, `run.bat`, `build.bat`,
`test.bat`, `run.sh`, `build.sh`, `test.sh` and `README.md` all present, with the `build/` directory
correctly excluded.

The candidate's JAR was also started once to confirm it runs: it opened a real top-level window titled
**"Educational Ludo - Team Sharks"** on a 1920×1200 display and printed nothing to stderr. That is a
**launch** check and nothing more — it is not a playthrough, and no screenshot was taken.

The CP1 rehearsal also showed that every open PR merges without a conflict in the planned order.

**Not automated:** the double-click on `run.bat` and on the JAR, and a full game played by a person. Those are
rows 5–9 of the checklist in `Iteration2/docs/N2-06_Release.md` and are filled in by hand on both computers.

### The CP1 release and manual-test procedure, exactly as it is to be run

**Verified on 23/11:** steps 1–3 below were run on this computer and produced a complete ZIP from plain
`iteration-2`. Steps 4 onwards are the part **no one has done**, and they need a person at a real screen on
**both** release computers.

**Step 1 — get a clean copy of the merged branch.** In Git Bash:

```bash
cd /c/Ludo/Sharks
git fetch origin
git worktree add /c/Ludo/Sharks-CP1 origin/iteration-2 --detach
```

**Step 2 — build and test.** In File Explorer open `C:\Ludo\Sharks-CP1\Iteration2`, then run `build.bat`
and `test.bat`. Expect **717 found, 717 successful, 0 failed, 0 skipped, 0 aborted** on `9ada921`, or on
the merge commit of #100. If
`test.bat` reports any failure, stop: the release script will refuse to build a ZIP anyway.

**Step 3 — build the submission ZIP.** From `C:\Ludo\Sharks-CP1` in Git Bash:

```bash
python tools/make_iteration2_zip.py --ref origin/iteration-2 --out /c/Ludo/CP1-out
```

It prints the file count, the test count and the SHA-256. On the frozen baseline `fb6d66b` this was run
on 29/11/2026 and printed **709/709, 176 files, JAR 263,954 bytes, Java 17 class files,
`Main-Class: Controller.Main`**, SHA-256 `b947c24f…ada16788`. **Record the SHA-256 it prints: that one value is
what the second computer must reproduce on the copied file.** **Do not build the ZIP any other way** — not with Windows Explorer's "Send to
compressed folder", which writes backslash separators.

**Step 4 — the double-click tests, which are the ones that can disqualify the assignment.** Unzip the ZIP to
a fresh folder and run these **in File Explorer, not from a terminal**. The official N2-06 checklist
(`Iteration2/docs/N2-06_Release.md`) lists them as **two separate required rows**, and both must be recorded:

| N2-06 row | Check | Required |
|---|---|---|
| 4 | Unzip into a path **containing Hebrew letters**, then `java -jar EducationalLudo.jar` starts without errors | yes (passed on computer 1 in the 16/11 dry run) |
| **5** | **Double-click `run.bat`** opens the game window | **yes** |
| **6** | **Double-click `EducationalLudo.jar`** opens the game window | **yes** |
| 9 | Rows 1–8 repeated on a **second computer** | **yes** |

Assignment 5 §1 is the reason row 5 is decisive: *"a run file that does not start with a double-click
disqualifies the whole assignment."* No console window may stay behind afterwards.

> **Row 6 is a required check in its own right — do not wave a JAR double-click failure away.** If it fails,
> record it as a finding with the exact error text and the folder path. There is a known Iteration 1 cause to
> look at first: on Windows a path containing Hebrew letters made
> `java -jar "C:\...\עבודה 4\...\EducationalLudo.jar"` fail with *Unable to access jarfile*, which is why
> the scripts change into their own folder and use a relative path. **But N2-06 row 4 passed on computer 1 in
> the dry run**, so a Hebrew path is not by itself an accepted excuse: if row 6 fails, say on which computer,
> in which path, and with what message, and let the Product Owner decide. Note also that a double-click on a
> `.jar` depends on the Windows file association for `.jar`; if Windows asks which program to use, that is
> itself worth recording, because a grader will meet the same prompt.

**Step 5 — play the game, and record what you see.** The full row-by-row script is
`Iteration2/docs/T2-15_ManualChecklist_CP1.md` (12 rows). The checks that no automated test can replace:

| | What to do | Why only a person can do it |
|---|---|---|
| 1 | Start a **Medium** game with 4 named players, then a **Hard** game; confirm the Hard board is visibly larger | layout on a real display |
| 2 | Land on a **question square** and confirm the question's level matches **the square's colour**, not the board's | FR-34; the level mapping is only visible on screen |
| 3 | In the question dialog, press **Tab** repeatedly then **Space** | keyboard traversal and focus visibility. No SRS requirement mandates a focus indicator; this supports decision **D3** |
| 4 | Answer one question **right** and one **wrong**; then use **No Answer** followed by **Continue** | FR-35–FR-37 and decision D3 as the player meets them |
| 5 | Trigger a **surprise**; for "push an opponent back" confirm **you** choose the piece and nothing is auto-selected; watch for a **second** dialog if it lands on another special square | FR-40, FR-42 |
| 6 | **Stopwatch the longest Hard move** (Regular 6 with UltraBoost 6 = 30 squares) and **write down the milliseconds** | **the only check that closes NFR-04.** Every automated figure in this report is off-screen |
| 7 | Finish a complete game and confirm the ranking is in finishing order with the game clock | FR-43–FR-47 |
| 8 | Take screenshots: main menu, Medium board, Hard board, question dialog, surprise dialog, results screen | the report has none |

Time the long **Medium** move as well if an "Extra roll!" appears: `EXTRA_ROLL` uses the UltraBoost die on
every level (Table 2, Q27), so a Medium move can exceed 12 squares.

**If an opponent's Double Block on your start square stops a Regular 6, that is decision D1 — a known open
point, not a bug.** Note it and carry on.

**Step 6 — the second computer.** Repeat steps 1–5 on the other release computer from **the same ZIP**, not
from a fresh clone, and record **who ran it and when**. Iteration 1's equivalent evidence is
`Iteration1/docs/T28_SecondComputer_Checklist.md`. The partial run on branch
`feature/mohamed/T28-second-computer` is **not** a completed verification and must not be reported as one.

### Real-window GUI acceptance (23/11 and 25/11)

**This is the first evidence in this report that comes from the application actually running on a screen.**
Everything else in 3(e) is off-screen.

**The screenshots are in the repository**, under `Iteration2/docs/evidence/`, so they travel with the
submission ZIP and a grader can open them without any machine of ours. They are referenced by figure number
below. The fuller working log of the run stays outside the repository, on my machine, at
`C:\Ludo\CP1-GUI-Acceptance\` — nothing in this report depends on reading it.

| Figure | File | What it shows |
|---|---|---|
| G1 | [`evidence/01_launch_main_menu.png`](evidence/01_launch_main_menu.png) | the main menu of the game started from the CP1 ZIP |
| G2 | [`evidence/02_medium_board.png`](evidence/02_medium_board.png) | the Medium 17x17 board, legend and dice panel |
| G3 | [`evidence/03_hard_board.png`](evidence/03_hard_board.png) | the Hard 19x19 board; the legend counts match 3(c) exactly |
| G4 | [`evidence/04_question_card_level.png`](evidence/04_question_card_level.png) | a question card carrying the **square's** level (FR-34) |
| G5 | [`evidence/05_answer_feedback.png`](evidence/05_answer_feedback.png) | the answer feedback naming the correct answer (FR-35, FR-36) |
| G6 | [`evidence/06_noanswer_visible_after_fix.png`](evidence/06_noanswer_visible_after_fix.png) | the No Answer button, visible, after #111 |
| G7 | [`evidence/07_noanswer_focus_ring.png`](evidence/07_noanswer_focus_ring.png) | its keyboard focus ring |
| G8 | [`evidence/08_noanswer_mouse_result.png`](evidence/08_noanswer_mouse_result.png) | the result of a **mouse** click on it |
| G9 | [`evidence/09_nfr04_harness.png`](evidence/09_nfr04_harness.png) | the NFR-04 visible-window harness mid-move |
| **G10** | [`evidence/10_surprise_card_skip_turn.png`](evidence/10_surprise_card_skip_turn.png) | **the first surprise card ever captured on screen** (28/11) |
| G11 | [`evidence/11_hard_30_step_roll.png`](evidence/11_hard_30_step_roll.png) | a Hard roll showing `6 x (6 - 1) = 30 steps`, the longest movement, in a real game |
| **G12** | [`evidence/12_results_screen_hard.png`](evidence/12_results_screen_hard.png) | **a complete Hard game played to the results screen** (FR-43 to FR-47) |
| G13 | [`evidence/13_surprise_extra_roll.png`](evidence/13_surprise_extra_roll.png) | the **Extra roll!** surprise, naming the Regular + UltraBoost dice (Q27) |
| G14 | [`evidence/14_surprise_push_opponent.png`](evidence/14_surprise_push_opponent.png) | the **Push an opponent back** surprise (FR-40), with the half-rounded-up calculation |
| **G15** | [`evidence/15_medium_extra_roll_ultraboost.png`](evidence/15_medium_extra_roll_ultraboost.png) | **the extra-roll surprise on a MEDIUM board, naming the UltraBoost die** |
| G16 | [`evidence/16_hard_question_on_medium.png`](evidence/16_hard_question_on_medium.png) | a **Hard** question on the **Medium** board (FR-34, the other direction) |
| G17 | [`evidence/17_medium_four_players.png`](evidence/17_medium_four_players.png) | a **four-player** Medium game at the start |
| **G18** | [`evidence/18_fr40_choice_offered.png`](evidence/18_fr40_choice_offered.png) | **FR-40: five opponent pieces offered, and "Push it back" DISABLED - nothing auto-selected** |
| G19 | [`evidence/19_fr40_piece_selected.png`](evidence/19_fr40_piece_selected.png) | the same card after the active player chose a piece: the button is now enabled |
| **G20** | [`evidence/20_chain_and_D2_crossplayer.png`](evidence/20_chain_and_D2_crossplayer.png) | **a chained effect (FR-41, FR-42) and the D2 cross-player case, in one card** |
| G21 | [`evidence/21_surprise_three_steps_back.png`](evidence/21_surprise_three_steps_back.png) | the **Three steps back** surprise, a fourth distinct outcome |

**One honest limit on G1.** The four launch routes below (run.bat, the JAR, and each from a Hebrew-letter
path) were each performed separately, and each opened the game — the automation log records four distinct
process ids. But the main menu is a static screen, so the four captures came out **byte-identical**, and a
single image is kept. **The pixels therefore do not distinguish the four routes; the logs do.** G1 shows
what every route opened, not which one.

Method: real Win32 mouse clicks and key presses delivered to the real Swing window on a real 1920x1200
display, with every screenshot taken by `PrintWindow` against the verified game window only. Where moves
were chosen by a script rather than by a person, the result is labelled **automation-driven gameplay** - it
is genuine GUI interaction, but it is not a human play-test.

**Launch checks (N2-06 rows 4, 5, 6), all by genuine double-clicks inside real File Explorer windows:**

| N2-06 row | Check | Result on the CP1 ZIP (`1880c58`) |
|---|---|---|
| 5 | Double-click `run.bat` | **PASS** - window opens, responsive, **no console left behind** |
| **6** | **Double-click `EducationalLudo.jar`** | **PASS** - no association prompt, no error |
| 4/5 | `run.bat` from a path with Hebrew letters | **PASS** |
| **4/6** | **JAR from a path with Hebrew letters** | **PASS** - the Iteration 1 *Unable to access jarfile* failure did **not** reproduce |

**Confirmed on screen:** Medium 17x17 (track 52+64=116, 6 questions, 2 surprises, **figure G2**) and
Hard 19x19 (52+64+72=188, 9 questions, 3 surprises, **figure G3**) — in both, the board legend on screen
prints the same counts as the `LevelConfig` table in 3(c), which is the table checked against the code; the dice panels and the `Regular x (special - 1)` formula; the
turn order and the game clock; legal-move highlighting; a roll of 1 correctly passing the turn with all
pieces in the castle (FR-19); name validation rejecting empty fields; and the leave-game confirmation.

**FR-34 confirmed in the strongest possible way (figure G4):** on the **Medium** board a question appeared
with the **Easy** badge and "1 steps at stake", and on the **Hard** board both an **Easy** and a **Hard**
question appeared. **The level follows the square, not the board.**

**FR-35 and FR-36 confirmed on screen in both directions (figure G5):** a correct answer gave *"Correct!"*, named the
correct answer and moved the piece **1 square forward** (Easy); a wrong answer and a No Answer each gave
*"Not correct"*, named the correct answer, and moved the piece **1 square backward** (Easy) and **3 squares
backward** (Hard). In every case the reported correct answer matched the question's correct option.

### The No Answer defect, found on screen and fixed (decision D3, FR-35)

**This is the one defect the GUI run found, and the existing tests could not have found it.**

On `iteration-2` the **No Answer** button of the question card was **completely invisible**. It was laid
out, it held keyboard focus as the fourth Tab stop, and SPACE on it submitted `QuestionResult.NO_ANSWER`
correctly - but nothing was painted. Measured on the running application: the region below the options was
**a single uniform colour, pure white, across 80,400 sampled pixels**. So **a mouse user could never reach
decision D3's "answer nothing" route at all**, and a keyboard user landed on it blind.

Root cause: the button used `CustomButton.Variant.GHOST`, which is built for dark backgrounds, on the white
question card (`Theme.SURFACE`). GHOST paints no fill, a white border, a `Theme.TEXT_ON_DARK` (white) label
**and a white focus ring**, so setting only a foreground colour would have made the label readable while
leaving the keyboard focus indicator invisible.

**Which requirement this defect is against.** **No SRS requirement mandates a visible keyboard focus
indicator.** NFR-13 is **dice distribution** - *"in 10,000 simulated draws, each die value and surprise
outcome shall be within 2 percentage points of its expected probability"* - which is how the rest of the
code uses it (`DiceStrategy`, `RegularDiceTest`, `SurpriseFactoryTest`), and NFR-24 covers text size and
colour identification, not focus. The basis is therefore **decision D3** - an invisible button does not
deliver the approved "answer nothing" route to a player using the mouse - together with **FR-35**. The
focus-ring work is recorded as supporting D3's usability, not as satisfying a numbered requirement.

Fix (**PR #111**, mine, **merged 25/11**): use `Variant.SECONDARY` for that one button - the variant the four
answer buttons on the same card already use. `CustomButton` is unchanged, so the dark-background Exit button
keeps its styling. No gameplay rule, Model or Controller code is touched.

**Why `QuestionDialogTest`'s 23 tests missed it:** they assert behaviour - `getText`, `isVisible`,
`doClick`, the key binding, the submitted result - and every one of those passed while the button was
invisible, because none looks at a painted pixel.

**Regression test** (`test/View/NoAnswerVisibilityTest.java`, **5 tests**) therefore renders the real card
and measures the painted pixels. The label check is **WCAG 2.1 contrast**; the two focus checks count pixels
close to **`Theme.ACCENT`**, the colour the ring is drawn in, so a dark label cannot satisfy them.

**A first version of the focus test was itself wrong, and is worth recording.** It measured peak contrast
across the whole button - which the dark label satisfies on its own, so it would have passed with the ring
removed entirely - and it tried to establish focus by dispatching a `FocusEvent`. Probed on the real class,
`isFocusOwner()` stays **false** after such a dispatch, and `CustomButton` paints its ring only when that is
true, so no ring was ever rendered in that test. It asserted nothing. The replacement establishes focus
either through a test-only subclass overriding `isFocusOwner`, or - in a second test - by putting the real
card in a real window and **waiting until `isFocusOwner()` actually becomes true**.

Evidence that the tests catch what they claim:

| Mutation | Result |
|---|---|
| the original `GHOST` implementation | **3 of 5 fail** - contrast 1.00 for the label, 0 accent pixels for each focus check |
| **only** the focus ring disabled in `CustomButton`, nothing else | **2 of 5 fail**, both focus tests, "only 0 accent pixels"; the label test correctly still passes |
| the fix | **5 of 5 pass** |

**Verified in the running application after the fix:** the formerly blank region now holds **250 distinct
colours** (**figure G6**); Tab shows **696 `Theme.ACCENT` pixels** forming a visible blue focus ring
(**figure G7**); and a **mouse click** on the button - previously impossible - produced (**figure G8**) *"Not correct"*, *"The correct answer is: Burndown Chart"*
and *"Your piece moves 3 squares backward."* The disabled state is now visible grey as well.

#### A second rendering defect, found the same way: the UiKit thin bar (#115)

The No Answer button is not an isolated case, and that matters for the argument this section makes. While
checking #111 **by hand in the running game** on 25/11, Shafeek Saif found a **thin vertical bar drawn
before wrapped English text** on the cards.

**Cause.** `UiKit.setWrapped` wrapped every label in `<html><div>` and always prefixed the text with the
**left-to-right mark (U+200E)**. The mark exists so that a **Hebrew player name** keeps its left-to-right
order. But Swing's HTML renderer **paints that mark as a thin vertical bar** when the text has no
right-to-left letters at all - so every English label carried a stray bar.

**Fix (PR #115, Shafeek Saif, merged 29/11).** Add the mark only when the text actually needs bidi
handling, using `java.text.Bidi.requiresBidi`. One line of `View/components/UiKit.java`; no Model, no
Controller, no gameplay rule:

```java
String body = text != null && java.text.Bidi.requiresBidi(text.toCharArray(), 0, text.length())
        ? ltr(text) : text;
```

**Regression evidence** (`test/View/UiKitWrapTest.java`, **4 tests**, the last +4 of the 709):

| Test | What it pins |
|---|---|
| English text gets no left-to-right mark | the defect itself cannot come back |
| text starting with a Hebrew player name keeps the mark | the fix did not break the reason the mark was there |
| an English sentence with a Hebrew name inside keeps the mark | the mixed case, which is the realistic one |
| the mark is not doubled; empty and null text give an empty label | the guard and the boundary cases |

**Why it belongs here.** Like the No Answer defect, it was **invisible to every behavioural test** - the
label's `getText()` was correct throughout, and nothing in the suite looked at what was painted - and it
was found by a person looking at the running program. Two independent defects of the same kind, in the same
iteration, are the evidence behind the Iteration 3 action below, not an anecdote.

A stale source comment claiming *"Space or **Enter** presses it"* was also corrected: probed on the real
class, the only binding is SPACE (pressed and released, `WHEN_FOCUSED`), ENTER maps to null, and the button
is not the default button. No Enter binding was added, because no requirement asks for one.

### NFR-04 measured on screen - two separate kinds of evidence

These must not be conflated, so they are listed apart.

**(a) Visible-window harness, 30 squares.** An isolated harness compiled **against the released JAR** puts
the **real production `BoardComponent`**, bound to a real `GameModel`, into a **real visible window**, and
runs the real `animateAlong` for the longest Hard move (Regular 6 x (UltraBoost 6 - 1) = 30 squares). The
measurement ends **after the final frame is actually painted**, not when the callback fired.

| Run | Frames repainted | ms to callback | **ms on screen** |
|---|---|---|---|
| 1 | 53 | 1222 | **1306** |
| 2 | 60 | 1230 | **1313** |
| 3 | 61 | 1216 | **1301** |
| 4 | 61 | 1215 | **1296** |
| 5 | 63 | - | **1311** |

The harness window mid-move is **figure G9**.

Mean about **1305 ms**, headroom about **695 ms** under NFR-04's 2000 ms. 53-63 repaints for 30 squares is
about two painted frames per square, so the movement really is animated square by square. **This is a real
component in a real window - but it is not the full game being played.**

**(b) Inside a complete running game, measured from outside the process.** The board region is completely
static at rest (0 of 29 frame pairs changed over 2.5 s), so a move can be bounded externally: t0 at the
mouse click on the piece, t1 at the last capture where the board still changed. Resolution about 90 ms.

**16 valid in-game measurements on a Hard game, every one under 2000 ms**, the longest being **1578 ms for a
10-step move** (`5 x (3 - 1) = 10 steps`).

> **Read the evidence filename carefully.** That measurement is saved as `ingame_move_30_1577ms.png`, and
> the **30 is the attempt number, not a number of squares** — the capture loop names its files
> `ingame_move_<attempt>_<ms>ms.png`. The move it shows is **10 steps in 1577 ms**. No 30-square move was
> produced by natural play in this run.

**The 30-step formula was seen on screen** in the same run (**figure G11**): on a Hard board a roll of
Regular 6 with UltraBoost 6 printed `6 x (6 - 1) = 30 steps` in the dice panel. That is the formula and the
bound displayed live by the real game - but it is **not** a timed 30-square animation, because on that turn
every piece was still in the castle and a 6 brings a piece out rather than moving it 30 squares. **The
timed 30-square move inside a full game is still open.**

That 10-step figure is **not** a weaker version of the 30-square case. The budget is
`max(260, min(1200, steps x 120))`, so **any move of 10 squares or more is already at the 1200 ms cap** - a
10-step and a 30-step move are given exactly the same budget. The 30-step move paints more intermediate
frames, so the two are not identical, but the in-game figure is at the cap and under the limit.

### Surprise squares reached on screen (28/11/2026)

**Until 28/11 no surprise square had ever been reached in a GUI run**, and this report said so. One has now
been reached, by automation-driven gameplay on the merged baseline `06e2ab2` in a Hard two-player game
(**figure G10**, `evidence/10_surprise_card_skip_turn.png`, game clock 00:06:56).

The card read:

> **Surprise square** - **Skip your next turn** - `30% chance` - `Tester's turn`
> "You will miss your next turn, and any extra roll from a 6 is cancelled."

Three things are confirmed by that one card, on screen rather than only in a test:

* **FR-39** - landing on a surprise square triggered **exactly one** outcome, named and explained.
* **Decision D2** - the badge says **"Tester's turn"**, and Tester was the **active player**. The turn
  outcome fell on the active player.
* **Decision D5, ratified the same day** - the card states *"any extra roll from a 6 is cancelled"*, which
  is precisely the rule the Product Owner ratified (Q56). The behaviour the register and
  `EffectResolutionTest` describe is the behaviour the player is told about.

**What this still does not cover.** The outcome drawn was a **turn** outcome, which moves no piece. The
**"move an opponent" case (FR-40), where the active player chooses which opponent piece moves, has still
not been seen on screen**, and neither has a **chained effect**. Those remain open, and the automated tests
remain their only evidence.

**The bounded full-game attempts of 28/11, and what actually came of them.** Two bounded runs were made on
the merged baseline, in a Hard two-player game driven through the real GUI. They are reported here in full,
including a defect in **my own tooling**, because the alternative is a misleading count.

| Run | Bound | What really happened |
|---|---|---|
| 1 | 450 turns / 25 min | About 70 turns of genuine play, clock to 00:06:56. Reached the surprise square above. Ended early on a bug in my script (a keyword clash in its own logging). |
| 2 | 400 turns / 25 min | Dismissed that surprise, answered one Easy question, then **jammed for 22 minutes on a single Medium question card**. |

**The jam was my script's fault, not the game's.** It looks for the orange **Continue** button anywhere in
the card. On a **Medium** question card the amber **"Medium" level badge** near the top matches the same
colour test, so the script clicked the badge instead of answering, about 114 times. The run's own counter
reported "116 cards"; **de-duplicating the captures by card content shows only 3 distinct cards** - one
surprise and two questions. **The 116 figure is withdrawn.** The script now searches for Continue only in
the lower part of the card, and stops with an explicit error if the same card returns four times, so this
cannot be mistaken for progress again.

**What the jam does say about the application, and it is positive.** For 22 minutes the card stayed
correctly modal, the window stayed responsive, and the board correctly refused to advance while a special
square was still unresolved - which is the `RESOLVING` phase of NFR-09 doing exactly what it should.

**A third bounded run, after the script was fixed, played a complete game.** 209 turns, ending in
`GAME_OVER`: the real results screen, **figure G12**.

> **Game Completed!** - `Difficulty: Hard` - `Duration 00:49:11` - `2 players`
> **1st place - Tester (Yellow)**, **2nd place - Mohamed (Red)**

That closes **FR-43 to FR-47 on screen**: the game ended when all but one player had finished, the ranking
is in finishing order with each player's colour, and the duration is shown. **FR-47 is the thinnest
requirement in the whole Iteration 2 range** - two automated tests - so seeing the results screen itself
matters more here than elsewhere. The 00:49:11 duration includes the 22 minutes the previous run spent
jammed on a card, so it is a measure of the session, not of how long a game takes to play.

**Three of the six surprise outcomes were drawn and read on screen**, with their Table 2 chances printed on
the card:

| Outcome | Chance shown | What the card said | Confirms |
|---|---|---|---|
| **Skip your next turn** (twice) | 30% | "You will miss your next turn, and any extra roll from a 6 is cancelled." | FR-39; **D2** (the badge named the **active** player both times); **D5** as ratified (Q56) |
| **Extra roll!** | 10% | "Roll again right away with the Regular + UltraBoost dice. This roll does not count for the rule of 6." | **Q27 / SRS Table 2** - the surprise roll uses Regular + UltraBoost, and does not feed the rule of 6 |
| **Push an opponent back** | 10% | "A regular die is rolled: an opponent piece on the shared track moves back half of the result, rounded up. **You choose which piece.** Regular die: 4. The piece you choose moves back 2 squares." | **FR-40**, including the half-rounded-up arithmetic (4 -> 2) |

**One careful distinction on FR-40.** The "Push an opponent back" outcome **was drawn**, and the card states
the rule and the player's role in it. But that card also ended with *"No opponent piece is on the shared
track, so this surprise does nothing"* - by then one player had three pieces home and the other two - so
**the piece-selection interaction itself was still not exercised**. What is now evidenced on screen is that
the outcome occurs and announces the rule correctly; what is still **not** evidenced on screen is a player
actually choosing between candidate opponent pieces. That remains covered by the automated tests only.

**And still not seen on screen:** a **chained effect** - one card leading to another - which the automated
tests show is rare in natural play (2 chain steps in five full games).

**So, across the three bounded Hard runs of 28/11:** a complete Hard game to the results screen, **four
surprise cards covering three distinct outcomes**, and question cards carrying **Easy, Medium and Hard**
badges on the Hard board (FR-34 three times over).

### FR-40, a chained effect, and the D2 cross-player case - all on screen (28/11)

**These were the three largest gaps in this report's evidence, and a single four-player Hard sequence
closed all three.** It is worth setting out exactly, because it is also the one place where the
application explained its own rule to the player better than our documents did.

**Step 1 - the choice is offered, and nothing is auto-selected (FR-40, figure G18).** A surprise drew
**"Push an opponent back"** on Shafeek's turn:

> **Surprise square** - **Push an opponent back** - `10% chance` - `Shafeek's turn`
> "A regular die is rolled: an opponent piece on the shared track moves back half of the result, rounded
> up. **You choose which piece.**"
> **"Regular die: 1. The piece you choose moves back 1 square."**
> **Choose the piece to push back:** `Mohamed - piece 1` `Mohamed - piece 2` `Mohamed - piece 3`
> `Rakan - piece 3` `Tester - piece 1`

Five opponent pieces from three different opponents, and the **"Push it back" button was disabled**. That
is the FR-40 requirement that nothing is auto-selected, and it was **measured rather than eyeballed**: the
button's mean colour was **RGB 148,157,183** (grey, disabled) before any piece was chosen.

**Step 2 - the player chooses, and only then can the effect be applied (figure G19).** After clicking
`Mohamed - piece 2`, the same button measured **RGB 251,143,68** (orange, enabled). The transition from
disabled to enabled happens **only** on the active player's choice.

The arithmetic is on the card too: a regular die of **1** gives **1 square** back, which is the
half-rounded-up rule of FR-40.

**Step 3 - the push set off a chain, and the chain crossed players (FR-41, FR-42 and decision D2,
figure G20).** Pushing Mohamed's piece back one square landed it on **another surprise square**, which
opened a **second card** immediately:

> **Surprise square** - **Skip your next turn** - `30% chance` - `Shafeek's turn`
> "You will miss your next turn, and any extra roll from a 6 is cancelled."
> *"**This square was reached by Mohamed's piece during Shafeek's turn.**"*

Three things at once, none of which had been seen on screen before:

1. **A chained effect (FR-41, FR-42)** - a surprise movement activated the square it landed on and opened
   a second card. The automated tests measure chains as rare in natural play (2 chain steps in five full
   games), and this is the first one ever observed in the running application.
2. **The D2 cross-player case** - the square was reached by **Mohamed's** piece, but the skip falls on
   **Shafeek**, the active player. This is exactly the half of decision D2 that the acceptance tests record
   as **never occurring in natural play** (`[T2-15 D2] turn outcomes reached by natural play: 7, of which
   opponent-triggered: 0`). It occurred here, and the behaviour matches the approved decision.
3. **The application explains it.** The line *"This square was reached by Mohamed's piece during Shafeek's
   turn"* is the game telling the player why the outcome landed where it did. A player meeting D2 is not
   left guessing.

**A fourth distinct surprise outcome, "Three steps back", was also drawn** (figure G21): *"The piece that
landed here moves three steps backward."*, 30% chance. **Four of the six outcomes have now been read on
screen**: Skip your next turn, Extra roll!, Push an opponent back, and Three steps back.

> **How this was reached, stated plainly.** The automated run stopped itself on the "Push an opponent back"
> card - correctly, because its `STUCK` guard saw the same card four times and my script has no rule for a
> piece-choice card. **The three steps above were then driven by hand through the same automation** (real
> Win32 clicks on the real window), not played by a script. They are still **automation-driven** actions
> rather than a human play-test, but the choice of which piece to push was mine, not a script's.

### A four-player Medium game, and the Q27 rule confirmed on Medium (28/11)

A fourth bounded run played a **four-player Medium game** - Mohamed, Shafeek, Rakan and Tester - for **420
turns** and **14 distinct cards**, with no jam and without ever losing the foreground. Two results from it
are worth recording.

**1. The extra-roll surprise, on a Medium board, names the UltraBoost die (figure G15).** This is the rule
this report has been asserting in text since 23/11, now shown in the running game. The card read:

> **Surprise square** - **Extra roll!** - `10% chance` - `Shafeek's turn`
> "Roll again right away with the **Regular + UltraBoost** dice. This roll does not count for the rule
> of 6."

and the dice panel beside it shows this game's own special die as **Boost (1-3)**. So the surprise roll
really does use **UltraBoost on a level whose own die is Boost** (SRS Table 2, Q27) - which is exactly why
**a Medium movement can exceed 12** and why every statement about "the longest Medium movement" in this
report carries the qualifier *"from the level's own dice"*. **The measured bound of 24 and the arithmetic
bound of 30 now rest on a rule confirmed on screen, not only in a test.**

**2. FR-34 in the other direction (figure G16).** A **Hard** question appeared on the **Medium** board, with
the Hard badge and "3 steps at stake". Earlier evidence had an Easy question on Medium and Easy, Medium and
Hard questions on Hard; this completes the picture. **The level follows the square, not the board, in both
directions.**

**The in-game NFR-04 timing attempt of 28/11 failed, and produced no usable figure.** The run timed every
move it made - 245 of them - by capturing the dice panel first, so the step count behind each timing would
be readable on the evidence, then polling the board until it stopped changing. **Only the slowest eight
were kept, and all eight sat at 6070-6080 ms, which is the poll cap itself.** A measurement that reaches
its own cap is a floor, not a duration, so **none of them is a move time and none is reported as one.**

Two things were established while diagnosing it, and they are worth keeping:

* **The board really is static at rest** - 1 of 72 frame pairs differed over six seconds with no input -
  so "wait until the board stops changing" is a sound method in principle.
* The fault is in the harness, not the game: it **kept only the eight slowest** measurements and those are
  precisely the ones that hit the cap, so the distribution that would have carried the answer was thrown
  away. The script now stores every measurement and flags the capped ones.

**The fifth run, with every measurement stored, did produce usable in-game timings.** On the four-player
Hard game, **39 of 54 measurements completed inside the cap** and are therefore real spans; the other 15
hit the cap and are discarded. Each measurement captures the **dice panel first**, so the step count behind
it is readable on the evidence rather than asserted here.

| Steps (read from the saved dice panel) | Measured span | Frames repainted |
|---|---|---|
| **24** (`6 x (5 - 1)`) | **2018 ms** | 18 |
| 16 (`4 x (5 - 1)`) | 1971 ms | 17 |
| 10 (`5 x (3 - 1)`) | 1918 ms | 17 |
| median of all 39 | **1439 ms** | - |

**These spans include about 220 ms that are mine, not the game's.** The measurement starts just before the
click, and the click helper sleeps 0.12 s + 0.04 s + 0.06 s before the mouse-up that actually starts the
move. Subtracting that, the **24-step move took roughly 1.80 s on screen** and the median move roughly
1.22 s - **both under NFR-04's 2000 ms**. The raw figure is given first because it is what was measured;
the correction is stated rather than silently applied.

**A 24-step move is a much stronger result than it looks.** The animation budget is
`max(260, min(1200, steps x 120))`, which **saturates at ten steps**, so a 24-step move and a 30-step move
are given **exactly the same 1200 ms budget**. The in-game evidence previously reached only 10 steps; it
now reaches 24, which is at the same cap as the longest move in the game.

**What is still open on NFR-04:** a **30-square** move arising in natural play and timed on screen, and a
human stopwatch beside it. The figures that already stood are unchanged: the visible-window harness at
about **1305 ms** for a real 30-square move, and the 16 earlier in-game measurements all under 2000 ms.

**What this run did not produce.** **This four-player Medium game did not finish** - the run hit its
28-minute bound at turn 420 with all four players still on 0 of 4 pieces home, which is consistent with
the automated games, where a four-player Medium game takes 767 to 1153 rolls. Both surprises drawn were
outcomes already seen (one skip-turn, one extra roll), so **no new surprise outcome, no FR-40 piece
selection and no chained effect** came out of it.

> **Superseded on 29/11.** The conclusion drawn here at the time - *"no complete Medium game has been
> played on screen, by a person or by a script"* - **no longer holds.** A **two-player** Medium game was
> played to the results screen on 29/11; see "A complete Medium game on screen" below. The four-player
> bound was the problem, not the level.

**A 30-square move was not produced by natural play** in the bounded run, so case (b) covers up to 10 steps.
13 further attempts could not be timed: when a legal piece is highlighted it **glows**, so the board never
goes quiet and the external timer hits its limit. Those are **measurement timeouts, not slow moves**, and
are excluded rather than reported as failures.

### A complete Medium game on screen, and a fifth surprise outcome (29/11/2026)

**Method: G** - automation-driven gameplay (real Win32 clicks on the real window, moves chosen by a
script). **Not a human play-test.** The game was started from the **release-verification ZIP itself**
(`fb6d66b`, SHA-256 `b947c24f…`), extracted to a plain path, launched with `run.bat`.

**A complete Medium game was played to the results screen.** This closes the item that had been open
since 28/11: *"no complete Medium game has been played on screen, by a person or by a script."*

| What the results screen showed | |
|---|---|
| Heading | **"Game Completed!"** |
| Difficulty | **Medium** |
| Players | 2 |
| Duration on the screen | **00:49:23** |
| 1st place | **Mohamed - Red** |
| 2nd place | **Rakan - Yellow** |

Setup: 2 players on Medium (17x17, 52 + 64 = 116 track squares, 6 question and 2 surprise squares).
**Two players, not four, on purpose:** a model measurement over 40 seeded games put a 2-player Medium game
at **224-409 rolls (median 320)** against **673-1284** for four players, which is why the four-player
attempt of 28/11 ran out of its bound at turn 420. The choice was made from that measurement, not by
guessing.

**The duration on the screen is a session time, not playing time.** The 00:49:23 includes about five
minutes during which the game sat untouched on an open card while my own tooling was broken - see below.
It is what FR-46 displays, and it is reported as shown, but it should not be read as "a Medium game takes
49 minutes".

#### A fifth surprise outcome, read on screen for the first time

| Outcome | Chance shown | Status |
|---|---|---|
| **Jump to the finish!** | 10% | **NEW on screen (29/11)** - *"Your piece jumps straight to its finishing square, ignoring exact steps and blocks."* |
| Push an opponent back | 10% | seen again, **on Medium**, with the FR-40 choice offered and the "Push it back" button greyed out until a piece was chosen |
| Extra roll! | 10% | seen again, **on Medium**, naming the **Regular + UltraBoost** dice - the Q27 / Table 2 rule, on a board whose own special die is Boost |
| Skip your next turn | 30% | seen again, badge naming the **active** player (D2) |

**Five of the six outcomes have now been read on screen.** The one still unseen is **"Back to the
castle"** (10%). All six are drawn in the automated model runs.

**The No Answer button was visible on every question card of this run**, on Medium as well as Hard - the
#111 fix holding in the running game, on a board it had not been photographed on before.

#### A defect in my own tooling, recorded rather than hidden

**The first run did not finish the game, and the fault was mine, not the game's.** At game clock
**00:44:12**, with both players on **3 of 4 pieces home**, the driver stopped being able to dismiss
question cards and burned the rest of its 899-turn bound pressing ESC at a card that was waiting for a
click.

* **Cause.** The driver locates the card panel inside a fixed search window. A question card that shows
  the four answers, the **No Answer** button **and** the answer feedback at once is **taller than that
  window**. The card then filled the search region, merged with the dimmed board, and no buttons were
  found inside it. **The game was drawing a perfectly good, enabled "Continue" button the whole time.**
* **Fix.** Find the primary action by its **accent colour** - every enabled primary button on these cards
  is the same orange, while a disabled one is grey - instead of by geometry, which depends on the card's
  height. Verified against all five captured card layouts before the run was resumed.
* **Result.** The same live game was resumed from exactly where it jammed and **ran to the results
  screen**.

**A second tooling defect, in the same run.** After the game ended, the driver kept reporting an
unreadable card: its "results screen" test asked whether the board area was dark **and no modal was
dimming it**, but that modal test only measures how dark the same area is - and the results screen's dark
background satisfies it exactly as a card does. **The game had finished correctly; the driver could not
tell.** Completion was confirmed by capturing the window directly (figure above). The test now asks for a
dark board **and the absence of a white card panel**, which separates the two states properly.

Neither defect is a defect of the game, and **neither is reported as one**. They are recorded because the
same report argues that on-screen testing finds what unit tests miss; a harness that silently stops
driving the game would have made that argument on false evidence.

### A third rendering defect, found the same way and now fixed (#119, merged 01/12)

**The most visible of the three, and the only one found after the code freeze.** On the frozen code the
question card **cut the end of the question text**. Shafeek Saif found it on 30/11 by looking at the
running game. It was taken as a **release-blocking exception to the freeze** and **merged as #119 on
01/12**, so the submitted code no longer has it.

**Cause.** The card is a fixed-width `BoxLayout` column. The question text is a left-aligned wrapped
label; the answer grid was a **centred** row. `BoxLayout` aligns children to one another, so a centred row
beside a left-aligned one shifts the label right by half the difference. The card does not grow, so the
surplus is never painted.

Measured on the frozen code, laying the card out exactly as `ModalOverlay` does - the card is given its
size, and each container lays out its own children:

```
Q-036  card=560x455  question.text width=294  preferred=500  CUT
```

The label gets **294 px where its text wraps at 500 px**, so about two fifths of every line is lost.
Q-036 reads only *"Which statement about verification an"* (**figure G27**). With #119 the same render
gives `width=502 preferred=500 FITS` (**figure G28**).

**Confirmed on screen, not only in a harness (01/12).** The game was started from the submitted code with
`run.bat` and driven to a question square on a Hard board. The card showed:

> *"In the State design pattern, the behavior of an object when…"*

and stopped there, with an ellipsis where the rest of the sentence should be, and the question text
visibly further right than the answers below it (**figure G29**). This is **G** - automation-driven
gameplay, real clicks on the real window.

| How far it reaches | Measured |
|---|---|
| Reported by Shafeek Saif | **25 of the 36** course questions; **8 of 36** "The correct answer is" lines |
| The same two tests on the Product Owner's machine | **all 36** questions and **all 36** answer lines |
| Where a player meets it | **every question card**, so every Medium and Hard game |

The two machines disagree because this is font-metric and display dependent, so **the cut can be worse on
a grader's machine than on the machine that found it**.

**Why no test caught it.** The same reason as the other two: the existing card tests give every component
its own preferred size, which is exactly the condition under which this defect cannot appear. The card
only misbehaves when it is given a fixed width and left to lay itself out - which is what the overlay does
in the running game.

**The fix, and the evidence behind it.** #119 sets the answer grid and the No Answer row to the same left
alignment as the question text (two lines of `View/QuestionDialog.java`) and adds `QuestionCardTextTest`,
which checks all 36 questions. Verified independently before it merged:

| Tree | Result |
|---|---|
| `af9f605` + #119 (before merging) | **711/711**, 0 failed, 0 skipped, 0 aborted (60 containers) |
| the same, with only the two production lines reverted | **709 passed, exactly 2 failed** - the two new tests, and nothing else |
| the merged baseline `5256402` | **711/711** - confirmed again on 02/12 |

So the new tests fail for this defect and only for it.

### A fourth, narrower cut: the answer button, now fixed (#123, merged 02/12)

**One answer in the whole bank still does not fit its button on the submitted code.** Measured across all
**144** answers of the 36 questions, laid out as the overlay does: exactly **one** overflows - **answer A
of Q-036**, which needs **671 px** of width in **462 px** of room (**figure G32**). It is the **correct**
answer, so a player who reads it sees *"…Validation: are we"* and has to guess the rest.

**The Product Owner's decision changed on 02/12.** It was first recorded as "leave it" on the grounds that
the question itself read in full. Shafeek Saif then measured that the one answer that did not fit was the
**correct** one - the answer a player must read to learn anything from the card. The decision became
**take the fix**, as a second focused exception to the freeze, and it **merged as #123** (`898c81f`).

**The fix.** `CustomButton` gains an optional wrap width, so a long answer breaks at spaces into lines and
the button grows in **height**, not width; every other button keeps the default of 0 and takes the same
code as before. `QuestionDialog` sets the wrap width on the four answer buttons only.

Verified independently on the merged code:

| Check | Result |
|---|---|
| Full suite | **717/717**, 0 failed, 0 skipped, 0 aborted (61 containers) |
| Answers measured / overflowing | **144 / 0** (was 144 / 1) |
| Questions with cut text or cut correct-answer line | **0 / 0** |
| Only the `setWrapWidth` call reverted | **716 passed, exactly 1 failed**, naming exactly `[Q-036 A]` |
| `QuestionDialogTest`, `NoAnswerVisibilityTest`, `UiKitWrapTest`, `MvcDependencyTest` | 23, 5, 4, 4 - all unchanged, **no MVC regression** |

With the fix, answer A breaks onto a second line and the correct answer reads in full (**figure G33**,
against **G32** before it); No Answer, the feedback block and Continue are unchanged.

**One measured caution, kept on purpose now that it has merged.** `ModalOverlay` clamps a card to the
window height rather than scrolling it, and the taller card grows the worst case from **590 px to
668 px**. Measured against the real window:

| Window | Room for the card | Q-036 answered card |
|---|---|---|
| **1280 x 760 (the default)** | 699 px | **fits**, 31 px to spare |
| 1280 x 728 (a 1366x768 laptop with a taskbar) | 667 px | clipped by 1 px |
| 1280 x 720 | 659 px | clipped by 9 px |

**All 144 answers fit at the verified default window size.** Only Q-036 reaches 668 px; no other answered
card exceeds 667 px. On a screen short enough to shrink the window below about **756 px** that one card
could lose its lower edge. Letting the overlay scroll a card that does not fit is an Iteration 3 change,
not a freeze one.

### What the three rendering defects have in common

Three defects in one iteration - an **invisible button** (#111), a **stray bar** before wrapped text
(#115) and a **cut question** (#119) - were all invisible to the automated suite and all found by a person
looking at the running program. In each case the tests asserted behaviour, or sized each component on its
own, and in each case the defect lives in what the layout actually paints. That is the evidence behind the
Iteration 3 action, and it is a stronger argument than any one of them alone.

### Manual release checks recorded by Rakan on computer 1 (N2-06, #109)

**These are Rakan's results, run by hand on his machine. They are not mine and are not automation.** They
are recorded here because they cover exactly the scenarios my automated GUI run could not reach.

| N2-06 row | Check | Result |
|---|---|---|
| 1 | ZIP structure | PASS, 169 files, one top folder, no backslash, no `build/` |
| 2 | JAR manifest and Java 17 class files | PASS, 261,533 bytes |
| 3 | Suite in the staged copy | **PASS, 685/685** |
| 4 | `java -jar` from a Hebrew-letter path | PASS (computer 1) |
| 5 | **Double-click `run.bat`** | **PASS** (computer 1, Rakan) |
| 6 | **Double-click `EducationalLudo.jar`** | **PASS** (computer 1, Rakan) |
| 7 | **Easy, Medium and Hard each start and accept a roll** | **PASS** (computer 1, Rakan) |
| 8 | **A full game reaches the results screen** | **PASS** (computer 1, Rakan) |
| 9 | Checks 1-8 on a **second computer** | not run on this CP1 artifact; run on the **final** ZIP on 03/12 - see "The final release, on both computers" |

Row 7 and row 8 are the two things this report could not otherwise claim: **an Easy game, and a complete
game played through to the results screen.** They are Rakan's manual evidence, and nothing in my automated
run is presented as covering them.

### Hebrew letters in the path: it depends on the machine, not on the game (01/12)

Two of us ran the same check and got opposite results. The difference decides what the graders are told,
so it is written out.

| | **Product Owner's machine** | **Release manager's machine** (#118) |
|---|---|---|
| Windows | Windows 11 Pro 10.0.26200 | Windows 11 |
| System locale | **he-IL** (Hebrew) | **en-US** |
| ANSI code page | **1255** (Hebrew) | **1252** (Western European) |
| OEM code page | 862 | - |
| `java -jar`, full path, Hebrew-letter folder | **PASS** - window opens, nothing on stderr | not reported |
| Double-click `run.bat`, Hebrew-letter folder | **PASS** | first attempt **opened nothing** |
| Double-click `EducationalLudo.jar`, Hebrew-letter folder | **PASS** | **FAIL** - `Unable to access jarfile …???…` |
| Both double-clicks, path with **no** Hebrew letters | **PASS** | **PASS** |

**The cause is the system ANSI code page, not the game.** The Windows Java launcher converts the path it
is handed through the system ANSI code page. Code page **1255 contains the Hebrew letters**, so the path
survives and the JAR is found; code page **1252 does not**, so the letters become question marks and the
launcher reports a file it cannot open. The same JAR, in the same archive, behaves differently on the two
machines, and nothing in the program is involved.

**What this means for the submission.** The Iteration 1 advice - *"start it with `run.bat`, because
`java -jar` can fail from a Hebrew-letter path"* - **is not sufficient**, because on the en-US machine the
`run.bat` double-click from such a folder was unreliable too. The instruction that holds on both machines
is the one added to the Iteration 2 README in **#120**:

> **Unzip into a folder whose path contains no Hebrew letters.**

A grader's machine is far more likely to be en-US than he-IL, so this is not a footnote: it is the
difference between the program starting and not starting.

### The release artifact must be one file, not two rebuilds

**Rakan's ZIP and mine, both built from `1880c58`, do not match:**

| | Rakan (computer 1) | Mohamed (computer 2) |
|---|---|---|
| Files | 169 | 169 |
| Tests | 685/685 | 685/685 |
| **JAR size** | **261,533 bytes** | **263,868 bytes** |
| **SHA-256** | `750414c8d76d140a...2b7878248` | `1b6a49997d3a079f...7620918e` |

There are **two independent reasons** a rebuild cannot reproduce a checksum, so "the SHA-256 should match
while `iteration-2` stays at 1880c58" does not hold:

1. **The ZIP embeds build timestamps.** Measured here: the same commit built twice on the same machine gave
   different SHA-256 values, and the entry timestamps span the moment the JAR was rebuilt.
2. **The JARs themselves differ in size** - 2,335 bytes - from identical source. That is a toolchain
   difference between the two machines (this one is Temurin 17.0.17+10), not a content difference.

**So row 9 must be run on a byte-identical copy of one artifact, not on an independently rebuilt one.** The
procedure is: build the final ZIP once, after the approved merges; record its SHA-256; copy that exact file
to the second computer; verify the hash there with `Get-FileHash -Algorithm SHA256` before testing.

### What has not been verified yet

This list is what an examiner should treat as **not** evidenced. Everything else in 3(e) is measured.

> **0. The rendering defects are all closed.** Four were found this iteration by looking at the running
> program, and all four are fixed in the submitted code, each with a regression test that fails on the old
> code: the invisible No Answer button (**#111**), the stray bar before wrapped English text (**#115**),
> the question-text cut that affected **every** question card (**#119**, 01/12) and the answer-button cut
> of Q-036 - the **correct** answer, 1 of 144 (**#123**, 02/12). The last two were Product-Owner approved
> exceptions to the code freeze. The suite went 709 -> 711 -> **717**.
>
> **The one caution that survives** is in 3(e): the taller Q-036 card fits the default 1280x760 window
> with 31 px to spare, and could lose its lower edge on a window below about 756 px. No other card is
> affected.

1. **A human playthrough** of a complete Medium and Hard game by one of us, from the menu to the results
   screen (scripts M1 and M2; the short version is `Iteration2/docs/T2-15_ManualChecklist_CP1.md`).
   **A complete Hard game has now been played to the results screen through the real GUI** (figure G12) -
   but by a script choosing the moves, not by a person judging the board, so it is automation-driven
   gameplay and **not** the human play-test M1 and M2 ask for. A complete Medium game has since reached the
   results screen too, script-driven (29/11, figure G25, and on the submitted ZIP on 03/12, N2-06 row 8, computer 2). Rakan Ziyan played a full game by hand on computer 1 (N2-06 row 8, #109); that is
   his evidence, recorded above under his name, and it is not a substitute for the scripted M1/M2 run.
2. **The second computer** (N2-06 row 9) - **done on 03/12, by automation.** Rows 1-8 passed on a
   byte-identical copy of the final archive (`da28a6e6…`, checked with `Get-FileHash` before it was
   opened). On computer 2 the double-clicks and the game were driven by a script with real mouse and
   keyboard input, and Mohamed Zereny then repeated **both double-click launches by hand**; the game opened
   almost immediately (not timed). The hand-played full game on this file is Rakan Ziyan's, on computer 1.
3. **A 30-square move produced by natural play, timed on screen** (NFR-04). **Much closer after 28/11:**
   a **24-step move was timed in a real game at 2018 ms raw, about 1.80 s once my own 220 ms of click
   pacing is subtracted**, with a median of 1439 ms over 39 valid measurements. Since the animation budget
   saturates at ten steps, a 24-step and a 30-step move share the same 1200 ms budget. A visible-window
   harness still covers the true 30-square case at about **1305 ms**. What is missing is the **30-square**
   case arising in natural play, with a human stopwatch beside it.
4. **One of the six surprise outcomes.** **FR-40's piece choice and chained effects are now closed on
   screen** (figures G18-G20), as is the **D2 cross-player case**. Five of the six outcomes have been read
   on screen - Skip your next turn, Extra roll!, Push an opponent back, Three steps back and (29/11) Jump
   to the finish!. **Back to the castle has not**, and is covered by the automated tests only, where all
   six are drawn.
5. **Decision D1 only.** **D2, D3, D4 and D5 are all approved** - D4 and D5 ratified by the Product Owner
   on 28/11/2026 (issue #75), neither needing a gameplay change. **D1 stays OPEN** and needs the course
   staff's answer on Q7/Q35; it is not closable by the Product Owner. US-2.2 was accepted on 28/11
   **against the written SRS**, with D1 recorded as an unresolved clarification and the implementation
   unchanged.

6. **Story acceptance.** On 28/11/2026 the Product Owner accepted US-2.2 and conditionally accepted
   US-2.1, US-2.3 and US-2.4. On 03/12/2026 the Product Owner **accepted all four** in
   [#66](https://github.com/shafeekseef81-svg/Sharks/issues/66), carrying items 1, 3 and 4 above as
   documented limitations, not as met; that change to the internal conditions was agreed by the team on 03/12 (#66, #130).
   The full record, with each decision quoted, is `Iteration2/docs/T2-15_AcceptanceRecord.md`.

## 6. What finishing this report needs

| # | Needed | Depends on |
|---|---|---|
| 1 | Run the manual scripts M1 and M2 (a complete Medium and Hard game played by a person) and paste the filled-in tables in as 3(e) evidence | Not done; carried as a documented limitation (PO, 03/12, #66) |
| 2 | ~~Run N2-06 row 9 on a second physical computer~~ **Done 03/12** on a byte-identical copy (`da28a6e6…`), by automation; both double-clicks also repeated by hand by Mohamed Zereny | - |
| 3 | ~~Build the final submission ZIP once~~ **Done 03/12** by Rakan Ziyan from `379e7c2`: 214 files, 717/717, SHA-256 `da28a6e6…6502eb` | - |
| 4 | Stopwatch a 30-square move on screen inside a full game (the last open part of NFR-04) | Not done; carried as a documented limitation (PO, 03/12, #66) |
| 5 | Settle **D1** | the course staff's answer on Q7/Q35. **D4 and D5 were ratified on 28/11/2026** and are closed |
| 6 | Export this text as `iteration2_report_Sharks` (Word and PDF), continuing `iteration1_report_Sharks`: keep its structure and numbering and add Iteration 2 as the new iteration rather than replacing it | all of the above |

**This file is the source text, not the deliverable.** The deliverable is the Word and PDF
`iteration2_report_Sharks`, continuing `iteration1_report_Sharks`. The export keeps the final numbers and
the measured evidence; it does not carry the pull-request history, which belongs here and in the Scrum
Report.
