# Sharks Lab

The game plays itself, through the same commands a person uses, and this page says what happened.
Regenerate it with `tools/sharks-lab.ps1` (or `tools/sharks-lab.sh`); the seeds are fixed, so the
numbers come out the same. The players are simulated: these numbers describe the rules of the game,
not how people behave.

## 1. Do the rules hold?

9,000 complete games (every level, 2 to 4 players), 25 rules of the SRS checked after every decision:
**74,727,255 checks, 0 violations.**

| Rule | Checked |
|---|---:|
| FR-15/43 only finished or skipped players are passed over | 236,080 |
| FR-17 the steps follow the dice of the level | 3,901,630 |
| FR-19 no castle exit onto an opponent Double Block | 11,298 |
| FR-20 a roll alone moves nothing | 3,919,870 |
| FR-20 only the moved and captured pieces change place | 37,005,011 |
| FR-22 exactly the third 6 in a row is cancelled | 3,916,651 |
| FR-24 a piece lands where its highlight said | 2,913,892 |
| FR-26 a captured piece is back in its castle | 92,396 |
| FR-26 a lone opponent on an open square is captured | 92,396 |
| FR-26 nobody captures an own piece | 92,396 |
| FR-27 a protected square prevents the capture | 31,357 |
| FR-27 two colours share only protected squares | 307,423 |
| FR-29 a dice move never crosses an opponent Double Block | 594,262 |
| FR-29/41 a card move never crosses an opponent Double Block | 10,967 |
| FR-31 no piece passes the finishing square | 3,033,273 |
| FR-32 backward movement stops at the start square | 87,519 |
| FR-33 a home path holds only its own colour | 4,107,293 |
| FR-34 no piece moves while a card waits | 132,335 |
| FR-34 the question has the level of its square | 100,004 |
| FR-34/39 a card waits exactly while the turn is resolving | 6,966,097 |
| FR-35 an answer moves 1, 2 or 3 steps, forward only if right | 100,004 |
| FR-37 no question repeats before its level is used up | 100,004 |
| FR-43 a finished player never has the turn | 6,957,097 |
| FR-44 every match ends | 9,000 |
| FR-44/45 all but one player finish, all places differ | 9,000 |

That the check can fail is shown by `RulesSoakTest`, which plants five faults in the game (a capture on
a protected square, a captured piece that stays, a move that drags another piece, a card that crosses a
Double Block, a piece that lands one square late) and requires each to be noticed. The other rules have
no planted fault.

## 2. How long is a match?

Medians of 500 games per line; the players choose at random and answer half of the questions right.

| Level | Players | Dice rolls | Piece moves | Questions | Captures | Rolls that move nothing |
|---|---:|---:|---:|---:|---:|---:|
| Easy | 2 | 176 | 152 | 0 | 3 | 14% |
| Easy | 3 | 318 | 270 | 0 | 9 | 14% |
| Easy | 4 | 488 | 414 | 0 | 18 | 15% |
| Medium | 2 | 317 | 208 | 10 | 4 | 34% |
| Medium | 3 | 565 | 376 | 18 | 12 | 34% |
| Medium | 4 | 881 | 587 | 29 | 25 | 34% |
| Hard | 2 | 216 | 168 | 7 | 2 | 23% |
| Hard | 3 | 371 | 286 | 12 | 5 | 23% |
| Hard | 4 | 540 | 417 | 18 | 11 | 23% |

## 3. What wins: knowing the answers, or choosing the right piece?

One player gets an advantage over players who guess every answer (one right in four). The table gives
how many percentage points of win chance it adds to an even share, over 20,000 games per number
(95% of runs would fall within about 0.7 points). Easy has no questions.

| Level | Players | Knows every answer, random pieces | Knows every answer, careful pieces for all | Chooses pieces carefully, others at random |
|---|---:|---:|---:|---:|
| Medium | 2 | +4.9 | +2.6 | +38.5 |
| Medium | 4 | +4.7 | +2.9 | +44.7 |
| Hard | 2 | +1.3 | +1.2 | +26.2 |
| Hard | 4 | +2.0 | +1.0 | +30.9 |

## 4. Is a seat favoured?

Share of wins by turn order, four players who all play alike, 20,000 games per level.

| Level | 1st | 2nd | 3rd | 4th |
|---|---:|---:|---:|---:|
| Easy | 25.4% | 24.9% | 24.8% | 24.8% |
| Medium | 26.1% | 24.7% | 24.4% | 24.8% |
| Hard | 25.8% | 25.3% | 24.8% | 24.1% |
