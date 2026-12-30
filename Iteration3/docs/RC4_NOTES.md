# RC4: what changed after RC3

RC4 is RC3 (`bf554d8`) plus the changes below. Everything else, including the game rules, the questions and the
sounds, is the same as in RC3.

| Change | Author | Test |
|---|---|---|
| Sharks swim to their square, out of the castle, home after a capture and to the finish, instead of hopping (#205) | Shafeek | `SwimTimingTest`, `BoardMotionTest`, `TimingTest` |
| A move and its captures share 1750 ms, and the replay waits for a running movement, so no swim is cut at 1x, 2x or 4x (#205) | Shafeek | `SwimTimingTest`, `ReplayScreenTest` |
| Space rolls on every turn (below) | Mohamed | `KeyboardTurnFocusTest` |
| README describes the final version | Mohamed | |

**Space after a roll.** Shafeek's RC3 check found that the second Space opened the list of chat senders. While the dice
roll, Roll Dice is disabled, and Swing gives the focus of a disabled button to the next control, which was "Writing as".
Now the focus waits on the board and returns to Roll Dice for the next roll. A player who is writing in the chat keeps
the focus. The test sends every key to whatever has the focus; it failed on RC3 at the second roll.

**Reduced motion:** nothing swims; the shark appears on its square after a short pause, as in RC3.

## Acceptance checklist (RC4)

- [ ] A few turns on Medium or Hard: the sharks swim, a captured shark swims home, the dice animation is whole.
- [ ] Replay of a match with captures at 1x, 2x and 4x: no shark jumps to its place.
- [ ] Several turns with Space and the numbers 1-4 only.
- [ ] Reduced motion: no swimming.
- [ ] Type in the player chat while the turn changes: the text is not interrupted.

AI assistance (academic disclosure): Mohamed's changes were made with Claude Code (Anthropic); Shafeek's commits carry
their own disclosure.
