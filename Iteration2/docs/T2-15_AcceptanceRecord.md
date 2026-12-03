# T2-15: Product Owner acceptance record, Iteration 2

Task **T2-15** · Issue [#66](https://github.com/shafeekseef81-svg/Sharks/issues/66) ·
Product Owner: **Mohamed Zereny** · Stories [#48](https://github.com/shafeekseef81-svg/Sharks/issues/48),
[#49](https://github.com/shafeekseef81-svg/Sharks/issues/49),
[#50](https://github.com/shafeekseef81-svg/Sharks/issues/50),
[#51](https://github.com/shafeekseef81-svg/Sharks/issues/51)

Issue #66 asks for **"PO acceptance recorded for each story"**. This file is that record: one block per
story, with the evidence behind it and what is still missing, so the acceptance is a judgement on stated
evidence rather than an impression.

## Final Product Owner decisions, 03/12/2026

Recorded by the Product Owner in [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66) on
03/12/2026, quoted verbatim:

> - **US-2.1:** Accepted based on the existing automated and GUI gameplay evidence.
> - **US-2.2:** Accepted against the written SRS.
> - **US-2.3:** Accepted based on automated tests and existing GUI evidence.
> - **US-2.4:** Accepted based on automated, performance and release verification.
>
> The remaining limitations are explicitly acknowledged:
> - Human M1/M2 playthroughs were not performed.
> - Back to the castle was tested automatically but was not observed during GUI gameplay.
> - The natural-play 30-square stopwatch measurement remains open.
> - D1 remains OPEN. D2–D5 remain approved.
>
> I accept the implemented functionality and propose closing T2-15 using the existing evidence, with the
> additional internal acceptance checks retained as documented limitations, subject to team agreement.

**Two different things, kept apart:**

| | What it is | State |
|---|---|---|
| **The PO decision** | All four stories accepted. This is the Product Owner's call and is final for Iteration 2 | **Recorded 03/12/2026** (above) |
| **Team agreement on the revised internal conditions** | The 28/11 conditions (human M1/M2 playthroughs, "Back to the castle" on screen, the in-game 30-square stopwatch) are **not met**; the PO proposes to carry them as documented limitations instead of conditions. That change to the team's own acceptance conditions needs the team's agreement | **Agreed 03/12** (Shafeek Saif, Scrum Master, on #66 and in the approval of #130) |

**The submitted release the final decisions rest on.** `iteration2_Sharks.zip`, built once on 03/12 by Rakan
Ziyan from `379e7c2` (last production merge `898c81f`, #123), 214 files, SHA-256
`da28a6e6ee0dd92ccb18598c977554c4cd0570943cbfd43f918853583b6502eb`, suite **717/717** (0 failed, 0 skipped,
0 aborted) inside the unzipped copy on both computers. N2-06 (`N2-06_Release.md`):

- **Computer 1 (Rakan, en-US):** rows 1–8 and 10 PASS; rows 5–8 by hand from a path without Hebrew letters.
  NFR-02 start under 1 s by stopwatch.
- **Computer 2 (Mohamed, he-IL), row 9: PASS.** `Get-FileHash` matched before the file was opened; rows 1–8
  PASS on that copy; rows 5–8 driven by GUI automation, including a 2-player Medium game to the results
  screen. **Both double-click launches (`run.bat`, `EducationalLudo.jar`) were then repeated by hand by
  Mohamed**: the game opened almost immediately; no stopwatch time was taken. NFR-02: **0.42–0.48 s** to
  the first painted window over **six automated runs**.
- The ZIP was not rebuilt. Known limitation, documented in the README (#120): the JAR does not start from a
  Hebrew-letter path on a Windows locale without a Hebrew code page.

---

## The 28/11/2026 decisions (historical)

The sections below are kept as the record of the 28/11 decisions and the evidence gathered under them.
**They are superseded by the final decisions above** wherever the two differ.

**Baseline for the figures in the per-story sections: `iteration-2` `06e2ab2`, suite 705/705** (0 failed,
0 skipped, 0 aborted), re-run 28/11/2026 on Temurin 17.0.17+10. The submitted release is `379e7c2`, 717/717.

> **The Product Owner recorded all four decisions on 28/11/2026** in
> [issue #66](https://github.com/shafeekseef81-svg/Sharks/issues/66). They are quoted verbatim in each
> block. **Three of the four were CONDITIONAL** on 28/11; the conditions are the items listed under each
> story and collected at the end of this file.

| Story | Decision, 28/11/2026 | Condition as recorded on 28/11 | Where the condition stood before the release (29/11–02/12) |
|---|---|---|---|
| **US-2.1** | Conditionally accepted | the remaining manual Medium and Hard playthroughs | **Conditional.** Both levels had run to the results screen on screen (Hard 28/11, Medium 29/11), but both were script-driven; the **human** playthroughs are not done |
| **US-2.2** | **Accepted** against the written SRS | none — but D1 stays documented as an unresolved clarification | Unchanged. D1 is still OPEN and still documented as a clarification for the course staff |
| **US-2.3** | Conditionally accepted | the remaining surprise and chained-effect GUI checks | **Conditional, on one thing only.** The chained effect and the FR-40 selection are **MET**. Both question-card defects are **CLOSED**: the question-text cut (**#119**, 01/12) and the answer-button cut of Q-036's correct answer (**#123**, 02/12); the suite went 709 -> 711 -> **717**, and **144 of 144** answers now fit. What remained open was **"Back to the castle", the last of the six surprise outcomes, never seen on a screen** (still true; a documented limitation in the final decision) |
| **US-2.4** | Conditionally accepted | final performance and release verification | **Conditional, on release only.** Performance was **met and re-measured on the submitted code** (#124, 02/12): every NFR-02 and NFR-04 timing passes, the 30-square move at **1262 ms** in the suite and **1606-1640 ms** cold against a 2000 ms limit, worst board start 47 ms; RTM FR-15..FR-47, `GAPS: none`. Release verification was then outstanding, because #118's first candidate was superseded by #119 and #123. **Met on 03/12:** the final ZIP (`da28a6e6…`) was built from `379e7c2` and passed N2-06 on both computers, row 9 included |

Decisions **D2, D3, D4 and D5 are approved**. **D1 remains OPEN** for the course staff.

> **These were the 28/11 decisions.** The right-hand column records how much of each condition had been
> discharged before the release. The Product Owner replaced them with the final decisions of 03/12 (top of
> this file); the conditions that were not met are carried as documented limitations, not reported as met.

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

**Outstanding on 28/11:** no complete Medium game had been played on screen. **Since closed (G):** a
two-player Medium game ran to the results screen on 29/11 (figure G25) and again on the submitted ZIP on
03/12 (N2-06 row 8, computer 2), both script-driven. On the submitted ZIP Rakan also played a full game to
the results screen **by hand** (N2-06 row 8, computer 1). **Still not done:** scripts M1 and M2 followed by
a person on Medium and on Hard.

> ### ✅ ACCEPTED — Product Owner, 03/12/2026 (final)
>
> > **US-2.1:** Accepted based on the existing automated and GUI gameplay evidence.
>
> **Limitation carried, not met:** the human M1/M2 playthroughs (H1, H2) were not performed. Team agreement
> to carry it as a limitation instead of a condition: see the top of this file.

> ### ⚠️ Historical — CONDITIONALLY ACCEPTED, Product Owner, 28/11/2026 (superseded 03/12)
>
> > **US-2.1:** Conditionally accepted, pending the remaining manual Medium and Hard playthroughs.
>
> The condition was item H1/H2 below: a complete Medium and a complete Hard game played **by a person**.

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

> ### ✅ ACCEPTED — Product Owner, 03/12/2026 (final, unchanged from 28/11)
>
> > **US-2.2:** Accepted against the written SRS.
>
> **D1 remains OPEN.**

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

**Still outstanding (unchanged on the submitted ZIP, 03/12):**

1. **One surprise outcome, "Back to the castle" (10%), has never been seen on screen.** All six are drawn
   in the automated runs, so this is a gap in on-screen evidence, not in coverage.
2. **FR-38 and FR-36 are the thinnest rows** (3 and 5 tests).
3. The three steps above were driven **by hand through the automation**, not by a script and not as part of
   a human play-test. They are **G**, not **H**.

> ### ✅ ACCEPTED — Product Owner, 03/12/2026 (final)
>
> > **US-2.3:** Accepted based on automated tests and existing GUI evidence.
>
> **Limitation carried, not met:** "Back to the castle" is tested automatically but was never observed in
> GUI gameplay (H3b). FR-40 selection and the chained effect were met on screen on 28/11. Both question-card
> defects are fixed in the submitted code (#119, #123); in the N2-06 row 8 game on the submitted ZIP all
> 12 cards met rendered in full, Q-036 included (script-driven).

> ### ⚠️ Historical — CONDITIONALLY ACCEPTED, Product Owner, 28/11/2026 (superseded 03/12)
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
| **The suite itself** | **705 tests, 705 passing** on `06e2ab2` (28/11), 0 failed, 0 skipped, 0 aborted. Model 542, View 142, Controller 17, Architecture 4. **On the submitted release `379e7c2`: 717/717** inside the unzipped ZIP on both computers |
| NFR-02 board appears | **A/T** worst **78 ms** over 21 random Hard boards, limit 2000 ms. **Start from a double-click on the submitted JAR:** under 1 s by stopwatch on computer 1 (Rakan); 0.42–0.48 s over six automated runs on computer 2; Mohamed's two hand launches opened almost immediately (not timed) |
| NFR-04 longest movement | **T** 30 squares in a real visible window, **1296–1313 ms** over 5 runs (mean ≈1305 ms); **G** 16 in-game measurements all under 2000 ms, longest 1578 ms for a 10-step move, already at the 1200 ms cap. Limit 2000 ms |
| NFR-05 | **A** `EffectsAcceptanceTest`, `MediumHardAcceptanceTest`, `QuestionDialogTest`. **Partial:** the tests show that building and laying out the question and surprise cards takes far under one second; the full interval from the piece stopping to the dialog appearing is **not measured end to end**. **Documented limitation, not a measured pass**, agreed by Shafeek Saif (SM) on #62, 03/12 |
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

> ### ✅ ACCEPTED — Product Owner, 03/12/2026 (final)
>
> > **US-2.4:** Accepted based on automated, performance and release verification.
>
> **Release verification: met** (N2-06 on both computers, top of this file). **Performance: met** by the
> timing tests (#124). **Limitation carried, not met:** the in-game 30-square stopwatch measurement (H5)
> remains open; the 30-square figure is from the harness and the suite.

> ### ⚠️ Historical — CONDITIONALLY ACCEPTED, Product Owner, 28/11/2026 (superseded 03/12)
>
> > **US-2.4:** Conditionally accepted based on the passing suite, independent tests, State implementation
> > and RTM evidence, pending final performance and release verification.
>
> The conditions were the **on-screen 30-square timing** (item H5, still open) and the **release
> verification on a second physical computer** (items S1–S4, done 03/12).

---

## The two acceptance criteria of issue #66

| Criterion | State |
|---|---|
| PO acceptance recorded for each story | **Done.** 28/11 decisions and the final 03/12 decisions, all four stories, in this file. Team agreement on carrying the unmet internal conditions as limitations: **agreed 03/12** (top of this file) |
| A full game played to the end on Medium and on Hard | **Partly.** **A**: 12 complete Medium and Hard games, plus 8 more with every effect live, all to a winner and a full ranking. **G**: a complete **Hard** game ran to the results screen on 28/11 (figure G12). **G**: a complete **Medium** game on 29/11 (figure G25) and again on the submitted ZIP on 03/12 (N2-06 row 8, computer 2). **H**: Rakan played one full game to the results screen by hand on computer 1 (N2-06 row 8, #109, and again on the submitted ZIP, 03/12) — Rakan's evidence. **Not done:** a complete Medium **and** Hard game played by a person following scripts M1 and M2 — a documented limitation in the final PO decision. |

---

## Decisions at a glance

| # | State | Where |
|---|---|---|
| D1 | **OPEN** (confirmed 03/12) — needs the course staff on Q7/Q35 | blocks nothing in the code; the implementation follows FR-19 |
| D2 | DECIDED 21/11/2026 | implemented, merged, mutation-checked |
| D3 | DECIDED 21/11/2026 | implemented, merged |
| D4 | **RATIFIED 28/11/2026** | no gameplay change; behaviour already merged and independently tested |
| D5 | **RATIFIED 28/11/2026** | no gameplay change; two named tests re-run green for the ratification |

D2–D5 were confirmed as approved in the final decision of 03/12/2026.

Full register, with the Product Owner's own wording: `Iteration2/docs/T2-15_PO_Decisions.md`.

---

## What still needs a human, or a second physical computer — state on 03/12/2026

Items marked DONE were closed by the release verification of 03/12. The items still open are the
**documented limitations** of the final PO decision: they are not met, and they are not reported as met.

### Needs a person at the screen

| # | Check | Why automation cannot close it | Script |
|---|---|---|---|
| H1 | **LIMITATION (not done).** A complete **Medium** game played by hand, menu to results screen | A script does not judge whether the game *looked* right on the way. A complete **two-player Medium** game ran to the results screen on 29/11 (**G**, figure G25: "Game Completed!", Medium, 00:49:23, 1st Mohamed, 2nd Rakan), so the gap that said no Medium game had ever been completed is **closed** - but the moves were chosen by a script, so the **human** play-test is still open | M1 |
| H2 | **LIMITATION (not done).** A complete **Hard** game played by hand, menu to results screen | A complete Hard game ran to the results screen on 28/11 (**G**, figure G12), but the moves were chosen by a script, so it is not the human play-test | M2 |
| ~~H3~~ | ~~FR-40 piece selection~~ | **DONE 28/11 (G)** — five pieces offered, "Push it back" measured disabled until a choice was made. Figures G18, G19 | — |
| ~~H4~~ | ~~See a chained effect~~ | **DONE 28/11 (G)** — the push-back landed on another surprise square and opened a second card, which also showed the D2 cross-player case. Figure G20 | — |
| H3b | **LIMITATION (not done).** **See the last surprise outcome** on screen | **Five of six** have now been read on screen - "Jump to the finish!" was added on 29/11 (**G**, figure G22). The one still never seen is **"Back to the castle"** (10%); all six are drawn in the automated runs | M5 |
| H5 | **LIMITATION (not done).** **Stopwatch a 30-square Hard move inside a real game** (Regular 6 × UltraBoost 6) and write down the milliseconds | The 30-square figure we have is from a harness. The longest in-game figure is now a **24-step** move at **2018 ms raw**, about **1.80 s** after subtracting ~220 ms of the measuring script's own click pacing; since the budget saturates at ten steps, 24 and 30 steps share the same 1200 ms budget. That is strong but it is **not** a measured 30-step in-game pass. Only a person can do both at once | M2.4 |
| H6 | Press **Tab** then **Space** on the question card and confirm the **No Answer** button is visible and shows its focus ring | The regression test proves the pixels; a person confirms it reads as a button. **Not recorded by a person** | row 3 |
| H7 | Confirm the **results screen** on a game *you* played (FR-43–FR-47) | Seen on screen on 28/11 (**G**, figure G12): "Game Completed!", Hard, duration, 1st and 2nd place with colours. On the submitted ZIP (03/12) Rakan reached the results screen in a game played by hand (computer 1), and the row 8 game on computer 2 reached it by script. Not done by the Product Owner in a game the Product Owner played | M1.7 |
| ~~H8~~ | ~~Record the Product Owner acceptance~~ | **DONE** — 28/11, and the final decisions of 03/12 at the top of this file | — |

| ~~H9~~ | ~~A double-click by a person on the final ZIP~~ | **DONE 03/12 on the submitted ZIP:** by hand by Rakan on computer 1 and by Mohamed on computer 2 (both launches; the game opened almost immediately, not timed). History: on 29/11 both were double-clicked with the **actual mouse in a real File Explorer window** (UI Automation drove the pointer), from a Hebrew-letter path, and both opened the game with no console left behind. The mouse was still driven by a script, and the brief fails the whole assignment for a run file that does not start on a double-click, so a person should repeat it on the final file | N2-06 rows 5, 6 |

| H10 | **Confirm on screen that the question card shows the question in full** (FR-34, FR-36) | **FIXED in the submitted code.** #119 merged 01/12 (711/711); the question now reads in full, confirmed by render on the merged code (figure G30) against the pre-fix in-game capture (G29). **On the submitted ZIP (03/12):** every question card met in the N2-06 row 8 game rendered in full (**G**, script-driven); no separate person-at-screen check is recorded | M4 |
| H11 | **Confirm on screen that every ANSWER is readable on its button** (FR-34) | **FIXED in the submitted code.** #123 merged 02/12 (717/717); measured independently on the merged code, **144 of 144** answers fit, and reverting only the one call site fails exactly one test naming exactly `[Q-036 A]`. Confirmed by render (figure G33) against G32 before it. **On the submitted ZIP (03/12):** Q-036 met in the N2-06 row 8 game, its answer rendered in full (**G**, script-driven); no separate person-at-screen check is recorded | M4 |

### Needs a second physical computer

| # | Check | Note |
|---|---|---|
| ~~S1~~ | ~~N2-06 rows 1–8 on a second computer~~ | **DONE 03/12 (row 9 PASS).** The final ZIP (`da28a6e6…`, built once from `379e7c2`) reached the Product Owner's computer; `Get-FileHash` matched before it was opened; rows 1–8 PASS on that copy, 717/717. Rows 5–8 by GUI automation. History: the 29/11 candidate (`3502cc5d…`) was superseded by #119 and #123 and never checked there |
| ~~S2~~ | ~~Double-click `run.bat` there~~ | **DONE 03/12** — by automation (plain and Hebrew-letter path) and by hand by Mohamed |
| ~~S3~~ | ~~Double-click `EducationalLudo.jar` there~~ | **DONE 03/12** — by automation (plain and Hebrew-letter path) and by hand by Mohamed |
| ~~S4~~ | ~~A game started from a Hebrew-letter path, there~~ | **DONE 03/12** — `java -jar` and both double-clicks (automation) from a Hebrew-letter path on computer 2 (he-IL, code page 1255). On computer 1 (en-US, code page 1252) the JAR does not start from such a path: a documented limitation (README, #120) |

**A second window, a virtual machine, another worktree or another process on this machine is not a second
computer** and must not be recorded as one.

### Needs the course staff

| # | Item | Note |
|---|---|---|
| C1 | **Decision D1** — does a Double Block form on a start square at all (Q7/Q35)? | The SRS cites those answers by number without reproducing them, and the Q&A sheet is not in this repository. **Not closable by the Product Owner.** |
