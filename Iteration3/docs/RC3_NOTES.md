# RC3: what changed after RC2

RC3 is RC2 (`6ce02d7`) plus the changes below. It answers the RC2 acceptance results on PR #202: Rakan passed the
Easy match, real audio and settings; Shafeek played Medium and Hard. Those checks were made on RC2, so the changed
areas below **still need a human check on RC3**.

| Change | Author | Test |
|---|---|---|
| Tab leaves the question text, Change Password grows with its message, long export paths are not cut (#204) | Shafeek | `SecondaryScreensLookTest` |
| Audio device test judged over three windows; new offline speed check | Rakan | `AudioPlaybackTest` |
| "Push an opponent back" card: no line is cut; header aligned | Mohamed | `SurpriseDialogTest` |
| After No Answer the keyboard focus goes to Continue | Mohamed | `ModalOverlayFocusTest` |
| The chat row stays whole with a very wide name | Mohamed | `ChatLayoutTest` |
| Keys 1-4 move the highlighted piece with that number; each shows its number | Mohamed | `KeyboardPieceChoiceTest`, `ChatBarTest` |
| Explanations of Q-009, Q-021 and Q-027 reworded after checking the course slides | Mohamed | existing B18 tests |

**Reduced motion and thunder:** with reduced motion no lightning is drawn, and the Hard game keeps its rare thunder
as ambience. The setting is about movement; sound has its own mute and volume.

**Keyboard:** a turn can now be played without the mouse (Space, then 1-4; A-D on a question; Tab, Space and Enter
on buttons). No screen reader was tried, and the board itself is not described to one.

## Acceptance checklist (RC3)

- [ ] A push surprise: the whole card is readable.
- [ ] No Answer, then Space: the card closes.
- [ ] Some turns with the keyboard only: Space, then the number on a piece.
- [ ] Type digits and spaces in the player chat: nothing moves and nothing is rolled.
- [ ] Add/Edit Question: Tab and Shift+Tab move between fields; a wrong Change Password shows the whole card.
- [ ] Export to Excel: the whole file path is readable.
- [ ] 1024x640 with a 12-letter name: the chat row is whole.

AI assistance (academic disclosure): Mohamed's changes were made with Claude Code (Anthropic); Shafeek's and Rakan's
commits carry their own disclosures. Team review pending.
