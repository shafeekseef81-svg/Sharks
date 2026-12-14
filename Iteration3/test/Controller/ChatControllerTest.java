package Controller;

import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static Model.PlayerColor.YELLOW;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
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
        SwingUtilities.invokeAndWait(() -> {
            attach(1);
            JFrame frame = new JFrame();
            JPanel root = new JPanel();
            root.add(bar);
            frame.setContentPane(root);
            frame.pack();
            frame.setVisible(true);
            try {
                assertFalse(field().isFocusOwner());
            } finally {
                frame.dispose();
            }
        });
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
