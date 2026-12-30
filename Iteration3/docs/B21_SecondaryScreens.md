# Secondary screens in the Premium Ocean look

Owner: Shafeek. Working name B21; rename it if the team gives that number to something else.
AI assistance: Claude Code (Anthropic) wrote this code, its tests and this document for Shafeek, who reviews them
(SRS R-8, SDP [9]).

## What changed
Only the look, the layout and the keyboard use. Validation, data, callbacks and component names are as before.

| Screen | Main changes |
|---|---|
| Game History | Statistics and Export in the header; gold winner column; empty state with the compass |
| Statistics | Level cards over each level's sea; medals for ranks 1-3 |
| How to Play | Jump buttons to the five sections; arrow and page keys scroll; trophy beside the goal |
| Administrator Login | Card on the left over the main menu's shark; error and lock messages with an icon |
| Question Management | Gold Add button; success and problem strips; Enter edits and Delete asks to delete the selected row; empty state |
| Question form, Change Password, delete cards | Dark glass cards with the same fields and messages |

In every table Tab now leaves the table (the arrow keys move inside it). No animation was added, so reduced motion
needs nothing new.

## Not changed, on purpose
- **Match Replay (`ReplayView`)**: B20 (`feature/mohamed/B20-tide`) changes this file. It keeps its old look until B20
  is merged; then `View.ocean` can be applied to it.
- **`ConfirmDialog`**: the game and the menu use it too. So the cards after *Export to Excel* and the "database was
  damaged" card, both opened by `NavigationController`, keep the old look.
- `Theme`, `CustomButton`, the other shared components, `NavigationController` and `GameController`.

## Effects outside these screens
- `PauseMenu` shows `HowToPlayView.rulesContent()`, so its rules card has the new sections (checked at both sizes).
- `QuestionManagementController`: one import, and its two `new ConfirmDialog(` are now `new OceanConfirmDialog(`.

## Temporary adapters, for Mohamed
All are in `View.ocean`, except `View.OceanConfirmDialog`.

| Adapter | Extends / replaces | To integrate |
|---|---|---|
| `OceanArtwork` | the shared asset loader | Replace the body of `get(Art)` with a call to the shared loader |
| `OceanButton` | `CustomButton` | `GOLD` = `PRIMARY`, `GLASS` = `LIGHT`, `DANGER` = `DANGER` |
| `OceanChip` | `ToggleChip` | Second argument is the level whose dot it shows |
| `OceanField.Text`, `.Password` | `StyledTextField`, `.Password` | Same constructor order; the icon is an `Icons.Type` |
| `OceanTable`, `OceanScrollBarUI` | `StyledTable`, `SlimScrollBarUI` | `style(table)` and `scroll(table)` have the same names |
| `GlassPanel`, `OceanBackdrop` | `CustomPanel`, `GradientBackground` | |
| `OceanStyle`, `OceanNotice` | `Theme` and `UiKit` parts | Colours, header, headings, empty state, message strip |
| `OceanConfirmDialog` | `ConfirmDialog` | Delete it once `ConfirmDialog` has the new look |

## Artwork at run time
`build.bat` and `build.sh` pack `assets/images/` into the JAR under the same path, so a JAR copied **alone** to another
folder shows every picture. `OceanArtwork` looks in the JAR (`/assets/images/`) first, then in `assets/images/` beside
the program, then in the project folder (for a start from an IDE). A new picture only has to be put in the folder.

## Build scripts
- `build.bat` and `test.bat` name every package; the Unix scripts find the sources themselves. `build.bat` now has
  `View\ocean`, and `test.bat` has `test\View\components`, whose 7 test classes it did not run before.
- `test/Architecture/BuildScriptsTest` fails when a package is missing from either file, or a picture from the JAR.

## Question form in a low window
Only the fields scroll; the title, the levels, *Cancel* and *Save* stay in view. After a refused save the first message
is scrolled into view, and Tab brings each field into view.

## Fixes after the RC2 check (27/12)
- Question form: Tab and Shift+Tab leave the question text. Before, Tab typed a tab into the question.
- Change Password: the card grows when a message appears, so *Cancel* and *Save Password* stay whole.
- `OceanConfirmDialog`: a word wider than the card, such as a file path, is broken after a folder separator.

## Fonts of other systems
The Linux fonts are wider than Segoe UI. `OceanTable.keepWhole` keeps IDs, dates, times and levels whole and lets the
names and questions share the rest; a long title in `OceanConfirmDialog` continues on a second line.

## Merging
Merge B20, B18 and B16 in any order. The open PRs #162 (B3) and #164 (B5) also edit `QuestionManagementView`,
`QuestionFormDialog` and `QuestionManagementController`: whichever is merged second has to resolve those files by
keeping the other branch's logic and these looks.

## Pictures
`tools/screens/SecondaryScreens.java` opens the real window with sample data and saves every screen at 1280x760 and
1024x640:

    java -cp "build/classes;lib/h2-2.5.252.jar" tools/screens/SecondaryScreens.java OUTPUT_FOLDER
