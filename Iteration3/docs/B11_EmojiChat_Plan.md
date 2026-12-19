# B11 (bonus): emojis and player chat - Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** players react with 8 game-drawn emojis and send short messages in the piece chat. Reactions also float above the sender's castle on the board.

**Architecture:**
- **Model:** a Swing-free `ChatLog` validates and keeps `ChatMessage`s.
- **Controller:** a `ChatController`, attached once per game, joins the view's `ChatBar` row to the log and to two views:
  - the piece chat bubbles (`PieceChatPanel`);
  - a transparent `ReactionLayer` over the board.
- **Teammates' files:** only small hooks.

**Tech Stack:** Java 17 (`--release 17`), Swing/Java2D, JUnit 5 (console standalone 1.10.2). No new libraries.

**Spec:** `Iteration3/docs/B11_EmojiChat_Design.md`. Rule numbers below (R1-R11) are the design's section 3.

## Global Constraints

- **Build and tests:**
  - compile with `--release 17`, Swing only;
  - no network, no files, nothing saved (R6);
  - no new JARs in `lib/`.
- **MVC and documentation:**
  - `Model` classes import no `java.awt`, `javax.swing`, `View` or `Controller`;
  - Javadoc on every public class and method;
  - Swing code runs on the EDT, and tests use `SwingUtilities.invokeAndWait`.
- **Values (copy exactly):**

  | Value | Setting |
  |---|---|
  | message length | `MAX_LENGTH = 80` |
  | rate limit | `MIN_GAP_MILLIS = 1000` per sender |
  | floating emoji | `LIFE_MILLIS = 2000`, `MAX_FLOATING = 3`, `RISE_CELLS = 0.8`, `SIZE_CELLS = 1.5`, `MIN_SIZE_PX = 36` |
  | placeholder | `Type a message…` (U+2026) |
  | tooltip | `Writing as <name>` |
  | minimum content size | 1010×603; at it the piece chat keeps ≥ 60 px height |

- **The 8 emojis, in this order, with these labels:** `GRIN "Grinning"`, `THUMBS_UP "Thumbs up"`, `WOW "Wow"`, `LAUGH "Laughing"`, `SAD "Sad"`, `PARTY "Party"`, `SHARK "Shark"`, `HEART "Heart"`.
- **Component names:**
  - the row: `chat.bar`, `chat.sender`, `chat.field`, `chat.emoji`, `chat.send`;
  - picker items: `chat.emoji.<enum name lower-case>`;
  - sender items: `chat.sender.<colour lower-case>`;
  - the layer: `game.reactions`.
- **A player's text is never passed through `UiKit.ltr()`** (R3).
- **Teammates' files:**
  - Tasks 4, 5 and 7 change `PieceChatPanel`, `BoardComponent` and `GameBoardView` (Mohamed) and `GameController` (Rakan);
  - they may be pushed to the draft PR for the owner to review, but not merged without the owner's OK in the PR.
- **Commits:**
  - identity `shafeekseef81-svg`, with the `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>` trailer;
  - one commit per task, never on `iteration-3`.
- **Running tests** (Git Bash, from `Iteration3/`):
  - all tests: `./test.sh` (expected last lines: `N tests successful`, `0 tests failed`);
  - one class, after `./test.sh` has built once:
    ```
    T() { ./build.sh >/dev/null && javac --release 17 -encoding UTF-8 -d build/test-classes -cp "build/classes;lib/h2-2.5.252.jar;lib/junit-platform-console-standalone-1.10.2.jar" $(find test -name '*.java') && java -jar lib/junit-platform-console-standalone-1.10.2.jar execute --class-path "build/classes;build/test-classes;lib/h2-2.5.252.jar" --select-class "$1" --disable-banner; }
    ```
    Use it as `T Model.ChatLogTest`.

## Review Focus

1. **Hebrew or mixed text** (`"שלום world 123"`):
   - the bubble keeps the exact text, with no U+200E;
   - painting doesn't throw.

   Test in Task 4.
2. **One 80-character word with no spaces** (a pasted link):
   - the bubble breaks it inside its width and doesn't run past the panel.

   Test in Task 4.
3. **Pasting 200 characters with line breaks into the field:**
   - the field holds at most 80 characters, with no line breaks.

   Test in Task 3.
4. **The window resized while an emoji floats:**
   - the emoji follows the castle, because its position is computed on every paint, never cached in pixels.

   Test in Task 5.
5. **A message refused by the rate limit:**
   - the field keeps the typed text;
   - the focus doesn't move;
   - nothing is added to the chat.

   Test in Task 6.

---

### Task 1: Model - `Emoji`, `ChatMessage`, `ChatLog`

**Files:**
- Create: `Iteration3/src/Model/Emoji.java`, `Iteration3/src/Model/ChatMessage.java`, `Iteration3/src/Model/ChatLog.java`
- Test: `Iteration3/test/Model/ChatLogTest.java`

**Interfaces:**
- Consumes: `Model.PlayerColor`.
- Produces:
  - `public enum Emoji { GRIN, THUMBS_UP, WOW, LAUGH, SAD, PARTY, SHARK, HEART; public String label() }`
  - `public record ChatMessage(PlayerColor color, String sender, long timeMillis, String text, Emoji emoji)`:
    - exactly one of `text` and `emoji` is non-null; the constructor throws `IllegalArgumentException` otherwise;
    - `public boolean isReaction()` is true when `emoji != null`.
  - `public final class ChatLog`:
    - `public static final int MAX_LENGTH = 80;` and `public static final long MIN_GAP_MILLIS = 1000;`
    - `public ChatLog()` uses `System::currentTimeMillis`; `ChatLog(LongSupplier clock)` is package-private, for tests;
    - `public Optional<ChatMessage> postText(PlayerColor color, String sender, String raw)` returns empty if the cleaned text is blank or the sender is rate-limited;
    - `public Optional<ChatMessage> postReaction(PlayerColor color, String sender, Emoji emoji)` returns empty if rate-limited;
    - `public List<ChatMessage> messages()` is an unmodifiable list, oldest first;
    - `public void addListener(Consumer<ChatMessage> listener)`;
    - `public static String clean(String raw)` (R1):
      - every char `< 0x20` or `== 0x7F` becomes a space;
      - the result is trimmed, then cut to `MAX_LENGTH` chars, then trimmed again.

- [ ] **Step 1: Write the failing tests.** Fake clock: `long[] now = {10_000}; ChatLog log = new ChatLog(() -> now[0]);`

```java
@Test void cleanTrimsAndReplacesControlCharacters() {
    assertEquals("a b", ChatLog.clean("  a\nb \t"));
    assertEquals("x".repeat(80), ChatLog.clean("x".repeat(200)));
}
@Test void aBlankMessageIsNotSent() {
    assertTrue(log.postText(RED, "Ann", " \n\t ").isEmpty());
    assertTrue(log.messages().isEmpty());
}
@Test void oneMessageASecondPerSender() {
    assertTrue(log.postText(RED, "Ann", "hi").isPresent());
    now[0] += 999;  assertTrue(log.postText(RED, "Ann", "again").isEmpty());
    assertTrue(log.postReaction(RED, "Ann", Emoji.LAUGH).isEmpty(), "a reaction counts too");
    now[0] += 1;    assertTrue(log.postText(RED, "Ann", "again").isPresent());
}
@Test void otherSendersAreNotLimited() {
    log.postText(RED, "Ann", "hi");
    assertTrue(log.postText(GREEN, "Ben", "hi").isPresent());
}
@Test void listenersHearEachAcceptedMessageOnce() {
    // listener collects into a list; post "a" (RED), "b" (RED, refused), "c" (GREEN) -> list == the 2 accepted, in order
}
@Test void aMessageHoldsTextOrEmojiNeverBoth() {
    assertThrows(IllegalArgumentException.class, () -> new ChatMessage(RED, "Ann", 0, "x", Emoji.SAD));
    assertThrows(IllegalArgumentException.class, () -> new ChatMessage(RED, "Ann", 0, null, null));
}
@Test void eightEmojisInOrderWithLabels() {
    assertEquals(List.of("Grinning", "Thumbs up", "Wow", "Laughing", "Sad", "Party", "Shark", "Heart"),
            Arrays.stream(Emoji.values()).map(Emoji::label).toList());
}
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T Model.ChatLogTest`. Expected: compile error, `cannot find symbol ... ChatLog`.
- [ ] **Step 3: Implement the three classes** with the signatures above. The rate limit is a `Map<PlayerColor, Long>` of the last accepted time per sender.
- [ ] **Step 4: Run them to make sure they pass.** Run `T Model.ChatLogTest`. Expected: 7 tests successful.
- [ ] **Step 5: Commit:** `B11: chat model - Emoji, ChatMessage, ChatLog (80 chars, one per second per sender)`.

### Task 2: `EmojiIcons` - the 8 emojis in Java2D

**Files:**
- Create: `Iteration3/src/View/components/EmojiIcons.java`
- Test: `Iteration3/test/View/components/EmojiIconsTest.java`

**Interfaces:**
- Consumes: `Model.Emoji`.
- Produces:
  - `public static void paint(Graphics2D g, Emoji e, double x, double y, double size)` draws the emoji inside the square (x, y, size, size);
  - `public static Icon icon(Emoji e, int size)`.

- [ ] **Step 1: Write the failing tests:**

```java
@Test void everyEmojiFitsItsBox() {
    // each emoji painted at 40 px at (20,20) on an 80x80 transparent image:
    // every pixel with alpha > 0 lies inside [20,60) x [20,60), and at least 30 % of the box is painted
}
@Test void theEightDrawingsDifferFromEachOther() {
    // each painted at 40 px; for every pair, more than 8 % of the 1600 pixels differ by > 60 in some channel
}
@Test void theIconHasItsSize() { assertEquals(24, EmojiIcons.icon(Emoji.HEART, 24).getIconWidth()); }
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T View.components.EmojiIconsTest`. Expected: compile error.
- [ ] **Step 3: Implement.**
  - The faces (GRIN, WOW, LAUGH, SAD) are a yellow circle `0xFFC83D` with a dark `0x5A3A00` outline and different eyes and mouths. LAUGH has two blue tears.
  - THUMBS_UP is a rounded fist with a raised thumb, PARTY is a cone with confetti, SHARK is a blue fin over a wave, HEART is a red heart.
  - Antialiased (`Theme.antialias`), on a design grid of 100 scaled by `size / 100`, like `Icons.paint`.
- [ ] **Step 4: Run them to make sure they pass.** Expected: 3 tests successful. Also look at a picture: paint all 8 at 64 px to a scratch PNG and check by eye that each reads as its emoji.
- [ ] **Step 5: Commit:** `B11: EmojiIcons - the 8 emojis drawn with Java2D, the same on every OS`.

### Task 3: `ChatBar` and `EmojiPicker` - the row

**Files:**
- Create: `Iteration3/src/View/ChatBar.java`, `Iteration3/src/View/EmojiPicker.java`
- Test: `Iteration3/test/View/ChatBarTest.java`

**Interfaces:**
- Consumes: `EmojiIcons.icon`, `BoardComponent.pawnIcon(PlayerColor, int)`, `Model.Player`, `Model.Emoji`.
- Produces:
  - `public class ChatBar extends JPanel`, named `chat.bar`, with:
    - `public interface Listener { boolean send(PlayerColor sender, String text); boolean react(PlayerColor sender, Emoji emoji); }`. It returns true if accepted.
    - `public void setListener(Listener l)`;
    - `public void setPlayers(List<Player> players)`;
    - `public void setSender(PlayerColor color)` and `public PlayerColor sender()`;
    - `public void setFocusTarget(Component c)`, where Esc, ➤ and an emoji return the focus;
    - `JTextField field()`, package-private, for tests.
  - `final class EmojiPicker extends JPopupMenu`, package-private:
    - `EmojiPicker(Consumer<Emoji> onPick)`;
    - 8 items named `chat.emoji.<name>`, each with its icon at 28 px and its label as tooltip and accessible name.

- [ ] **Step 1: Write the failing tests.** Build a bar with players Ann (RED) and Ben (GREEN) on the EDT. The listener records calls and returns `true` unless told otherwise.

```java
@Test void enterSendsAndClears() {
    // field "  hi  ", fire the field's action -> send(RED, "  hi  ") called once (the log cleans); field text ""
}
@Test void blankEnterSendsNothing() { /* field "   " -> no send call */ }
@Test void aRefusedMessageKeepsItsText() { /* listener returns false -> field still "hi" */ }      // Review Focus 5
@Test void theFieldHoldsAtMostEightyCharactersWithoutLineBreaks() {                                  // Review Focus 3
    // field.replaceSelection("a\nb".repeat(70)) -> no '\n' in the text, length() == 80
}
@Test void spaceAndMTypedInTheFieldDoNotReachWindowShortcuts() {                                      // R4
    // a root JPanel holding the bar; root.getInputMap(WHEN_IN_FOCUSED_WINDOW) binds SPACE and M to counting
    // actions; the root in a shown JFrame; field focused; dispatch KEY_PRESSED SPACE and M to the field
    // -> both counters stay 0
}
@Test void escReturnsTheFocusToTheTarget() { /* KEY_PRESSED ESC on the focused field -> the target is the focus owner */ }
@Test void theButtonsDoNotTakeTheFocusOnAClick() {                                                    // R5
    // chat.sender, chat.emoji, chat.send: isRequestFocusEnabled() == false and isFocusable() == true
}
@Test void theSenderPawnShowsWhoWrites() { /* setSender(GREEN) -> sender()==GREEN; chat.sender tooltip "Writing as Ben" */ }
@Test void pickingAnEmojiReactsAsTheSender() { /* picker item chat.emoji.laugh doClick -> react(RED, LAUGH) */ }
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T View.ChatBarTest`. Expected: compile error.
- [ ] **Step 3: Implement.** The layout is `BorderLayout`: WEST sender, CENTER field, EAST a panel with the emoji and send buttons. Height 34 px.
  - **The field:**
    - a `JTextField` with a `DocumentFilter` that turns `\r`, `\n` and `\t` into spaces and caps the length at 80;
    - placeholder `Type a message…`, painted while it's empty and has no focus;
    - its `WHEN_FOCUSED` input map binds `pressed SPACE` and `pressed M` to an enabled no-op `AbstractAction`, which consumes the press while the KEY_TYPED still types;
    - `ESCAPE` goes to the focus target.
  - **Enter:** call `send` and clear the field only if it returns true. The focus stays in the field (R5).
  - **The buttons:**
    - `setRequestFocusEnabled(false)`, so a mouse click doesn't take the focus; they stay focusable for Tab;
    - after ➤ or an emoji, call `focusTarget.requestFocusInWindow()`;
    - accessible names and tooltips: `Send message`, `Emoji`, `Writing as <name>`.
  - **The sender button** opens a `JPopupMenu` with one item per player (pawn icon and name), named `chat.sender.<colour>`.
- [ ] **Step 4: Run them to make sure they pass.** Expected: 9 tests successful.
- [ ] **Step 5: Commit:** `B11: ChatBar row and EmojiPicker (typing never rolls or mutes; 80 chars; focus rules)`.

### Task 4: `PieceChatPanel` hook - player and reaction bubbles *(Mohamed's file: OK needed before merge)*

**Files:**
- Modify: `Iteration3/src/View/PieceChatPanel.java` (`Line` l. 43, `add` l. 269, `paintComponent` l. 295)
- Test: `Iteration3/test/View/PieceChatPanelPlayerLinesTest.java`, a new file. Mohamed's `PieceChatPanelTest` is not edited.

**Interfaces:**
- Consumes: `Model.Emoji`, `EmojiIcons.paint`.
- Produces:
  - `public record Line(PlayerColor color, String speaker, String text, Kind kind, Emoji emoji)`, with `public enum Kind { PIECE, PLAYER, REACTION }`;
    - a public constructor `Line(PlayerColor, String, String)` makes a `PIECE` with a null emoji;
    - `toString()` stays `speaker + ": " + text`;
  - `public void addPlayerMessage(PlayerColor color, String name, String text)` adds a `PLAYER` line;
  - `public void addReaction(PlayerColor color, String name, Emoji emoji)` adds a `REACTION` line whose `text` is `emoji.label()`;
  - `static List<String> wrapHard(String text, FontMetrics fm, int width)`, package-private: like `wrap`, but it also breaks a word wider than `width`.

- [ ] **Step 1: Write the failing tests:**

```java
@Test void aPlayerMessageIsItsOwnKindOfLine() {
    chat.bind(game); chat.addPlayerMessage(RED, "Ann", "nice");
    Line last = chat.lines().get(chat.lines().size() - 1);
    assertEquals(Line.Kind.PLAYER, last.kind()); assertEquals("Ann: nice", last.toString());
}
@Test void aReactionLineCarriesItsEmoji() { /* addReaction(GREEN,"Ben",Emoji.PARTY) -> kind REACTION, emoji PARTY, text "Party" */ }
@Test void thePiecesLinesAreUnchanged() { /* after bind: first line kind PIECE, text "Good luck, everyone! I'll roll first." */ }
@Test void hebrewTextIsKeptExactly() {                                                                // Review Focus 1
    chat.addPlayerMessage(RED, "Ann", "שלום world 123");
    assertEquals("שלום world 123", last.text());   // no U+200E
    paint(chat, 304, 111);                          // no exception
}
@Test void aLongWordBreaksInsideTheBubble() {                                                         // Review Focus 2
    // rows = PieceChatPanel.wrapHard("x".repeat(80), fm, 200): every row has fm.stringWidth(row) <= 200, and
    // String.join("", rows) equals the input
}
@Test void aPlayerBubbleIsFilledWithThePlayersColour() {
    // paint at 304 x 111 after addPlayerMessage(GREEN, ...): the pixel at the newest bubble's centre is within
    // 40 per channel of Theme.player(GREEN)
}
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T View.PieceChatPanelPlayerLinesTest`. Expected: compile error, `cannot find symbol: method addPlayerMessage`.
- [ ] **Step 3: Implement.**
  - `add(...)` takes a `Line`, and the old three-argument call builds a `PIECE` line.
  - In `paintComponent`:
    - `PIECE` lines are exactly as today;
    - for `PLAYER`, the text is wrapped with `wrapHard`, with **no** `UiKit.ltr`. The bubble is filled with `Theme.player(color)`, the text is `Theme.textOn(color)`, and there is no side stripe;
    - for `REACTION`, the bubble is `Theme.player(color)` at 30 % alpha over white, with `EmojiIcons.paint` at 34 px under the name. Its height is the name row plus 38 px.
- [ ] **Step 4: Run these tests and `T View.PieceChatPanelTest`.** Expected: all successful, Mohamed's tests unchanged.
- [ ] **Step 5: Commit:** `B11: piece chat shows players' messages and reactions (hook in PieceChatPanel, for Mohamed's review)`.

### Task 5: `ReactionLayer` and the `BoardComponent` hook *(`BoardComponent` is Mohamed's: OK needed before merge)*

**Files:**
- Create: `Iteration3/src/View/components/ReactionLayer.java`
- Modify: `Iteration3/src/View/components/BoardComponent.java`, after `screenPosition` (l. 975)
- Test: `Iteration3/test/View/components/ReactionLayerTest.java`

**Interfaces:**
- Consumes:
  - `BoardComponent.castleSpot(Piece)` (cell units), `Model.GameModel.playerOf(PlayerColor)`;
  - `Animations.instant` and, once #176 is merged, `Animations.reducedMotion`.
- Produces:
  - in `BoardComponent`:
    - `public Point2D.Double toScreen(Point2D.Double cellPoint)` returns `(px(x), py(y))` after `layoutBoard()`;
    - `public double cellPixels()` returns `cell` after `layoutBoard()`;
  - `public final class ReactionLayer extends JComponent`, named `game.reactions`:
    - `public ReactionLayer(BoardComponent board)`; a package-private `ReactionLayer(BoardComponent board, LongSupplier clock)`;
    - `public void setGame(GameModel game)`;
    - `public void show(PlayerColor color, Emoji emoji)`;
    - `int floating()` and `Point2D.Double anchor(PlayerColor color)` are package-private.
    - The constants are in Global Constraints.

- [ ] **Step 1: Write the failing tests.** A `GameModel` on Easy with RED and GREEN; `board.setGame(game)`, `layer.setGame(game)`, both 600×600. Fake clock `now[0]`.

```java
@Test void theEmojiSitsOverTheSendersCastle() {
    // anchor(RED) equals the mean of board.toScreen(board.castleSpot(p)) over RED's 4 pieces, within 0.5 px
}
@Test void atMostThreeFloat() { /* show 4 times -> floating() == 3 */ }
@Test void goneAfterTwoSeconds() { /* show; now += 1999 -> floating()==1; now += 1 -> floating()==0 (expired on query) */ }
@Test void nothingFloatsInInstantMode() { /* Animations.instant = true; show -> floating()==0; reset in @AfterEach */ }
@Test void itFollowsTheCastleWhenTheBoardIsResized() {                                               // Review Focus 4
    // anchor at 600x600; board.setSize(900,900); anchor == the mean of toScreen(castleSpot) at the new size
}
@Test void clicksPassThroughToTheBoard() { assertFalse(layer.contains(300, 300)); }
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T View.components.ReactionLayerTest`. Expected: compile error.
- [ ] **Step 3: Implement.**
  - **`BoardComponent`:** the two read-only methods above, and nothing else.
  - **`ReactionLayer`:**
    - non-opaque, and `contains(x, y)` returns false;
    - it keeps `(color, emoji, startMillis)`, at most 3, dropping the oldest;
    - a 30 ms Swing `Timer` repaints while any is alive and stops when none is;
    - **in paint:** age `a = (now - start) / 2000`; size `max(36, 1.5 * cellPixels())`; centre `anchor(color)` raised by `0.8 * cellPixels() * Animations.easeOut(a)`; alpha `1 - a²`;
    - **with `Animations.reducedMotion`** (after #176 is merged): no rise, alpha 1, and gone at 2 s (R9).
- [ ] **Step 4: Run them to make sure they pass.** Expected: 6 tests successful. `T View.components.BoardComponentRenderTest` is still successful.
- [ ] **Step 5: Commit:** `B11: ReactionLayer - emojis rise over the sender's castle; BoardComponent.toScreen/cellPixels (for Mohamed's review)`.

### Task 6: `ChatController` - joining the row, the log and the views

**Files:**
- Create: `Iteration3/src/Controller/ChatController.java`
- Test: `Iteration3/test/Controller/ChatControllerTest.java`

**Interfaces:**
- Consumes:
  - the `ChatLog` methods (Task 1) and the `ChatBar` methods and its `Listener` (Task 3);
  - `PieceChatPanel.addPlayerMessage` and `addReaction` (Task 4), and `ReactionLayer.setGame` and `show` (Task 5);
  - `GameModel.addListener`, `currentPlayer()`, `playerOf()` and `players()`, and `GameEvent.Type.TURN_CHANGED`.
- Produces:
  - `public final class ChatController` with:
    - `public static ChatController attach(GameModel model, ChatBar bar, PieceChatPanel chat, ReactionLayer reactions, Component focusTarget)`;
    - `public static ChatController attach(GameModel model, GameBoardView view)`, which delegates with `view.chatBar()`, `view.chat()`, `view.reactions()` and `view.board()`;
    - `ChatLog log()`, package-private.
  - On attach it sets:
    - the bar's players;
    - the sender = the current player;
    - the focus target;
    - `reactions.setGame(model)`;
    - the bar's listener: send goes to `log.postText`, react goes to `log.postReaction`, and each returns `isPresent()`.
  - A log listener calls `chat.addPlayerMessage` or `chat.addReaction` and `reactions.show`.
  - A model listener on `TURN_CHANGED` resets the sender to `currentPlayer()`. Attaching never gives the field the focus (R5).

- [ ] **Step 1: Write the failing tests.** Use the 5-argument `attach` with real components and a seeded game, as in `GameControllerTest`.

```java
@Test void theSenderFollowsTheCurrentPlayer() { /* play until a TURN_CHANGED event -> bar.sender()==model.currentPlayer().color() */ }
@Test void aChosenSenderIsKeptUntilTheNextTurn() { /* bar.setSender(GREEN) in RED's turn; a ROLLED event -> GREEN; TURN_CHANGED -> current */ }
@Test void aMessageAppearsInThePieceChat() { /* field "hi" + Enter -> chat.lines() last is PLAYER "Ann: hi" */ }
@Test void aReactionAppearsInTheChatAndFloats() { /* picker LAUGH -> last line REACTION; reactions.floating()==1 */ }
@Test void aRefusedMessageChangesNothing() {                                                         // Review Focus 5
    // "hi" + Enter, then at once "again" + Enter (same sender): one PLAYER line; field keeps "again"; field still focus owner
}
@Test void aNewGameStartsWithAnEmptyChat() { /* attach to a second model and new components -> log().messages().isEmpty() */ }
@Test void attachingDoesNotTakeTheFocus() { /* in a shown JFrame: bar.field().isFocusOwner() == false after attach */ }
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T Controller.ChatControllerTest`. Expected: compile error.
- [ ] **Step 3: Implement** with the signatures above. Sender names come from `model.playerOf(color).name()`.
- [ ] **Step 4: Run them to make sure they pass.** Expected: 7 tests successful.
- [ ] **Step 5: Commit:** `B11: ChatController joins the row, the log, the piece chat and the reactions`.

### Task 7: Wiring into the game *(`GameBoardView` is Mohamed's, `GameController` is Rakan's: OK needed before merge)*

**Files:**
- Modify:
  - `Iteration3/src/View/GameBoardView.java`: fields near l. 83; the board at l. 91; the chat card at l. 220-224; getters near l. 435;
  - `Iteration3/src/Controller/GameController.java`: after `view.bind(model);` at l. 81.
- Test: `Iteration3/test/View/ChatLayoutTest.java` and `Iteration3/test/Controller/ChatInGameTest.java`.

**Interfaces:**
- Consumes: Tasks 3, 5 and 6.
- Produces:
  - `public ChatBar chatBar()` and `public ReactionLayer reactions()` on `GameBoardView`;
  - `ChatController.attach(model, view)` called in `newGame`.

- [ ] **Step 1: Write the failing tests:**

```java
// ChatLayoutTest - the lesson of #176 (R8)
@Test void theRowIsWhollyVisibleAtTheMinimumWindow() {
    // Easy and Hard, 4 players: view.bind(game); view.setSize(1010, 603); lay out every container;
    // chat.bar: computeVisibleRect equals its full size; chat.field width >= 120; game.chat height >= 60
}
@Test void theLayerCoversTheBoard() { /* game.reactions bounds == the board's bounds after layout */ }
// ChatInGameTest - through the real controller
@Test void spaceStillRollsAfterAGameStarts() { /* GameController.newGame(settings, new Random(1)) in a shown JFrame: chat.field not focus owner */ }
@Test void spaceTypedInTheChatDoesNotRoll() {                                                         // R4 end to end
    // field focused; dispatch KEY_PRESSED, KEY_TYPED, KEY_RELEASED SPACE to the field -> model.lastRoll() == null; field text " "
}
```

- [ ] **Step 2: Run them to make sure they fail.** Run `T View.ChatLayoutTest`. Expected: compile error, `cannot find symbol: method chatBar()`.
- [ ] **Step 3: Implement.**
  - **`GameBoardView`:**
    - fields `chatBar = new ChatBar()` and `reactions = new ReactionLayer(board)`;
    - replace `add(board, BorderLayout.CENTER)` with a non-opaque `JPanel` using `OverlayLayout`, holding `reactions` first (on top) and then `board`;
    - `chatCard.add(chatBar, BorderLayout.SOUTH)`;
    - the two getters.
  - **`GameController.newGame`:** one line after `view.bind(model);`: `ChatController.attach(model, view);`.
- [ ] **Step 4: Run them, then everything.** Run `T View.ChatLayoutTest` and `T Controller.ChatInGameTest`, then `./test.sh`. Expected: all tests successful, 0 failed (the `iteration-3` count plus about 40).
- [ ] **Step 5: Check the real game.** Run the game (`run.bat`, or the scratch driver used in the #176 review) on Easy and Hard, at 1024×640 and 1280×760:
  - send a Hebrew message, an English one and two reactions;
  - type a space and an "m" in the field (no roll, no mute);
  - after ➤, Space rolls.

  Save screenshots for the PR.
- [ ] **Step 6: Commit:** `B11: chat row under the piece chat, reactions over the board, attached in newGame (hooks for Mohamed's and Rakan's review)`.

### Task 8: Hand-over

- [ ] **Step 1:** update the design's status line to "implemented", with the commit list.
- [ ] **Step 2:** run `./test.sh` once more, and push `feature/shafeek/B11-emoji-chat`.
  - The draft PR becomes "ready for review" only after Mohamed and Rakan agree to their hooks.
  - Put the screenshots in the PR body.
- [ ] **Step 3:** commit the design status change: `B11: design status - implemented`.
