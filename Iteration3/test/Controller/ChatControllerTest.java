package Controller;

import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static Model.PlayerColor.YELLOW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Random;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Emoji;
import Model.FixedDice;
import Model.GameModel;
import Model.GameSettings;
import View.ChatBar;
import View.PieceChatPanel;
import View.PieceChatPanel.Line;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.ReactionLayer;

/** Bonus B11: the chat controller joins the row, the chat log, the piece chat and the floating reactions. */
class ChatControllerTest {

    private boolean instantBefore;
    private ChatBar bar;
    private PieceChatPanel chat;
    private ReactionLayer reactions;
    private GameModel model;

    @BeforeEach
    void setUp() {
        instantBefore = Animations.instant;
        Animations.instant = false;     // reactions float only outside instant mode
    }

    @AfterEach
    void tearDown() {
        Animations.instant = instantBefore;
    }

    /** A three-player Easy game whose Regular die shows the given values. */
    private ChatController attach(int... dice) {
        model = new GameModel(new GameSettings(Difficulty.EASY, List.of(
                new GameSettings.PlayerSetup("Ann", RED), new GameSettings.PlayerSetup("Ben", GREEN),
                new GameSettings.PlayerSetup("Cat", YELLOW))), new Random(1), new FixedDice(dice), () -> 0L);
        bar = new ChatBar();
        chat = new PieceChatPanel();
        chat.bind(model);
        BoardComponent board = new BoardComponent();
        board.setGame(model);
        reactions = new ReactionLayer(board);
        return ChatController.attach(model, bar, chat, reactions, board);
    }

    private JTextField field() {
        return (JTextField) find(bar, "chat.field");
    }

    private Line last() {
        return chat.lines().get(chat.lines().size() - 1);
    }

    @Test
    @DisplayName("B11: the sender follows the current player when the turn changes")
    void theSenderFollowsTheCurrentPlayer() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            attach(1);
            assertEquals(RED, bar.sender());
            model.roll();                       // a 1 with every piece at home: the turn passes
            assertEquals(GREEN, model.currentPlayer().color());
            assertEquals(GREEN, bar.sender());
        });
    }

    @Test
    @DisplayName("B11: a sender chosen by hand is kept until the next turn")
    void aChosenSenderIsKeptUntilTheNextTurn() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            attach(6, 1, 1);
            bar.setSender(YELLOW);
            model.roll();                       // a 6: Ann may bring a piece out, and keeps the turn
            assertEquals(RED, model.currentPlayer().color());
            assertEquals(YELLOW, bar.sender(), "a roll is not a new turn");
            model.move(model.legalMoves().keySet().iterator().next());
            model.roll();                       // the extra roll: a 1, then the move passes the turn
            if (!model.legalMoves().isEmpty()) {
                model.move(model.legalMoves().keySet().iterator().next());
            }
            assertEquals(GREEN, model.currentPlayer().color());
            assertEquals(GREEN, bar.sender(), "the new turn's player writes");
        });
    }

    @Test
    @DisplayName("B11: a message typed in the row appears in the piece chat as the sender's own bubble")
    void aMessageAppearsInThePieceChat() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            attach(1);
            field().setText("hi");
            field().postActionEvent();
            assertEquals(Line.Kind.PLAYER, last().kind());
            assertEquals("Ann: hi", last().toString());
        });
    }

    @Test
    @DisplayName("B11: a reaction appears in the piece chat and floats over the board")
    void aReactionAppearsInTheChatAndFloats() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ChatController controller = attach(1);
            assertTrue(controller.react(RED, Emoji.LAUGH));
            assertEquals(Line.Kind.REACTION, last().kind());
            assertEquals(Emoji.LAUGH, last().emoji());
            assertEquals(1, reactions.floating());
        });
    }

    @Test
    @DisplayName("B11 R2: a message refused by the rate limit changes nothing, and keeps its text")
    void aRefusedMessageChangesNothing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            attach(1);
            int before = chat.lines().size();
            field().setText("hi");
            field().postActionEvent();
            field().setText("again");
            field().postActionEvent();          // the same sender, well within a second
            assertEquals(before + 1, chat.lines().size());
            assertEquals("again", field().getText());
        });
    }

    @Test
    @DisplayName("B11 R5: a click on the board takes the focus back from the chat, so Space rolls again")
    void aClickOnTheBoardTakesTheFocusBack() throws Exception {
        int[] asked = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            attach(1);
            JPanel boardStandIn = new JPanel() {
                @Override
                public boolean requestFocusInWindow() {
                    asked[0]++;
                    return true;
                }
            };
            ChatController.attach(model, bar, chat, reactions, boardStandIn);
            boardStandIn.dispatchEvent(new MouseEvent(boardStandIn, MouseEvent.MOUSE_PRESSED, System.currentTimeMillis(),
                    0, 10, 10, 1, false, MouseEvent.BUTTON1));
            assertEquals(1, asked[0], "pressing the mouse on the board asks for the focus");
        });
    }

    @Test
    @DisplayName("B11 R6: every game starts with an empty chat")
    void aNewGameStartsWithAnEmptyChat() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ChatController first = attach(1);
            first.send(RED, "first game");
            assertEquals(1, first.log().messages().size());
            assertTrue(attach(1).log().messages().isEmpty());
        });
    }

    @Test
    @DisplayName("B11 R5: attaching the chat does not take the focus, so Space still rolls")
    void attachingDoesNotTakeTheFocus() throws Exception {
        JFrame[] frame = new JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            frame[0] = new JFrame();
            JPanel root = new JPanel();
            frame[0].setContentPane(root);
            attach(1);
            root.add(bar);
            frame[0].pack();
            frame[0].setVisible(true);
        });
        try {
            // Swing hands out the focus later, and only once the window is focused: wait for that, or skip.
            assumeTrue(focusSettles(frame[0]), "the window never got the keyboard focus (no window manager?)");
            SwingUtilities.invokeAndWait(() -> assertFalse(field().isFocusOwner(), "the chat took the focus"));
        } finally {
            SwingUtilities.invokeAndWait(() -> frame[0].dispose());
        }
    }

    /** Waits up to two seconds until the window is focused and something in it owns the focus. */
    static boolean focusSettles(java.awt.Window window) throws Exception {
        for (int i = 0; i < 100; i++) {
            boolean[] settled = new boolean[1];
            SwingUtilities.invokeAndWait(() -> settled[0] = window.isFocused() && window.getFocusOwner() != null);
            if (settled[0]) {
                Thread.sleep(100);                // let a late focus request (if any) arrive
                return true;
            }
            Thread.sleep(20);
        }
        return false;
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container k) {
                Component hit = find(k, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }
}
