package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.util.List;
import java.util.Random;

import javax.swing.JFrame;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.GameSettings;
import Model.PlayerColor;
import View.GameBoardView;
import View.components.Animations;

/** Bonus B11 through the real game controller: the chat is there in every game, and typing never rolls (R4, R5). */
class ChatInGameTest {

    private boolean instantBefore;
    private JFrame frame;
    private GameController controller;
    private GameBoardView view;

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: the board screen is shown in a window");
        instantBefore = Animations.instant;
        Animations.instant = true;
        SwingUtilities.invokeAndWait(() -> {
            controller = new GameController(null);
            view = controller.newGame(new GameSettings(Difficulty.EASY, List.of(
                    new GameSettings.PlayerSetup("Ann", PlayerColor.RED),
                    new GameSettings.PlayerSetup("Ben", PlayerColor.GREEN))), new Random(1));
            frame = new JFrame();
            frame.setContentPane(view);
            frame.setSize(1280, 760);
            frame.setVisible(true);
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        Animations.instant = instantBefore;
        if (frame != null) {
            SwingUtilities.invokeAndWait(() -> {
                controller.stop();
                frame.dispose();
            });
        }
    }

    private JTextField field() {
        return (JTextField) find(view, "chat.field");
    }

    @Test
    @DisplayName("B11 R5: a new game has the chat row, and Space on the board still rolls")
    void spaceStillRollsAfterAGameStarts() throws Exception {
        SwingUtilities.invokeAndWait(() -> assertNotNull(field(), "every game has the chat row"));
        // The focus is handed out later, once the window is focused: wait for it, or skip the focus check.
        if (ChatControllerTest.focusSettles(frame)) {
            SwingUtilities.invokeAndWait(() -> assertFalse(field().isFocusOwner(), "the chat took the focus by itself"));
        }
        SwingUtilities.invokeAndWait(() -> {
            press(view.board(), KeyEvent.VK_SPACE, ' ');
            assertNotNull(controller.model().lastRoll(), "Space rolls the dice");
        });
    }

    @Test
    @DisplayName("B11 R4: a space typed in the chat is typed, and does not roll the dice")
    void spaceTypedInTheChatDoesNotRoll() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            press(field(), KeyEvent.VK_SPACE, ' ');
            assertNull(controller.model().lastRoll(), "typing in the chat must not roll");
            assertEquals(" ", field().getText());
        });
    }

    /** Delivers a key to the component itself, as if it had the focus (a test window may have no focus owner). */
    private static void press(Component target, int code, char ch) {
        long now = System.currentTimeMillis();
        KeyboardFocusManager kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        kfm.redispatchEvent(target, new KeyEvent(target, KeyEvent.KEY_PRESSED, now, 0, code, ch));
        kfm.redispatchEvent(target, new KeyEvent(target, KeyEvent.KEY_TYPED, now, 0, KeyEvent.VK_UNDEFINED, ch));
        kfm.redispatchEvent(target, new KeyEvent(target, KeyEvent.KEY_RELEASED, now, 0, code, ch));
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
