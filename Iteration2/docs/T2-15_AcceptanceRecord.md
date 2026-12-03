# T2-15: Product Owner acceptance record, Iteration 2

Task **T2-15** · Issue [#66](https://github.com/shafeekseef81-svg/Sharks/issues/66) ·
Product Owner: **Mohamed Zereny** · Stories [#48](https://github.com/shafeekseef81-svg/Sharks/issues/48),
[#49](https://github.com/shafeekseef81-svg/Sharks/issues/49),
[#50](https://github.com/shafeekseef81-svg/Sharks/issues/50),
[#51](https://github.com/shafeekseef81-svg/Sharks/issues/51)

Issue #66 asks for **"PO acceptance recorded for each story"**. This file is that record: one block per
story, with the evidence behind it and what is still missing, so the acceptance is a judgement on stated
evidence rather than an impression.

**Baseline for every figure here: `iteration-2` `06e2ab2`, suite 705/705** (0 failed, 0 skipped,
0 aborted), re-run 28/11/2026 on Temurin 17.0.17+10.

> **The Product Owner recorded all four decisions on 28/11/2026** in
> [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66). They are quoted verbatim in each
> block. **Three of the four are CONDITIONAL**, and the conditions are the open items listed under each
> story and collected at the end of this file. **A conditional acceptance must not be reported as a pass.**

| Story | Decision, 28/11/2026 | Condition as recorded on 28/11 | Where the condition stands on 29/11 |
|---|---|---|---|
| **US-2.1** | Conditionally accepted | the remaining manual Medium and Hard playthroughs | **Still conditional.** Both levels have now run to the results screen on screen (Hard 28/11, Medium 29/11), but both were script-driven; the **human** playthroughs are not done |
| **US-2.2** | **Accepted** against the written SRS | none — but D1 stays documented as an unresolved clarification | Unchanged. D1 is still OPEN and still documented as a clarification for the course staff |
| **US-2.3** | Conditionally accepted | the remaining surprise and chained-effect GUI checks | **Still conditional, and now only on one thing.** The chained effect and the FR-40 selection are **MET**. Both question-card defects are **CLOSED**: the question-text cut (**#119**, 01/12) and the answer-button cut of Q-036's correct answer (**#123**, 02/12); the suite went 709 -> 711 -> **717**, and **144 of 144** answers now fit. What remains open is **"Back to the castle", the last of the six surprise outcomes, never seen on a screen** |
| **US-2.4** | Conditionally accepted | final performance and release verification | **Still conditional, on release only.** Performance is **met and re-measured on the submitted code** (#124, 02/12): every NFR-02 and NFR-04 timing passes, the 30-square move at **1262 ms** in the suite and **1606-1640 ms** cold against a 2000 ms limit, worst board start 47 ms; RTM FR-15..FR-47, `GAPS: none`. Release verification is **not** met: #118's candidate is superseded by **both** #119 and #123, the canonical archive **has not been built**, and **row 9, the second computer, cannot be started** until that file reaches the Product Owner |

Decisions **D2, D3, D4 and D5 are approved**. **D1 remains OPEN** for the course staff.

> **These remain the 28/11 decisions.** Nothing here upgrades a conditional acceptance to an
> unconditional one. The right-hand column records how much of each condition has since been discharged;
> **every one of the four is still conditional**, and only the Product Owner, at a later review, can
> change that.

---

## How to read the evidence: four kinds, never mixed

The four are not interchangeable, and a claim is only as strong as its weakest supporting kind.

| Tag | Kind | What it is | What it cannot show |
|---|---|---|---|
| **A** | **Automated model test** | JUnit 5 through the `GameModel` facade with the real dice, boards and rule classes, fixed seeds. Off-screen. | Anything about what is **painted**, or about the application as a user meets it. The No Answer defect passed 23 of these. |
| **G** | **GUI-driven gameplay** | Real Win32 mouse clicks and key presses delivered to the real Swing window. Nothing simulated inside the application. **Moves chosen by a script, not by a person.** | It is not a human play-test. A script does not notice that something looks wrong unless it was told to measure it. |
| **H** | **Human playthrough** | A person playing the real game by hand and reporting what they saw. | Not repeatable, and not measured. |
| **T** | **Targeted harness** | A purpose-built program compiled **against the released JAR**, driving a real production component in a real window to measure one thing (used for NFR-04). | It is one component, not the game being played. |

Where evidence is a teammate's, it says so and is **not** merged into mine.

---

## US-2.1 — Medium and Hard boards with Boost / UltraBoost dice (#48)

**SRS IDs:** FR-05, FR-10–FR-12, FR-14, FR-16, FR-17, FR-25 · Story owner: Mohamed Zereny

Test counts are from the team's own `tools/rtm_coverage.py` on `06e2ab2`.

| Requirement | Tests | Strongest evidence |
|---|---|---|
| FR-05 all three levels selectable | 11 | **A** `GameSetupViewTest`, `SettingsValidationTest`, `SetupAcceptanceTest`, `MediumHardAcceptanceTest`; **G** both boards started from the menu |
| FR-10–FR-12 board, special squares, random placement | 20 / 16 / 15 | **A** `BoardGeometryTest`, `DiceRouteIndependentTest` (independent); **G** figures G2, G3 |
| FR-14 legend | 13 | **G** the on-screen legend prints the same counts as `LevelConfig` |
| FR-16 both dice shown | 19 | **A** `DiceStrategyTest`; **G** the dice panel on both boards |
| FR-17 movement = Regular × (special − 1) | 24 | **A** `DiceStrategyTest`, `SpecialDiceGameTest`; **G** the formula printed live, including `6 × (6 − 1) = 30 steps` on Hard |
| FR-25 routes | 23 | **A** `DiceRouteIndependentTest` (Rakan, independent — geometry written out by hand from the SRS) |

**Complete games (A):** 12 complete Medium and Hard games played to a winner and a full ranking by
`MediumHardAcceptanceTest`, four players, random boards, fixed seeds.
**On screen (G):** both boards confirmed, with the track arithmetic, the counts of every special square and
the dice panel; a roll of 1 correctly passing the turn with all pieces in the castle.

**On screen (G), 28/11:** a complete **Hard** game ran to the results screen — `Game Completed!`,
`Difficulty: Hard`, `Duration 00:49:11`, `2 players`, with 1st and 2nd place and their colours. That is
FR-43 to FR-47 confirmed in the running game.

**Outstanding:** **no complete Medium game has been played on screen**, by a person or by a script. The
Medium board itself is confirmed on screen (figure G2); what is missing is a Medium game played to its end.

> ### ⚠️ CONDITIONALLY ACCEPTED — Product Owner, 28/11/2026
>
> Recorded in [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66), in the Product Owner's own words:
>
> > **US-2.1:** Conditionally accepted, pending the remaining manual Medium and Hard playthroughs.
>
> **This is not an unconditional acceptance.** The condition is item H1/H2 below: a complete Medium and a
> complete Hard game played **by a person**. Until those are run and recorded, this story must not be
> reported as accepted outright.

---

## US-2.2 — Double Blocks (#49)

**SRS IDs:** FR-19, FR-28–FR-30 · Story owner: Rakan Ziyan

| Requirement | Tests | Strongest evidence |
|---|---|---|
| FR-19 Regular 6 leaves the castle | 25 | **A** `DoubleBlockEngineTest`, `RuleOfSixTest` |
| FR-28 a block forms | 13 | **A** `DoubleBlockEngineTest` (author), `DoubleBlockIndependentTest` (Shafeek, independent) |
| FR-29 cannot land on or pass, in either direction | 22 | **A** both classes above; `isPassable` is direction-free |
| FR-30 the block breaks when a piece leaves | 6 | **A** `DoubleBlockEngineTest` |

**Mutation-checked (A):** with blocking switched off, **16 of the 19 independent tests fail** — so the tests
are not passing by accident.

**Outstanding: decision D1.** An opponent Double Block standing on a player's **start** square keeps that
player's pieces in the castle even on a Regular 6. **This is what FR-19 literally specifies** — it states the
exception itself. What is open is narrower: whether a block forms on a start square *at all* (course answers
Q7/Q35, which the SRS cites by number without reproducing). **D1 is OPEN and is not closable by the Product
Owner alone.**

> This story can be accepted **only** as "accepted with D1 recorded as an open question against the course
> staff", or held until the staff answer. The Product Owner should say which.

> ### ✅ ACCEPTED — Product Owner, 28/11/2026
>
> Recorded in [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66), in the Product Owner's own words:
>
> > **US-2.2:** Accepted for Iteration 2 against the written SRS. D1 remains documented as an unresolved
> > clarification. The existing implementation remains unchanged.
>
> So the acceptance is **against the text of FR-19 as written**, which states the start-square exception
> itself. **D1 stays OPEN** as a clarification for the course staff on Q7/Q35 — it is recorded, not closed,
> and the code is unchanged.

---

## US-2.3 — Question and surprise squares, including chained effects (#50)

**SRS IDs:** FR-26, FR-27, FR-32, FR-34–FR-42 · Story owner: Mohamed Zereny

| Requirement | Tests | Strongest evidence |
|---|---|---|
| FR-26 / FR-27 capture and protected squares | 26 / 15 | **A** `SquareEffectTest`, `SpecialDiceGameTest` |
| FR-32 backward movement stops at the start square | 4 | **A** `EffectChainIndependentTest` (independent). **Decision D4, RATIFIED 28/11** |
| FR-34 the question is of the **square's** level | 12 | **A** `QuestionFactoryTest`; **G** an Easy question on a Medium board, and both an Easy and a Hard question on a Hard board |
| FR-35 / FR-36 movement and feedback | 13 / 5 | **A** `QuestionFactoryTest`, `QuestionDialogTest`; **G** right, wrong and No Answer each on screen, the correct answer named every time |
| FR-37 no repeat until the deck is used up | 6 | **A** `QuestionFactoryTest`. **The reshuffle is never reached by natural play** — the most questions of one level in one game is exactly 12, the deck size |
| FR-38 capture before the question | 3 | **A** `SquareEffectTest` and, independently, `EffectChainIndependentTest`. The thinnest row in the story |
| FR-39 exactly one outcome | 21 | **A** `SurpriseFactoryTest` (47 tests), `SurpriseOutcomeTest` |
| FR-40 the active player chooses the opponent piece | 31 | **A** `SurpriseDialogTest`, `SurpriseFactoryTest` |
| FR-41 / FR-42 chains obey the rules; chain guard | 8 / 16 | **A** `EffectChainIndependentTest`, `SquareEffectTest` |

**Complete games with everything live (A):** five Hard and three Medium games with questions, surprises and
chains all active, each ending with a winner. 94 questions asked across the five Hard games, **0 repeats
within any game**, 34 distinct ids of the 36 that exist, 22 surprises, and **all six surprise outcomes
drawn**.
**Decisions:** **D2 DECIDED 21/11** (a turn outcome falls on the active player) and **D3 DECIDED 21/11** (an
explicit No Answer button) are both implemented and merged. **D5 RATIFIED 28/11.**
**On screen (G):** the question card, the level badge, all three answer outcomes, and — after PR #111 — the
No Answer button visible, focusable and clickable.

**Closed on 28/11/2026: a surprise card was reached on screen for the first time (G).** In a Hard
two-player game driven through the real GUI, a piece landed on a surprise square and the card read
*"Surprise square — Skip your next turn — 30% chance — Tester's turn — You will miss your next turn, and
any extra roll from a 6 is cancelled."* That one card confirms **FR-39** (exactly one outcome, named),
**decision D2** (the badge names the **active** player) and **decision D5 as ratified the same day** (the
card states the Q56 rule in the player's own words). Evidence:
`Iteration2/docs/evidence/10_surprise_card_skip_turn.png`.

**Two bounded GUI runs were made on 28/11 to go further, and they did not.** Run 1 played about 70 turns
and reached the surprise above before ending on a bug in my script. Run 2 then **jammed for 22 minutes on
one Medium question card**, because the script mistook the amber **"Medium" level badge** for the orange
**Continue** button and clicked the badge about 114 times. Its counter said "116 cards"; de-duplicated by
card content there were **3**. The 116 is withdrawn, the script is fixed, and it now stops with an error
rather than looping. **The application was not at fault** - the card stayed modal, the window stayed
responsive, and the board correctly refused to advance while a square was unresolved (NFR-09).

**A third run, after the script was fixed, played a complete Hard game to the results screen** (209 turns,
`Game Completed!`, Hard, 2 players, Tester 1st and Mohamed 2nd) and drew **four surprise cards covering
three of the six outcomes**, each printing its Table 2 chance:

| Outcome | Chance | Confirms, on screen |
|---|---|---|
| Skip your next turn (×2) | 30% | FR-39; **D2** (the badge named the active player both times); **D5** as ratified (Q56) |
| Extra roll! | 10% | **Q27** — "Roll again right away with the Regular + UltraBoost dice. This roll does not count for the rule of 6." |
| Push an opponent back | 10% | **FR-40** — "an opponent piece on the shared track moves back half of the result, rounded up. **You choose which piece.** Regular die: 4 … moves back 2 squares." |

**Later on 28/11, in a four-player Hard game, the two conditions on this story were met on screen (G).**

| Condition | Status |
|---|---|
| **FR-40 piece selection** | **MET.** Five opponent pieces from three opponents were offered and **"Push it back" was disabled until the active player chose** — measured, not eyeballed: RGB **148,157,183** (grey) before a choice, **251,143,68** (orange) after. The card also showed the half-rounded-up arithmetic (die 1 → 1 square). Figures G18, G19 |
| **Chained effect** | **MET.** The push-back landed the piece on another surprise square, which opened a second card at once (FR-41, FR-42). Figure G20 |
| **Bonus: the D2 cross-player case** | The second card read *"This square was reached by Mohamed's piece during Shafeek's turn"* and the skip fell on **Shafeek, the active player**. This is the half of D2 the acceptance tests record as never occurring in natural play — it occurred, and the behaviour matched the approved decision |

**A fourth distinct outcome, "Three steps back", was also read on screen** (figure G21). **Four of the six
surprise outcomes had been seen in the running game at that point.**

**Updated 29/11:** a **fifth** outcome, **"Jump to the finish!"** (10%), was read on screen during the
complete Medium game (figure G22), and the **FR-40 piece selection was exercised again on the Medium
board** (figure G24). **Five of the six outcomes have now been seen in the running game.**

**Still outstanding:**

1. **One surprise outcome, "Back to the castle" (10%), has never been seen on screen.** All six are drawn
   in the automated runs, so this is a gap in on-screen evidence, not in coverage.
2. **FR-38 and FR-36 are the thinnest rows** (3 and 5 tests).
3. The three steps above were driven **by hand through the automation**, not by a script and not as part of
   a human play-test. They are **G**, not **H**.

> ### ⚠️ CONDITIONALLY ACCEPTED — Product Owner, 28/11/2026
>
> Recorded in [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66), in the Product Owner's own words:
>
> > **US-2.3:** Conditionally accepted based on the automated and GUI evidence, pending the remaining
> > surprise and chained-effect GUI checks.
>
> The conditions are the items still listed as outstanding below: **a player actually choosing an opponent
> piece (FR-40)**, **a chained effect on screen**, and the three surprise outcomes not yet seen.

---

## US-2.4 — Every rule checked by unit tests; State pattern for turn phases (#51)

**SRS IDs:** NFR-02, NFR-04, NFR-05, NFR-13, NFR-14 · Story owner: Shafeek Saif

| Requirement | Evidence |
|---|---|
| **The suite itself** | **705 tests, 705 passing**, 0 failed, 0 skipped, 0 aborted. Model 542, View 142, Controller 17, Architecture 4 |
| NFR-02 board appears | **A/T** worst **78 ms** over 21 random Hard boards, limit 2000 ms |
| NFR-04 longest movement | **T** 30 squares in a real visible window, **1296–1313 ms** over 5 runs (mean ≈1305 ms); **G** 16 in-game measurements all under 2000 ms, longest 1578 ms for a 10-step move, already at the 1200 ms cap. Limit 2000 ms |
| NFR-05 | **A** `EffectsAcceptanceTest`, `MediumHardAcceptanceTest`, `QuestionDialogTest` |
| NFR-13 dice distribution | **A** `DiceRouteIndependentTest` (independent), `RegularDiceTest`, `SurpriseFactoryTest` — 10,000 draws per level, each value within 2 points of its expected share |
| NFR-14 traceability | Satisfied by the team's own tool, `tools/rtm_coverage.py`, **not** by a test — it has 0 mentions in the suite, which is correct. Result on `06e2ab2`: **`GAPS: none` for FR-15…FR-47** |
| **State pattern** | `TurnState`, `StandardTurnManager`, `ResolvingState`; `TurnStateTest` 9 tests (NFR-09). Documented in `iteration2_dp_Sharks` section 3 |

**Independence (SDP 5.3.4).** Every rule is tested by someone who did not write it:
`DiceRouteIndependentTest` 15, `DoubleBlockIndependentTest` 19, `EffectChainIndependentTest` 25.
**Mutation checking.** All eight seeded faults in the special-square rules were caught; 16 of 19 Double Block
tests fail with blocking off; one test was rewritten because it did **not** catch its mutant.

**Outstanding:** a **30-square** movement arising inside a full game and timed on screen. After 28/11 the
in-game evidence reaches **24 steps at about 1.80 s** (**G**, 39 valid measurements, median 1439 ms), and
the true 30-square case is still only **T** (a harness, about 1305 ms). Since the budget saturates at ten
steps, 24 and 30 are given the same budget — but the two kinds of evidence have still not been combined.

> ### ⚠️ CONDITIONALLY ACCEPTED — Product Owner, 28/11/2026
>
> Recorded in [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66), in the Product Owner's own words:
>
> > **US-2.4:** Conditionally accepted based on the passing suite, independent tests, State implementation
> > and RTM evidence, pending final performance and release verification.
>
> The conditions are the **on-screen 30-square timing** (item H5) and the **release verification on a
> second physical computer** (items S1–S4).

---

## The two acceptance criteria of issue #66

| Criterion | State |
|---|---|
| PO acceptance recorded for each story | **This file, once the four decision lines are filled in.** |
| A full game played to the end on Medium and on Hard | **Partly.** **A**: 12 complete Medium and Hard games, plus 8 more with every effect live, all to a winner and a full ranking. **G**: a complete **Hard** game ran to the results screen on 28/11 (figure G12). **H**: Rakan played one full game to the results screen by hand on computer 1 (N2-06 row 8, #109) — his evidence, on an unstated level. **Not done:** a complete **Medium** game on screen at all, and a complete Medium **and** Hard game played by a person following scripts M1 and M2. |

---

## Decisions at a glance

| # | State | Where |
|---|---|---|
| D1 | **OPEN** — needs the course staff on Q7/Q35 | blocks nothing in the code; the implementation follows FR-19 |
| D2 | DECIDED 21/11/2026 | implemented, merged, mutation-checked |
| D3 | DECIDED 21/11/2026 | implemented, merged |
| D4 | **RATIFIED 28/11/2026** | no gameplay change; behaviour already merged and independently tested |
| D5 | **RATIFIED 28/11/2026** | no gameplay change; two named tests re-run green for the ratification |

Full register, with the Product Owner's own wording: `Iteration2/docs/T2-15_PO_Decisions.md`.

---

## What still needs a human, or a second physical computer

Nothing in this list can be closed by any automation we have. It is deliberately short: these are the only
gaps left.

### Needs a person at the screen

| # | Check | Why automation cannot close it | Script |
|---|---|---|---|
| H1 | A complete **Medium** game played by hand, menu to results screen | A script does not judge whether the game *looked* right on the way. A complete **two-player Medium** game ran to the results screen on 29/11 (**G**, figure G25: "Game Completed!", Medium, 00:49:23, 1st Mohamed, 2nd Rakan), so the gap that said no Medium game had ever been completed is **closed** - but the moves were chosen by a script, so the **human** play-test is still open | M1 |
| H2 | A complete **Hard** game played by hand, menu to results screen | A complete Hard game ran to the results screen on 28/11 (**G**, figure G12), but the moves were chosen by a script, so it is not the human play-test | M2 |
| ~~H3~~ | ~~FR-40 piece selection~~ | **DONE 28/11 (G)** — five pieces offered, "Push it back" measured disabled until a choice was made. Figures G18, G19 | — |
| ~~H4~~ | ~~See a chained effect~~ | **DONE 28/11 (G)** — the push-back landed on another surprise square and opened a second card, which also showed the D2 cross-player case. Figure G20 | — |
| H3b | **See the last surprise outcome** on screen | **Five of six** have now been read on screen - "Jump to the finish!" was added on 29/11 (**G**, figure G22). The one still never seen is **"Back to the castle"** (10%); all six are drawn in the automated runs | M5 |
| H5 | **Stopwatch a 30-square Hard move inside a real game** (Regular 6 × UltraBoost 6) and write down the milliseconds | The 30-square figure we have is from a harness. The longest in-game figure is now a **24-step** move at **2018 ms raw**, about **1.80 s** after subtracting ~220 ms of the measuring script's own click pacing; since the budget saturates at ten steps, 24 and 30 steps share the same 1200 ms budget. That is strong but it is **not** a measured 30-step in-game pass. Only a person can do both at once | M2.4 |
| H6 | Press **Tab** then **Space** on the question card and confirm the **No Answer** button is visible and shows its focus ring | The regression test proves the pixels; a person confirms it reads as a button | row 3 |
| H7 | Confirm the **results screen** on a game *you* played (FR-43–FR-47) | Seen on screen on 28/11 (**G**, figure G12): "Game Completed!", Hard, duration, 1st and 2nd place with colours. FR-47 is the thinnest requirement in the range (2 tests), so a human confirmation is still wanted | M1.7 |
| H8 | Record the **Product Owner acceptance** of US-2.1 to US-2.4 in this file | A judgement, not a measurement | — |

| H9 | A **double-click by a person** on `run.bat` and on `EducationalLudo.jar` of the **final** ZIP | On 29/11 both were double-clicked with the **actual mouse in a real File Explorer window** (UI Automation drove the pointer), from a Hebrew-letter path, and both opened the game with no console left behind. The mouse was still driven by a script, and the brief fails the whole assignment for a run file that does not start on a double-click, so a person should repeat it on the final file | N2-06 rows 5, 6 |

| H10 | **Confirm on screen that the question card shows the question in full** (FR-34, FR-36) | **FIXED in the submitted code.** #119 merged 01/12 (711/711); the question now reads in full, confirmed by render on the merged code (figure G30) against the pre-fix in-game capture (G29). A person should still confirm it on screen once the canonical archive exists | M4 |
| H11 | **Confirm on screen that every ANSWER is readable on its button** (FR-34) | **FIXED in the submitted code.** #123 merged 02/12 (717/717); measured independently on the merged code, **144 of 144** answers fit, and reverting only the one call site fails exactly one test naming exactly `[Q-036 A]`. Confirmed by render (figure G33) against G32 before it. A person should still confirm it on screen once the canonical archive exists | M4 |

### Needs a second physical computer

| # | Check | Note |
|---|---|---|
| S1 | N2-06 rows 1–8 on a **second computer** | **BLOCKED, not pending.** #118's candidate (`3502cc5d…`) is superseded by **both** #119 and #123 - it carries both card defects and counts 709 against 717. The canonical archive **has not been built**; it must come from `9ada921`, whose last production merge is `898c81f`. Row 9 needs that final file on the Product Owner's machine, verified by `Get-FileHash -Algorithm SHA256` **before** it is opened. Nothing on his machine matches any candidate. A rebuild is a different file and would not satisfy the row |
| S2 | Double-click `run.bat` **there** | The row that can disqualify the assignment |
| S3 | Double-click `EducationalLudo.jar` **there** | A separate required row |
| S4 | A game started from a folder whose path contains **Hebrew letters**, there | The Iteration 1 failure mode |

**A second window, a virtual machine, another worktree or another process on this machine is not a second
computer** and must not be recorded as one.

### Needs the course staff

| # | Item | Note |
|---|---|---|
| C1 | **Decision D1** — does a Double Block form on a start square at all (Q7/Q35)? | The SRS cites those answers by number without reproducing them, and the Q&A sheet is not in this repository. **Not closable by the Product Owner.** |
