# RC2: what changed after RC1

RC2 is RC1 (`bb81f38`) plus the changes below. `RC1_REPORT.md` still describes what is inside; its manual
acceptance checklist applies to RC2 and **has not been completed for RC2 by anyone**.

| Change | Where | For the review of |
|---|---|---|
| A surprise roll that moves nothing is no longer reported as a rolled 6, with a regression test | `GameController` | Rakan (file owner) |
| Ocean look for the pause menu, question, surprise and confirm cards, sound settings and replay. Behaviour, texts and component names unchanged | `PauseMenu`, `QuestionDialog`, `SurpriseDialog`, `AudioSettingsPanel`, `ReplayView`, `CustomButton`, new `OceanSliderUI` | Shafeek, Rakan |
| The leave-game and message cards use `OceanConfirmDialog` | `NavigationController` | Rakan (file owner) |
| Two tests adjusted to the dark cards: the No Answer button is measured against the card it sits on; an unchosen answer is neutral dark instead of light grey | `NoAnswerVisibilityTest`, `LearningCardTest` | Shafeek, Rakan |
| Release script: `--name`, and only the original-audio check may abort | `tools/make_iteration3_zip.py` | Rakan (file owner) |

Manual checks still open: the three matches (Easy, Medium, Hard), the visual changes on a second computer,
keyboard play on the new cards, and audio on the RC2 file.

AI assistance (academic disclosure): these changes were made with Claude Code (Anthropic) for Mohamed Zereny.
Team review pending.
