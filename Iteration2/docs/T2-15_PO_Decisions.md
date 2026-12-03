# Product Owner decision register — Iteration 2 open rules

Owner: **Mohamed Zereny** (Product Owner). Opened 21/11/2026. Related: issue
[#75](https://github.com/shafeekseef81-svg/Sharks/issues/75), PRs #87, #89, #90, #91, #92, and the acceptance
plan `Iteration2/docs/T2-15_AcceptancePlan.md`.

**Status 28/11/2026 (all Iteration 2 code merged — `iteration-2` `06e2ab2`, 705/705):**

| # | State | What is left |
|---|---|---|
| **D1** | **OPEN** | waiting on course-staff clarification of Q7/Q35. **Not** to be closed by the Product Owner alone. |
| **D2** | DECIDED 21/11/2026, implemented, merged | nothing |
| **D3** | DECIDED 21/11/2026, implemented, merged | nothing |
| **D4** | **RATIFIED 28/11/2026** | nothing |
| **D5** | **RATIFIED 28/11/2026** | nothing |

**Four of the five decisions are closed.** D4 and D5 were ratified by the Product Owner on 28/11/2026 in
[issue #75](https://github.com/shafeekseef81-svg/Sharks/issues/75); neither required a gameplay change,
because both record behaviour that was already implemented, merged and tested. **D1 is the one genuine open
question** and stays open: it needs the course staff, not the Product Owner.

An entry marked OPEN ends in a **proposal**, which is not a decision: it becomes one only when the Product
Owner records it as decided, with a date, and the team is told. Until then the code keeps behaving as it does
today and the acceptance steps that depend on it stay unjudged.

Why this register exists: five rules in Iteration 2 are not answered by the confirmed requirements. Each one
was settled *somewhere in the code* by whoever wrote that code first. That is not wrong - it is how the work
got done - but it meant the rule was decided by an implementation detail rather than by the Product Owner, and
two of the five are visible to the player. The point of this file is to make each one explicit, say where the
evidence is, and keep the proposal separate from the code.

**Where the decision differed from the proposal, both are kept below.** For D2 and D3 the Product Owner chose
differently from what this register proposed; the proposals are left in place, marked as superseded, so the
record of what was considered stays honest.

**How to read the decision blocks.** The sentence under *The rule* is the approved decision. Anything labelled
*Engineering explanation* is the developer's technical reading of why the rule fits the specification — it was
**not** supplied by the Product Owner and is not a quotation. The Product Owner approved the rules; the
justifications written here are the developer's own and can be corrected without reopening the decision.

| # | Rule | Status | Visible to a player? | Decided by | Blocks |
|---|---|---|---|---|---|
| D1 | A Double Block on a start square — **not** an FR-19/FR-29 conflict (corrected 23/11); the open question is whether a block forms there at all (Q7/Q35) | **OPEN** | **Yes** | `StandardMoveEngine.moveFor` (merged, Rakan) | M3 in the acceptance script |
| D2 | Who gets SKIP_TURN / EXTRA_ROLL after an opponent's piece set off the chain | **DECIDED 21/11/2026 - Option A, the active player** | **Yes** | Product Owner; implemented in T2-09 and T2-11 | nothing - M5.4 can now be judged |
| D3 | What "did not answer" means, and whether it can happen at all | **DECIDED 21/11/2026 - an explicit No Answer button** | **Yes** | Product Owner; implemented in T2-11 | nothing - M4.4 can now be judged |
| D4 | A push-back that would go past the pushed piece's start square | **RATIFIED 28/11/2026** | **Yes** | Product Owner, [#75](https://github.com/shafeekseef81-svg/Sharks/issues/75); implemented in `EffectMover`, independently tested in #95 | nothing — M6.2 can now be judged |
| D5 | The order of a surprise extra roll and a pending roll from a 6, and what a later SKIP_TURN cancels | **RATIFIED 28/11/2026** | Rarely | Product Owner, [#75](https://github.com/shafeekseef81-svg/Sharks/issues/75); implemented and tested by Shafeek (`e89e0c2`, #92) | nothing |

---

## D1 — A Double Block standing on a start square

**The exact rule in question.** A Regular 6 lets a player put a piece from its castle onto its own start
square (FR-19). An opponent's Double Block prevents landing on, or passing, the square it stands on (FR-29).
What happens when an opponent's Double Block is standing **on your start square** and you roll a Regular 6?

**Correction, 23/11/2026 — FR-19 and FR-29 do not contradict each other.** An earlier version of this
register claimed that the two requirements "genuinely conflict" because "neither names the other." **That was
wrong, and the error was mine.** Rakan pointed out the right reading in #102, and I have now checked it
against the requirement text itself rather than against a paraphrase. Quoted in full from
`Assignment3_Prototype/Sharks_SRS.pdf` (extracted with `pdftotext -layout`):

> **FR-19** A Regular 6 shall allow placing a piece on its starting square, ignoring the special die, or
> moving an active piece, **unless an opponent Double Block occupies that square** (R-4, Q40).

> **FR-29** An opponent's Double Block shall prevent landing or passing in either direction; if no other
> piece can move fully, movement stops before it (R-4, Q87).

**FR-19 names the exception itself**, and cites Q40 as its source. So the castle-exit rule and the blocking
rule agree, and the behaviour in the code is not FR-29 defeating FR-19 — **it is what FR-19 literally
requires.** My earlier quotation of FR-19 stopped at "starting square" and dropped the `unless` clause, which
is what produced the phantom conflict. Any statement elsewhere that these two requirements contradict each
other should be read as superseded by this paragraph.

**Why D1 is still OPEN even so.** The open question is **not** which requirement wins — that is settled. It is
narrower, and it sits one level further back:

> Do two same-player pieces standing on a **start** square form a Double Block at all?

FR-28 says a Double Block is formed by "two or more same-player pieces on one square" and makes no exception
for start squares, which is why Q40 and FR-19 then have to provide for the case. But Rakan reports in #102
that the course-staff answers **Q7/Q35** say two pieces on a start square do **not** form a Double Block
there. If that is right, the `unless` clause in FR-19 can never fire, and the castle exit would never be
blocked. **I could not verify Q7/Q35 from anything in this repository** — the SRS cites the staff answers by
number but does not reproduce their text, and the Q&A sheet itself is not in the repository. So this is a
possible conflict between the **staff answers** and the **requirement text**, not between two requirements,
and it is not something the Product Owner can settle alone. **D1 therefore stays OPEN pending official staff
clarification**, and the game rule is left exactly as it is in the meantime.

> ### Product Owner acceptance for Iteration 2 — 29/11/2026 (D1 stays OPEN)
>
> **The implemented rule is accepted for Iteration 2 as it stands, measured against the written SRS.**
> `StandardMoveEngine.moveFor` implements FR-19 including its `unless` clause, and FR-19 is the
> requirement text the team was given. The behaviour is implemented, merged and tested, and **no
> gameplay change is to be made for D1 in this iteration**.
>
> **This acceptance is conditional and is not a closure of D1.** It is explicitly *not* a claim that the
> course staff confirmed anything: Q7/Q35 are cited by the SRS but their text is not in this repository
> and **nobody on this team has seen it**. If the staff answer turns out to say that two pieces on a start
> square do not form a Double Block, the `unless` clause can never fire and the rule will have to change
> — that is an **Iteration 3** item, raised with the staff.
>
> **D1 therefore remains OPEN** in the table at the top of this file, and section 7 of the system report
> continues to list it as the one decision still open. It must not be rewritten as DECIDED or RATIFIED.

**A start square is protected.** `SquareType.isProtected()` returns true for `START`, so no capture can
happen there under any of the readings below. The question is only whether the piece may leave the castle.

**What the code does today.** It implements FR-19 including its `unless` clause. `Iteration2/src/Model/StandardMoveEngine.java`, in `moveFor`:

```java
if (piece.inCastle()) {
    // FR-19: a Regular 6 places the piece on its start square; the special die is ignored. An opponent
    // Double Block on the start square keeps the piece in its castle (FR-29).
    boolean canExit = roll.regular() == EXIT_ROLL && isPassable(board.startCell(owner.color()), owner);
    return canExit ? new Move(piece, 0) : null;
}
```

So a piece can be kept in its castle by two opponent pieces parked on its start square. This is merged into
`iteration-2` (T2-06, #77, Rakan).

**Alternatives.** Now that FR-19's `unless` clause is on the table, these are no longer three readings of a
contradiction. **A is the requirement text; B contradicts it; C is what the staff answers would require.**

| | Rule | Standing against the requirements | Consequence |
|---|---|---|---|
| A (today) | The block holds; the piece stays in its castle | **What FR-19 says**, and consistent with FR-29 | No requirement has to bend. But two opponents can park on a start square and shut a player out for as long as they like. With four players that is a real griefing move, and a player who rolls three 6s and still cannot move will think the game is broken. |
| B | The piece comes out onto its start square anyway, ignoring the block | **Violates FR-19** — it is exactly the case the `unless` clause excludes — and violates FR-29 | The player is never locked out. But it also needs a brand-new rule for the two pieces already there: they are on a protected square, so they cannot be captured, and the square would then hold three pieces of two colours, which no other rule allows. |
| C | A Double Block cannot form on a start square at all | Consistent with **Q7/Q35** as Rakan reports them; makes FR-19's `unless` clause unreachable and narrows FR-28 | Removes the lock-out at its source without ever contradicting the blocking rule, because there is simply no block to apply. Costs a narrowing of FR-28 that is not written in FR-28, and a change in code owned by Rakan. |

**Impact.** A is merged, tested and is what the requirement says, so it needs no work. B is both the most
expensive and the only option that breaks a requirement, so it should not be chosen on griefing grounds
alone. C is the option the staff answers point to, and it is a change to another developer's merged code
four days before CP2.

**Proposal (not decided).** Keep **A** for Iteration 2. The reason is now stronger than "it is merged and
tested": **A is what FR-19 literally requires**, and changing it without the staff answer in hand would mean
shipping code that contradicts the requirement text we are being graded against. Record the lock-out as a
known limitation in the system report and the retrospective. **If the staff confirm Q7/Q35, C becomes the
correct option** and should be done in Iteration 3 — or earlier if the answer arrives before CP2 and Rakan
has time. **This still needs the Product Owner to accept the lock-out explicitly** for Iteration 2, because
it is player-visible and it is the kind of thing a grader will try.

---

## D2 — Who gets SKIP_TURN or EXTRA_ROLL when an opponent's piece set off the chain

> ## ✅ DECIDED — 21/11/2026 — **Option A: the active player**
>
> **The rule.** A `SKIP_TURN` or `EXTRA_ROLL` falls on the player whose **turn** it is, never on the owner of
> the piece that landed on the surprise square, even when an effect chain set that square off with an
> opponent's piece (FR-42). Red is the active player, Red pushes Green onto a surprise square, the square
> draws "skip the next turn": **Red** misses the next turn. An `EXTRA_ROLL` likewise goes to **Red**.
>
> **Engineering explanation — written by the developer, not supplied by the Product Owner.** The rule is
> consistent with FR-34, which already gives the question in exactly this situation to the active player, so
> keeping the turn-level consequence with the active player avoids two different answers to the same
> question. **What the Product Owner approved is the rule itself**, quoted above; this paragraph is only the
> technical reading of why it fits the rest of the specification, and it should not be read as the Product
> Owner's words or reasoning.
>
> **This is Option A below, not the Option B that this register proposed.** The proposal is left in place,
> marked superseded.
>
> **Requirements affected:** FR-39, FR-40, FR-42 (FR-34 as the consistency argument). The meaning of the other
> four outcomes is unchanged, and the push is still chosen by the active player.
>
> **Implemented 21/11/2026:**
>
> | Where | What changed | Commit |
> |---|---|---|
> | `Iteration2/src/Model/SurpriseResult.java` | `affected()` keeps returning the active player for a turn outcome - behaviour unchanged, since a turn outcome carries no piece - and its javadoc now records D2 as an approved rule. New `turnAffected()` returns the active player and refuses when the outcome does not change the turn, so D2 is named at the call site. `turnTargetUndecided()` **removed**. | `016d3c1` (#90) |
> | `Iteration2/test/Model/SurpriseFactoryTest.java` | 45 -> 47 tests: a turn outcome in an opponent-triggered chain falls on the active player and explicitly **not** on the owner of the landed piece; the same in an ordinary chain; `turnAffected()` refused for every piece-moving outcome. | `016d3c1` (#90) |
> | `Iteration2/src/View/SurpriseDialog.java` | `UNDECIDED_NOTE`, the `surprise.undecided` label, `recipientUndecided()`, `neutralTitle(...)` and `neutralDescription(...)` **removed**. The card now always shows the Model's own title and sentence, which are addressed to the player whose turn it is - correct under D2 - beside the pill naming that player. `surprise.chainNote` stays and never claims the opponent is affected. | `ae6e52a` (#91) |
> | `Iteration2/test/View/SurpriseDialogTest.java` | the undecided test is rewritten as the D2 rule: the resolved result reports the **active** player as affected, with the owner of the landed piece explicitly different. | `ae6e52a` (#91) |
>
> **Before removing `turnTargetUndecided()`, every caller on every branch was checked.** Only my own four
> files referred to it (`SurpriseResult`, `SurpriseDialog`, `SurpriseFactoryTest`, `SurpriseDialogTest`). No
> file owned by Shafeek or Rakan calls it on any branch, including #92, #95 and #96. `GameModel`,
> `EffectQueue`, `ResolvingState` and `StandardTurnManager` do not reference it at all.
>
> **For T2-10 (#92):** `turn.skipNextTurn(result.turnAffected())` is now the intended call. `affected()`
> returns the same value for a turn outcome, so existing code keeps working unchanged.
>
> **Test evidence, Java 17 (Temurin 17.0.17), measured 21/11/2026:** 476/476 on the T2-09 branch (from
> 474/474) and 512/512 on the T2-11 branch. `SurpriseFactoryTest` 47/47, `SurpriseDialogTest` 16/16,
> `MvcDependencyTest` 4/4.
>
> **Not verified:** no manual gameplay was performed. Since **#92 merged (`1d47f2d`)** a surprise *is*
> triggered in a running game, so the only thing M5.4 now waits on is a person playing it on a real screen.

**The exact rule in question.** Red is taking the turn. A surprise moves **Green's** piece (FR-40), and
Green's piece lands on a surprise square, which draws "skip the next turn" or "roll again" (FR-39, FR-42).
Does **Red** (whose turn it is) skip or roll again, or does **Green** (whose piece landed)?

**Conflicting evidence.**
- FR-39 and FR-40 describe the outcomes and who chooses the opponent piece, but neither says who a *turn*
  outcome falls on when the two players differ.
- FR-42 says a question or surprise movement activates any square it lands on, which is what creates the case,
  but it does not resolve it.
- FR-34 **is** clear for questions: only the active player answers. By analogy the active player would also
  take the turn outcome - but that is an analogy, not a requirement.

**What the code does today.** T2-09 returns the **active player** as a *provisional* answer and marks the case
as unresolved rather than hiding it: `SurpriseResult.turnTargetUndecided()` is `true` in exactly this
situation, and the T2-11 dialog shows `SurpriseDialog.UNDECIDED_NOTE` saying the team is still agreeing it.
Changing the answer is described in the T2-09 notes as a one-line change in `SurpriseResult.affected()` plus
one test. Neither PR is merged (#90, #91).

**Alternatives.**

| | Rule | Consequence |
|---|---|---|
| A (provisional today) | The **active** player skips or rolls again | Consistent with FR-34's "the active player answers". But it is strange to play: Red pushes Green, Green lands on "skip a turn", and **Red** is punished for it. It also makes "push an opponent" self-harming, which no requirement suggests. |
| B | The **owner of the piece that landed** skips or rolls again | Reads naturally: the square acts on whoever stepped on it. Makes the push a weapon, which fits "move an opponent back". Risk: Red could hand *itself* an extra roll by pushing a piece onto an EXTRA_ROLL square - the benefit would go to Green, so actually it cannot be abused that way. |
| C | The outcome is skipped entirely in a cross-player chain | Safest, never surprising, but silently drops an outcome the player can see being drawn, which looks like a bug. |

**Impact (as assessed when the decision was open, 21/11).** The code already separates `active()` from
`triggerOwner()`, so all three were a small change in code owned by me, and the decision had to be taken
before #90 and #91 merged so that the `UNDECIDED_NOTE` would not ship to a player. **That was met:** Option A
was decided on 21/11 and is implemented in T2-09 and T2-11, both merged (`36661fc`, `12a01b6`).

**~~Proposal~~ — SUPERSEDED by the decision above.** This register proposed **B**, the owner of the piece that
landed, arguing that it reads the way a board game reads and makes FR-40's push meaningful. **The Product Owner
chose Option A instead**, on the grounds of consistency with FR-34, which gives the question in the same
situation to the active player. Option A is the rule; this paragraph is kept only as a record of what was
considered.

---

## D3 — What "did not answer" means, and whether a player can refuse to answer

> ## ✅ DECIDED — 21/11/2026 — **an explicit "No Answer" button**
>
> **The rule.** The question card carries an explicit button labelled **No Answer**. Pressing it submits
> `QuestionResult.NO_ANSWER` through the existing Model judging rule, which counts it as an incorrect answer
> under FR-35 and produces the backward movement of the question's level (−1 Easy, −2 Medium, −3 Hard). The
> normal feedback follows, including the correct answer (FR-36), and the player must press **Continue** to go
> on. **No timer is introduced**, and **accidentally closing the card is not an answer.** The four answer
> buttons behave exactly as before.
>
> **This is neither Option A nor Option B below.** The register proposed A (make the card non-closable and
> leave `NO_ANSWER` unreachable from the interface); the Product Owner chose to give the player an explicit,
> deliberate way to decline instead, which implements FR-35 fully without inventing a timer and without
> punishing a misclick. The proposal is left in place, marked superseded.
>
> **Requirements affected:** FR-35, FR-36, NFR-05 (presentation only).
>
> **Implemented 21/11/2026, commit `ae6e52a` (#91):**
>
> | Where | What |
> |---|---|
> | `Iteration2/src/View/QuestionDialog.java` | new button `question.noAnswer` (`QuestionDialog.NO_ANSWER_NAME`), label **No Answer**, built from the existing `CustomButton` with `Variant.GHOST` so it is the quietest option on the card. Its only action is `submit(QuestionResult.NO_ANSWER)`. The first submission now disables the four answer buttons **and** this one. Keyboard-accessible as a `JButton` (Tab, Space, Enter) with an accessible description. |
> | `Iteration2/test/View/QuestionDialogTest.java` | 12 -> 20 tests (see below). |
>
> **No question logic was duplicated in the View.** The button submits an index; `QuestionFactory.judge`
> decides that it is wrong and by how many steps. `QuestionResult` and `QuestionFactory` were **not changed** -
> `NO_ANSWER` and its judging already existed and were already tested in `QuestionFactoryTest`.
>
> **Test evidence, Java 17 (Temurin 17.0.17), measured 21/11/2026 — 8 new tests, all passing:**
>
> 1. clicking it submits `NO_ANSWER` through the Model and is judged incorrect, asked exactly once;
> 2. the backward movement is −1 / −2 / −3 for Easy / Medium / Hard, straight from the Model (FR-35);
> 3. the verdict and the correct answer are still shown, and Continue is required (FR-36);
> 4. afterwards every button is disabled, and a second click or a direct `submit` of a real answer changes
>    nothing and never asks the Model twice;
> 5. answering normally also disables the No Answer button, so the two routes cannot both be used;
> 6. Continue after No Answer calls the completion callback exactly once, however often it is clicked;
> 7. re-laying out the card answers nothing and no timer runs, so closing it cannot answer for the player;
> 8. **SPACE** is really bound on the button (`InputMap(WHEN_FOCUSED)` → `ActionMap`), and firing those
>    bindings submits `NO_ANSWER` — this replaces an earlier test that only called `doClick()`, which proves
>    nothing about the keyboard;
> 9. **ENTER is pinned down as *not* bound on the button** — a `JButton` binds only SPACE, and ENTER
>    activates the screen's default button instead;
> 10. the conditions a Tab traversal needs are asserted (in the tree, focusable, enabled, does not swallow
>    Tab) for this button and the four answers;
> 11. the button is focusable and carries an accessible description.
>
> **Tab order itself is NOT verified automatically** and is manual step **M4.4d**. The card is shown inside a
> `ModalOverlay`, which is a focus cycle root, but `LayoutFocusTraversalPolicy` only returns components that
> are *showing*, and nothing is showing without a real window — tried, and the policy returned no components
> at all. No `JFrame` is created in the suite, so this cannot be closed off-screen.
>
> `QuestionDialogTest` 23/23, full suite on the T2-11 branch **515/515**, `MvcDependencyTest` 4/4.
> **Checked by mutation:** removing the single line that disables the button on submission makes exactly 2 of
> these tests fail, so they are not vacuous.
>
> **Not verified:** no manual gameplay was performed. Since **#92 merged (`1d47f2d`)** the question card *is*
> opened by a running game, so the only thing M4.4 now waits on is a person playing it on a real screen. The
> Tab-order part of the keyboard requirement (M4.4d) needs a real window too and has **not** been run.

**The exact rule in question.** FR-35 is confirmed: not answering counts as a wrong answer, so the piece moves
back 1, 2 or 3 steps. But *how* does a player not answer? There is no time limit anywhere in the SRS, and
T2-11 deliberately implements no timer.

**Evidence.**
- `QuestionResult.NO_ANSWER = -1`, and `QuestionFactory.judge` accepts it and returns a backward result. That
  part matches FR-35 and is tested (`QuestionFactoryTest`, "not answering counts as a wrong answer").
- `Iteration2/src/View/QuestionDialog.java` documents `NO_ANSWER` as what is reported "when the player does
  not answer", and the T2-11 notes record that "a controller or a future timer can call it; there is no timer
  in this task."
- So today the only way to reach NO_ANSWER through the interface is to **close the dialog**. Whether the
  dialog *can* be closed is a window-decoration detail, not a decided rule.

**Alternatives.**

| | Rule | Consequence |
|---|---|---|
| A | The dialog cannot be closed; the player must pick one of the four answers | NO_ANSWER then never happens in play, and FR-35's clause is dead code that is only unit-tested. Simple, and no player ever loses steps to a misclick on the X. |
| B | The dialog can be closed, and closing it is a wrong answer | Implements FR-35 fully. Risk: a player closes the dialog by accident and is punished, with no warning and no undo. Needs a confirmation prompt to be fair. |
| C | Add a time limit, and running out of time is a wrong answer | The most faithful reading of "did not answer", and it makes the educational game tenser. But **no requirement gives a duration**, so the number would be invented, and NFR-05 says nothing about it. Out of scope for Iteration 2. |

**Impact (as assessed when the decision was open, 21/11).** A and B were both small changes in my own T2-11
code, which has since merged (`12a01b6`) with Option A in it. C is new scope and a number nobody has
specified - it should not be done in Iteration 2.

**~~Proposal~~ — SUPERSEDED by the decision above.** This register proposed **A**: make the card non-closable,
keep `NO_ANSWER` in the model as tested-but-unreachable code, and say so plainly in the system report. **The
Product Owner chose a third option** - an explicit button - which implements FR-35 fully, needs no timer, and
cannot punish a misclick because declining is a deliberate press rather than a closed window. This paragraph
is kept only as a record of what was considered.

---

## D4 — A push-back that would go past the pushed piece's start square

> ### ✅ RATIFIED by the Product Owner on 28/11/2026
>
> Recorded in [issue #75](https://github.com/shafeekseef81-svg/Sharks/issues/75), in the Product Owner's
> own words:
>
> > **D4 — RATIFIED.** Backward movement stops at the moving piece's own starting square and never
> > crosses it, in accordance with FR-32.
>
> **No gameplay change is required**: this is the behaviour already implemented and merged. The decision is
> now closed.
>
> | | |
> |---|---|
> | Implemented in | `EffectMover` (Shafeek, T2-10, merged) |
> | Author's tests | `EffectResolutionTest`, `SquareEffectTest` |
> | Independent test | `EffectChainIndependentTest` (Rakan, T2-12, #95, merged `5decd43`) |
> | Mutation-checked | yes — breaking FR-32 on purpose is caught by `pushStopsOnTheStartSquare` and `wrongAnswerStopsOnTheStartSquare` |
> | Status of planned test P10 | satisfied by the independent test above |

**The exact rule in question.** FR-32 says backward movement caused by questions or surprises stops at the
start square and does not go past it. When a surprise pushes an **opponent's** piece back ⌈R/2⌉ squares and
that would take it past **its own** start square, does it stop there, or is the push cancelled, or does the
piece go back into its castle?

**Evidence.**
- FR-32 is confirmed and says movement stops at the start square. It does not say whose start square, but the
  only sensible reading is the moving piece's own, since that is the square its route begins at.
- The T2-09 notes state the position explicitly: "A piece standing on its own start square stays eligible;
  stopping a backward move there is FR-32 and belongs to T2-10." So T2-09 offers such a piece as a target and
  leaves the stopping to the effect queue.
- `StandardMoveEngine.isPassable` is already direction-independent and documents that "backward moves
  (questions, surprises) can use it as well", so the blocking half is ready.
- **The stopping is implemented on `iteration-2`.** `Model/EffectMover` and its FR-32 stop arrived with
  **#87 (`e2bbdaa`)**, and the wiring of the effects into the turn arrived with **#92 (`1d47f2d`)**, so the
  whole path is on the baseline and reachable in play. The RTM snapshot
  (`T2-14_RTM_Coverage.md`) was taken before those merges and still lists FR-32 as having 2 tests, both by
  the authors; Rakan's independent test named below is not in that count.

**Alternatives.**

| | Rule | Consequence |
|---|---|---|
| A | The piece stops on its start square and stays there | The plain reading of FR-32. The piece keeps its place in the game and the push still hurts. |
| B | The push is cancelled if it cannot be made in full | Treats the push like an exact-finish move (FR-31). But FR-32 already says movement *stops*, which is the opposite of cancelling, so this contradicts a confirmed requirement. |
| C | The piece goes back into its castle | Much harsher than any requirement suggests, and FR-26 reserves the castle for captures. |

**Impact.** This is in Shafeek's T2-10, and **both parts are now merged** — part 1 as `e2bbdaa` (#87) and
part 2 as `1d47f2d` (#92). It is a requirement that is already confirmed, so this is less a decision than a
**check that T2-10 implements A** — and that check has now been made, below.

**The code matches FR-32 exactly, re-verified on `1d47f2d` (23/11/2026).** `EffectMover.backwardTarget`
computes the progress a backward effect reaches as

```java
int target = Math.max(0, from - steps);   // never behind the starting square (FR-32)
```

Progress 0 **is** the piece's own starting square, so a push that would go further stops there and the piece
stays on the board. That is **Option A**, word for word what FR-32 says ("movement stops at the start
square"), and it is neither Option B (cancel the push) nor Option C (back to the castle). The same method
then walks the route backwards and stops before an opponent's Double Block, which is FR-29 applied in the
other direction — the two rules compose rather than conflict.

**Verified on 21/11/2026 in the integration build — Option A is already implemented and independently
tested.** Checked in a worktree holding `iteration-2` plus #79, #91, #92, #95 and #97:

- `Iteration2/src/Model/EffectMover.java` states it in its own javadoc ("Backward movement stops at the
  owner's starting square and never crosses it (FR-32)") and implements it at the method that computes the
  progress a backward effect reaches ("never behind the starting square (FR-32), never past a block").
- Four tests name FR-32, and one of them is **exactly the D4 case**: *"FR-32: a pushed opponent stops on its
  own start square and does not cross it"*. It lives in
  `Iteration2/test/Model/EffectChainIndependentTest.java` — **Rakan's independent T2-12 tests (#95)**, so it
  also satisfies SDP 5.3.4: it was written by someone who did not write the effect mover.

**Proposal (not decided).** Ratify **A**. There is nothing left to build, and nothing left to decide — this
is a formality that brings the register in line with code that already behaves this way. The earlier action
item ("ask Shafeek to confirm") is **done**; what remains is the Product Owner saying so, after which M6.2
and the planned test P10 can be judged.

**One honest caveat about the evidence.** On `iteration-2` today, FR-32 is named by tests in
`SquareEffectTest` and `EffectResolutionTest` — **both written by the author of the code**. The independent
test that covers exactly the D4 case, *"FR-32: a pushed opponent stops on its own start square and does not
cross it"*, is in Rakan's `EffectChainIndependentTest`, which is on **#95 and not merged yet**. So the
ratification rests on verified-but-not-independent coverage until #95 lands. That is a reason to merge #95,
not a reason to delay the ratification.

---

## D5 — EXTRA_ROLL and SKIP_TURN in the same **turn** (they can never share one **chain**)

> ### ✅ RATIFIED by the Product Owner on 28/11/2026
>
> Recorded in [issue #75](https://github.com/shafeekseef81-svg/Sharks/issues/75), in the Product Owner's
> own words:
>
> > **D5 — RATIFIED.** A surprise extra roll is taken before a pending roll from a regular 6. A
> > subsequent SKIP_TURN cancels the pending roll from the 6, and the player misses exactly one turn
> > (Q27, Q56).
>
> **This is exactly the narrowed proposal this entry arrived at** after the correction of 22/11 — points
> (1) and (2) of the correction block below — and **no gameplay change is required**: it is the behaviour
> already implemented and merged.
>
> **Verified on `06e2ab2` for this ratification**, by running the two named tests:
>
> ```
> EffectResolutionTest > D5, Q56: the extra roll reaches skip-the-next-turn: the pending 6 is cancelled  [OK]
> EffectResolutionTest > Table 2, Q56: skip the next turn cancels the pending 6 and passes over the ...  [OK]
> 2 tests successful, 0 failed
> ```
>
> | | |
> |---|---|
> | Implemented in | `StandardTurnManager.markSkip` / `addSurpriseRoll` (Shafeek, merged) |
> | Tests | `EffectResolutionTest.skipTurnAfterTheExtraRollCancelsTheSix`, `.skipTurnCancelsTheSixAndPassesOverThePlayerOnce` (`e89e0c2`, #92) |
> | Mutation-checked | yes, by Shafeek — without the 6 being cancelled in `markSkip`, both tests fail |
> | Status of planned test P9 | done |
>
> The alternatives A/B/C further down are kept only as the record of what was considered before it was
> understood that a chain can never hold both outcomes. **They were not what was ratified.**

> **The title of this entry was wrong until 22/11/2026, and the wrong title *was* the problem.** It read
> "in the same effect chain". The two words matter and are not interchangeable:
>
> | Term | What it means here | Can both outcomes occur in it? |
> |---|---|---|
> | **one chain** | the effects set off by a **single move**, each square activating the next (FR-42) | **No.** A turn outcome moves no piece, so `EffectQueue.skip` ends the chain as soon as one is drawn. |
> | **one turn** | everything from the player's first roll to the end of their turn, which may contain **several** rolls and so several chains | **Yes**, but in exactly one order (see the correction below). |
>
> The original question — "if one chain draws EXTRA_ROLL and another draws SKIP_TURN, do they cancel?" —
> described something that **cannot happen**, because it assumed both could sit in one chain. The real case
> is a sequence of two chains inside one turn. Everything below is kept, with the alternatives marked as
> answering the impossible version of the question.

**The exact rule in question.** A chain (FR-42) can set off more than one surprise. If one draws EXTRA_ROLL
and another draws SKIP_TURN, and both fall on the same player, what happens? Do they cancel out, does the last
one win, or do both apply (roll again now, and miss the next turn)?

**Evidence.**
- FR-39 says a surprise square triggers exactly one outcome - per square, not per chain. FR-42 allows a chain
  to touch several squares, so several outcomes in one chain are possible **in general** - but not two
  *turn* outcomes, because the first of those ends the chain. This is the distinction the entry's old title
  got wrong.
- Nothing in the confirmed requirements says how two turn-level outcomes combine.
- `Player.skipNextTurn()` exists on `iteration-2`, and the wiring the T2-09 notes describe
  (`turn.skipNextTurn(result.affected())` and `turn.grantSurpriseRoll()`) is now in place. The effect queue
  and the turn states arrived with **T2-13 (`c689a85`, #79)** and **T2-10 part 1 (`e2bbdaa`, #87)**, and the
  wiring itself with **#92 (`1d47f2d`)**, so every piece this decision depends on is on the baseline.
- The chain guard mentioned in the plan limits chain length, so this is rare, not impossible.

**Alternatives.**

| | Rule | Consequence |
|---|---|---|
| A | Both apply: the player rolls again now, then misses the next turn | Each outcome does what it says, and no outcome is silently dropped. Needs the turn code to hold both flags at once. |
| B | They cancel each other out | Tidy and easy to explain, but the player watches two outcomes be drawn and nothing happens, which looks broken. |
| C | The last outcome in the chain wins | Simplest to implement, but the result then depends on the order the queue happens to run in, which is an implementation detail, not a rule. |

**Impact.** Unmerged code owned by Shafeek (T2-10) and Rakan (T2-13). Rare in play, so low risk either way -
but it should not be left to whichever line of code runs last.

> ### ⚠️ Correction, 22/11/2026 — the question as written below is based on a wrong premise
>
> Shafeek established, with a test, that **`SKIP_TURN` and `EXTRA_ROLL` can never arrive in the same effect
> chain at all.** A turn outcome moves no piece, so `EffectQueue.skip` ends the chain as soon as one is
> drawn. The two can only meet **within one turn**, and then in exactly **one** order: a Regular 6 lands on
> `EXTRA_ROLL`, and the movement of that surprise roll then reaches a `SKIP_TURN` square.
>
> So the alternatives A/B/C below ("both apply" / "cancel out" / "last one wins") never arise, and my earlier
> recommendation to "ratify A, both apply" was answering a question that cannot occur.
>
> **What really happens in the one reachable case**, pinned down by
> `EffectResolutionTest.skipTurnAfterTheExtraRollCancelsTheSix` (commit `e89e0c2`, #92): the surprise extra
> roll is taken, and the later `SKIP_TURN` then **also cancels the pending roll from the 6** (SRS Table 2,
> Q56) and the player misses **exactly one** turn. Shafeek mutation-checked it: without the 6 being cancelled
> in `markSkip`, that test and `skipTurnCancelsTheSixAndPassesOverThePlayerOnce` both fail.
>
> **So D5 is no longer a rule to invent — it is a behaviour to ratify, and it is now tested.** What the
> Product Owner is being asked to confirm is narrower than the original question:
>
> 1. a surprise extra roll is taken **before** a pending roll from a 6 (Q27);
> 2. a later `SKIP_TURN` cancels that pending 6 as well (Q56), and exactly one turn is missed.
>
> The planned test **P9** is therefore **done**, by Shafeek rather than in T2-12. The text below is kept
> because it records what was considered before the chain behaviour was understood.

**Verified on 21/11/2026 in the integration build — the code already behaves as Option A, and the
six-vs-surprise half of the question is already settled against SRS Table 2.** In
`Iteration2/src/Model/StandardTurnManager.java`:

- `markSkip(player)` adds the player to a `skipNext` set, and clears `bonusRoll` only when that player is the
  current one — i.e. a skip **cancels a pending roll from a 6** (documented as Table 2, Q56).
- `addSurpriseRoll()` increments a separate `surpriseRolls` counter, documented as "taken **before** a pending
  roll from a 6" (Q27).
- The two live in **independent fields**, so a chain that produces both does both: the surprise extra roll is
  taken now, and the skip applies to the next turn. A skip cancels the **6's** pending roll but **not** a
  surprise extra roll.

So the class already answers more than D5 asked: the ordering against the rule of 6 is decided and carries
Table 2 references (Q56, Q27), citing "SRS section 2, open rule question 4".

**~~Proposal (not decided). Ratify A (both apply)~~ — SUPERSEDED 22/11/2026 by the correction at the top of
this entry.** It is struck through rather than deleted because it is what was on the table before Shafeek
showed that a chain can never hold both outcomes. Two things in it were wrong or misleading:

- "**both apply**" answered the A/B/C question, and that question cannot arise: a turn outcome moves no
  piece, so the chain ends as soon as one is drawn.
- the refinement "a skip cancels a pending roll from a 6, **but not a surprise extra roll**" described a
  situation that cannot occur either — a surprise extra roll is never still pending at the moment a skip is
  applied, because it is taken first (Q27).

**The single live proposal for D5 is the one in the correction block above**: ratify (1) that a surprise extra
roll is taken before a pending roll from a 6 (Q27), and (2) that a later `SKIP_TURN` cancels that pending 6 as
well and exactly one turn is missed (Q56). Nothing else in this entry is being proposed.

**~~Still missing~~ — CLOSED 22/11/2026.** This said no test covered a chain producing both a skip and an
extra roll. Shafeek has since shown that such a chain **cannot exist** (see the correction at the top of this
entry) and has tested the one case that can actually happen, in
`EffectResolutionTest.skipTurnAfterTheExtraRollCancelsTheSix` (`e89e0c2`, #92). Planned test **P9 is done**.

---

## How these get closed

**Done on 21/11/2026:**

1. ~~D2 and D3 must be closed before #90 and #91 merge.~~ **Both decided and implemented.** D2 is in
   `016d3c1` (#90) and `ae6e52a` (#91); D3 is in `ae6e52a` (#91). The "undecided" note no longer ships to the
   player. Both PRs had approvals before these commits, so **those approvals are now stale and the PRs need a
   fresh review** - that is expected, not hidden.

**Still to do:**

2. **D1 is the only decision still open.** It needs the **course staff's** answer on Q7/Q35, and is
   explicitly **not** closable by the Product Owner alone: the SRS cites those answers by number without
   reproducing them, and the Q&A sheet is not in this repository. The Product Owner confirmed on 28/11/2026
   that **the implementation stays unchanged meanwhile**, following the text of FR-19. Blocks M3.
3. **D4** and **D5** are now **ratifications, not investigations.** Both were checked against the
   integration build on 21/11/2026 and the code already behaves as this register proposed:
   - **D4** is implemented in `EffectMover` and covered by Rakan's independent test
     *"FR-32: a pushed opponent stops on its own start square and does not cross it"* (#95). Nothing to
     build; the Product Owner only has to ratify Option A.
   - **D5** was re-framed on 22/11: Shafeek showed that a chain can never contain both outcomes (a turn
     outcome ends the chain), and tested the one case that can occur within a turn — a 6 onto `EXTRA_ROLL`,
     whose surprise roll then reaches `SKIP_TURN`, where the pending 6 is cancelled too and one turn is
     missed (`e89e0c2`, #92). Planned test **P9 is done**. The Product Owner now only has to ratify those
     two sentences.
4. M3 in `T2-15_AcceptancePlan.md` stays unjudged until D1 is decided. **M4.4 and M5.4 now have an approved
   rule to judge against**, but neither has been run: the dialogs are still not opened by a running game
   until T2-10 (#92) merges.
5. Each decision above is also to be posted as a comment on the PR that implements it, so the implementer
   sees it without reading this file.
