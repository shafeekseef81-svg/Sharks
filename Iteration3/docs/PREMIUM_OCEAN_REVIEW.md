# Premium Ocean Edition: shared changes to review

Branch `feature/mohamed/premium-ocean`, from `main` at `0db2a7a`. Nothing is committed or pushed yet.

## For Rakan

| File | Change | Why |
|---|---|---|
| `build.sh` | One line after `javac`: `cp -r res/. build/classes/` | Without it the pictures are not in the JAR |
| `build.bat` | `xcopy res build\classes` with the same error handling as `javac` | The same, on Windows |

No controller changed. `MainMenuView` keeps its constructor, its actions and its button names, so
`NavigationController` compiles and behaves as before. The `previewGame` argument is no longer drawn.

Your bonus B12 (How to Play) is now the first row under New Game.

## For Shafeek

`GameBoardView` is now redesigned (side cards, turn card, player cards with a race lane, legend, dice stage),
as agreed by the team on 2026-12-26. Its public methods and component names are unchanged. `ChatBar`,
`ReactionLayer`, `PieceChatPanel` and game history are not edited. They do look different in places:

- `BoardComponent.pawnIcon` (your chat rows) now shows the shark's head instead of a pawn;
- the four player colours in `Theme` changed to coral red, ocean emerald, metallic gold and ocean blue.

## Shared components that changed

| File | Change | Effect on your screens |
|---|---|---|
| `ColorSwatch`, `StyledTextField`, `ToggleChip` | Opt-in ocean styles | None unless a screen asks for them |
| `CustomButton` | Three new variants: `HERO`, `OUTLINE`, `MENU` | None: the existing variants paint as before |
| `Theme` | New `NAVY`, `SHARK_YELLOW`, `brand(size)`; new player colours | Every screen shows the new player colours |
| `Assets`, `Picture`, `OceanBackground`, `Brand` | New | None until a screen uses them |

## One changed test

`MainMenuViewTest`: the three tests about the small board preview on the menu are replaced, because the
approved design shows the shark there. The new test checks that the picture is in the build and that the menu
column leaves its side of the screen free. The suite has one test fewer (1110 instead of 1111). `VisualEventsTest` then adds three tests (1113).

## Pictures

`res/images` holds the game's pictures (about 3 MB). They are AI-generated; `level-easy.jpg` is a crop of the
approved setup mockup. A missing picture falls back to the earlier drawing, and `-Dsharks.skin=classic`
starts the game with the earlier board and pawns.

## Audio hooks for Rakan

See section 2 of `PREMIUM_OCEAN_INTEGRATION.md`.

## Integration and audio

See `PREMIUM_OCEAN_INTEGRATION.md`: order, conflicts, audio rules (one sound, one trigger), evidence and release checks.
