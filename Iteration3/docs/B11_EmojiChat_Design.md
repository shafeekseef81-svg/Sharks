# B11 (bonus): emojis and player chat - design

**Status:** implemented 14/12/2026, with the fixes from the branch review (`test.sh` 794/794); the hooks in teammates' files (section 5) wait for their OK. **Owner:** Shafeek Saif.
**Kind:** an optional bonus, released on its own; nothing in the regular game changes without it.
**Next:** B12, online play on the same network, is a separate project. It will reuse this chat.

Claude (Anthropic) helped draft this design, as recorded in SRS R-8 and SDP [9].

## 1. Intent

During a game the players can **react with an emoji** and **send short messages**. Both appear in the existing
piece chat on the board screen.

**Why:**
- a visible bonus of Shafeek's for the Iteration 3 presentation;
- the base for B12. Online, the same row will send the messages between computers.

## 2. What the player sees (approach 1, chosen 14/12)

```
┌ PIECE CHAT ─────────────────────────┐
│ ♟ Ann:  Good luck, everyone!        │  automatic line of the pieces (unchanged)
│ ▲ Cat:  ha, nice                    │  a player's message: bubble filled with Cat's colour
│ ▲ Cat:  😂                           │  a reaction: the emoji, large, in a bubble in Cat's colour
│ [▲ Cat] [Type a message…] [😀] [➤]  │  the new row
└─────────────────────────────────────┘
on the board: a large 😂 rises above Cat's castle and fades within 2 s
```

- **The row** is at the bottom of the PIECE CHAT card. It has four parts:
  - the **sender pawn**;
  - a **message field**, with the placeholder "Type a message…";
  - an **emoji button**;
  - a **send button**.
- **The sender pawn** shows who is writing: the pawn in the player's colour (with B9, also its shape), and the tooltip "Writing as Cat".
  - It switches to the current player at the start of every turn.
  - A click opens a small list of the game's players, to write as someone else. So anyone at the table can react at any time.
- **A message:**
  - Enter or ➤ sends it, and the field is cleared;
  - Esc leaves the field and returns the focus to the board.
- **A player's message** is a bubble filled with the player's colour, in that colour's text colour, under the player's name. The pieces' automatic lines keep their current look, so the two can't be confused.
- **The emoji button** opens a small popup with 8 emojis: 😀 grin, 👍 thumbs up, 😮 wow, 😂 laugh, 😢 sad, 🎉 party, 🦈 shark (the team), ❤️ heart. Choosing one sends it as a reaction at once. It is not put into the text.
- **A reaction** is shown in two places:
  - a bubble in the piece chat, with the emoji large, in the sender's colour;
  - on the board, the emoji (about 1.5 cells, at least 36 px) above the **sender's castle** (their corner, with their name). It rises about 0.8 of a cell and fades out over 2 s. At most 3 are on the board at once; a fourth removes the oldest.
- **The emojis are drawn by the game (Java2D).** Java on Windows shows emoji characters without colour, or as empty squares. Our own drawing looks the same on Windows, macOS and Linux.

## 3. Rules

1. **A message** is at most **80 characters** after trimming. Line breaks and other control characters become spaces. An empty or blank message is not sent.
2. **Rate limit:** at most **one message or reaction per second per sender.** A faster one is ignored. The field keeps its text, so nothing typed is lost.
3. **Hebrew, English and mixed text** show correctly in the field and in the bubbles.
   - A player's text is never passed through `UiKit.ltr()`. Its U+200E is drawn as a thin bar by `drawString` (seen in #115 and #151).
4. **Typing never plays the game.** While the field has focus, Space types a space and M types an "m". They do not roll the dice or switch the sound.
   - The board screen binds both in `WHEN_IN_FOCUSED_WINDOW` (`GameBoardView`, roll and sound). Those key presses must be consumed by the field.
5. **The field never takes the focus by itself,** so after a game starts Space still rolls.
   - After Enter the focus stays in the field, to keep chatting. Esc or a click on the board gives it back.
   - The row's buttons (sender pawn, emoji, ➤) don't take the focus on a mouse click (`setRequestFocusEnabled(false)`). Tab still reaches them (rule 11).
   - After ➤ or an emoji, the focus goes back to the board, so the next Space rolls and doesn't press the same button again.
6. **The chat changes nothing in the game:**
   - no rule, model state, turn, timer or history;
   - nothing is saved: not in `Game.csv`, not in H2;
   - every game starts with an empty chat;
   - no network and no files.
7. **No chat while a dialog is open.** A question, a surprise or a confirmation covers the screen (`ModalOverlay`), as today.
8. **Every level and window size:** it works on Easy, Medium and Hard, with 2-4 players, from the minimum window (content 1010×603) up.
   - At that size the whole row is always visible. This is the lesson of the #176 review.
   - The piece chat keeps at least 60 px for bubbles while the status has one or two lines.
   - *Amended 14/12 after the branch review:* when the status needs three lines (a 6 with a piece at home), the piece chat may shrink to 35 px (measured). The row is never cut off; that anti-goal comes first.
   - *Added 15/12, Mohamed's condition on #178:* the newest bubble is never faded out at the top, so at 35 px it is still drawn whole. Older bubbles keep the top fade.
9. **Reduced motion (B9, when merged):** the floating emoji doesn't rise. It shows for 2 s and disappears.
10. **Instant mode (tests):** a reaction is posted to the chat and nothing floats.
11. **Accessibility:**
    - every control has an accessible name and a tooltip;
    - the row is reachable with Tab;
    - in the emoji popup, the arrow keys choose, Enter sends and Esc closes;
    - the focus ring follows the rest of the game (B9's ring, when merged).

## 4. Approaches considered

1. **Inside the piece chat (chosen).** One place for everything, no extra room, and B12 reuses the row.
   - Cost: small hooks in two of Mohamed's files and one line in Rakan's (section 5).
   - At the minimum window the bubble area shrinks from 111 px to about 70 px.
2. **A Chat button that opens a panel over the side of the screen.** Plenty of room, almost only my own files.
   - It covers part of the screen while open, needs one more click, and separates the players' messages from the pieces' talk.

**Dropped:** emojis only, with typed chat left for B12. It doesn't do what was asked.

## 5. Parts and owners

**New files (Shafeek):**

| Package | File | Job |
|---|---|---|
| Model | `Emoji` | the 8 emojis, each with an accessible name ("Laughing") |
| Model | `ChatMessage` | who (colour, name), when, and either a text or an `Emoji` |
| Model | `ChatLog` | validates and keeps the messages, rules 1-2, tells its listeners. The clock can be replaced in tests. No Swing (MVC). |
| Controller | `ChatController` | joins the row, the log and the views. Sets the default sender at each turn, from the `GameModel` turn events. |
| View | `ChatBar` | the row. It consumes Space and M while its field has focus (rule 4), so `GameBoardView`'s bindings stay as they are. |
| View | `EmojiPicker` | the popup with the 8 emojis |
| View.components | `EmojiIcons` | draws each emoji at any size with Java2D |
| View.components | `ReactionLayer` | a transparent layer over the board that draws the floating emojis. Its position is the centre of the sender's four `BoardComponent.castleSpot(piece)` points. Those are in cell units, converted to pixels by the new `toScreen` (below). |

**Hooks in teammates' files.** These are change requests, agreed with the owner before they're coded:

- **`PieceChatPanel` (Mohamed):**
  - a public way to add a player's message and a reaction;
  - painting of the filled player bubble and the emoji bubble;
  - the newest bubble is never faded out at the top (`TOP_FADE` stays for the older ones).

  The pieces' lines and their tests stay unchanged. Mohamed agreed to these hooks on #178 (15/12) and asked for the fade change there.
- **`GameBoardView` (Mohamed):** place the `ChatBar` under the piece chat in the chat card, and the `ReactionLayer` over the board. Placement only.
- **`BoardComponent` (Mohamed):** two public read-only methods, `toScreen(Point2D.Double cellPoint)` and `cellPixels()`.
  - The board's cell-to-pixel conversion (`px`, `py`, `cell`) is private today. Its only public pixel method, `screenPosition(Piece)`, gives where a piece is now, not its castle.
  - Nothing else in the board changes.
- **`GameController` (Rakan):** one line in `newGame`, which attaches the chat to the new model and view.

## 6. Tests (JUnit, Shafeek's)

At least 10, written before the code they test:
- **`ChatLog`:**
  - 80 characters;
  - trimming and control characters;
  - a blank message is refused;
  - one per second per sender, on a fake clock;
  - other senders are not limited;
  - listeners hear each message once.
- **`ChatController`:**
  - the sender follows the current player;
  - a chosen sender is kept until the next turn;
  - a new game starts empty.
- **`ChatBar`:**
  - Enter sends and clears;
  - Space and M typed in the field don't roll or mute;
  - Esc gives the focus back.
- **`EmojiIcons`:** the 8 drawings differ from each other and fit their box.
- **`ReactionLayer`:**
  - the emoji appears over the sender's castle;
  - at most 3 at once;
  - gone after 2 s;
  - nothing floats in instant mode.
- **Layout:** at 1010×603 the whole row is visible, and the piece chat keeps at least 60 px.
- **The real game:** a check with screenshots on Easy and Hard at 1024×640 and 1280×760, recorded in the PR.

## 7. Goals, non-goals, anti-goals

- **Goals:** reactions and messages in every game; the same look on every OS; a clean base for B12.
- **Non-goals:**
  - online play (B12);
  - saving or exporting the chat;
  - a word filter;
  - colour emoji typed from the OS keyboard. These show as the font can, with no promise;
  - sounds for messages;
  - chat inside dialogs.
- **Anti-goals.** These would make it a failure even if it works:
  - a broken JAR or a late release;
  - Space no longer rolling, or M muting while typing;
  - any game rule changed;
  - a teammate's file changed without their OK;
  - anything cut off at the minimum window.

## 8. Timeline

| Date | Step |
|---|---|
| 14/12 | This design. Change requests to Mohamed and Rakan (Studio meeting). |
| 15-16/12 | Code and tests; a PR into `iteration-3`, reviewers Mohamed (the chat panel's owner) and Rakan |
| 17/12 | Feature freeze. If B11 isn't approved and merged by then, it stays out of the submission. |

## 9. Calls made in the design (Shafeek to check)

1. **The floating emoji's place.** The emoji rises above the sender's **castle**, not above a piece. The castle is always there, it carries the player's name, and it doesn't move. A piece can be anywhere, or finished.
2. **The 8 emojis** and their accessible names.
3. **The limits:** 80 characters, one per second per sender, at most 3 emojis floating.
4. **The focus rules** (rule 5): Enter keeps the focus in the field; ➤, an emoji and Esc give it back to the board.
5. **Rule 4 is handled inside `ChatBar`,** so the hook in `GameBoardView` is placement only.

## 10. Left to the builder

- the exact drawings of the emojis;
- the look of the popup and the sender list;
- bubble padding;
- the animation curve within rule 9;
- names of private methods.

## 11. Ready for B12

- `ChatMessage` and `ChatLog` have no Swing, and `ChatLog` has one entry point for new messages. B12 can feed it messages from the network.
- Online, the sender pawn is fixed to the player at this computer.
