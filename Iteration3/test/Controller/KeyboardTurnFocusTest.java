package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.MenuSelectionManager;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Model.Difficulty;
import Model.GameSettings;
import Model.HistoryStore;
import Model.PlayerColor;
import View.GameBoardView;
import View.components.Animations;
import View.components.ModalOverlay;

/**
 * RC4: Space rolls the dice turn after turn. While the dice roll, the Roll button is disabled; Swing then used to
 * move the keyboard focus to "Writing as" in the chat row, and the next Space opened the list of senders. The keys
 * go to whatever has the focus, never to a control the test picked, and the animations run as in the game.
 *
 * <p>The focus only exists in a window the system has focused, so these tests are skipped where that is not
 * possible. Owner: Mohamed Zereny; the defect was found by Shafeek's RC3 check.
 */
class KeyboardTurnFocusTest {

    @TempDir
    Path temp;
    private NavigationController nav;
    private GameBoardView view;

    @BeforeEach
    void startAGame() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: a JFrame");
        Animations.instant = false;
        onEdt(() -> {
            nav = IsolatedNavigation.create();
            nav.setExitHandler(() -> { });
            nav.game().useHistory(new HistoryStore(temp.resolve("Game.csv")));
            nav.frame().setSize(1024, 640);
            nav.frame().setVisible(true);
            nav.frame().toFront();
            nav.startGame(new GameSettings(Difficulty.MEDIUM, List.of(
                    new GameSettings.PlayerSetup("Ann", PlayerColor.RED),
                    new GameSettings.PlayerSetup("Ben", PlayerColor.GREEN))), 7L);
            view = find(nav.frame().getContentPane(), GameBoardView.class);
        });
        assumeTrue(becomes(() -> owner() == view.rollButton()), "the system did not give the window the focus");
    }

    @AfterEach
    void close() throws Exception {
        if (nav != null) {
            onEdt(() -> {
                MenuSelectionManager.defaultManager().clearSelectedPath();
                nav.game().stop();
                ModalOverlay.closeAll();
                nav.frame().dispose();
            });
        }
    }

    @Test
    @DisplayName("Space rolls on every turn, also after a move, without touching the mouse")
    void spaceRollsTurnAfterTurn() throws Exception {
        int rolls = 0;
        long deadline = System.currentTimeMillis() + 60_000;
        while (rolls < 5) {
            assertTrue(System.currentTimeMillis() < deadline, rolls + " rolls in time");
            assertNull(call(ModalOverlay::top), "this match has no card in its first rolls");
            if (call(() -> !view.board().targets().isEmpty())) {
                int number = call(() -> view.board().targets().keySet().iterator().next().index());
                press(KeyEvent.VK_1 + number);
                assertTrue(becomes(() -> view.board().targets().isEmpty()), "the number key moves the piece");
            } else if (call(() -> view.rollButton().isEnabled())) {
                rollWithSpace("roll " + (rolls + 1));
                rolls++;
            }
            Thread.sleep(20);
        }
    }

    @Test
    @DisplayName("After a card over the board closes, the next Space rolls")
    void spaceRollsAfterACard() throws Exception {
        onEdt(() -> view.setControls(false, true));
        settle();
        JButton inside = new JButton("Continue");
        ModalOverlay card = call(() -> {
            JPanel panel = new JPanel();
            panel.add(inside);
            return ModalOverlay.show(nav.frame().getLayeredPane(), panel);
        });
        assertTrue(becomes(() -> owner() == inside), "the card has the focus");
        onEdt(() -> {
            card.close();
            view.setControls(true, true);
        });
        rollWithSpace("after the card");
    }

    @Test
    @DisplayName("B13: after the pause menu closes, the next Space rolls")
    void spaceRollsAfterThePauseMenu() throws Exception {
        press(KeyEvent.VK_ESCAPE);
        assertTrue(becomes(() -> nav.game().isPaused()), "Esc pauses");
        settle();
        press(KeyEvent.VK_ESCAPE);
        assertTrue(becomes(() -> !nav.game().isPaused()), "Esc resumes");
        rollWithSpace("after the pause");
    }

    private void rollWithSpace(String when) throws Exception {
        settle();
        press(KeyEvent.VK_SPACE);
        assertNull(call(KeyboardTurnFocusTest::openPopup), when + ": the list of senders opened");
        assertTrue(becomes(() -> !view.rollButton().isEnabled()), when + ": Space did not roll; the focus is on "
                + call(KeyboardTurnFocusTest::owner));
    }

    @Test
    @DisplayName("While the dice roll a second Space does nothing, and Roll Dice has the focus again for the next turn")
    void theFocusWaitsOnTheBoard() throws Exception {
        press(KeyEvent.VK_SPACE);
        assertTrue(becomes(() -> owner() == view.board()), "focus is on " + call(KeyboardTurnFocusTest::owner));
        press(KeyEvent.VK_SPACE);
        settle();
        assertNull(call(KeyboardTurnFocusTest::openPopup));
        onEdt(() -> view.setControls(true, true));
        assertTrue(becomes(() -> owner() == view.rollButton()), "focus is on " + call(KeyboardTurnFocusTest::owner));
    }

    @Test
    @DisplayName("B11: a player who is writing keeps the focus when the turn changes")
    void writingIsNotInterrupted() throws Exception {
        Component field = call(() -> named(nav.frame().getContentPane(), "chat.field"));
        onEdt(field::requestFocusInWindow);
        assertTrue(becomes(() -> owner() == field));
        onEdt(() -> view.setControls(false, true));
        settle();
        onEdt(() -> view.setControls(true, true));
        settle();
        assertEquals(field, call(KeyboardTurnFocusTest::owner));
    }

    // ------------------------------------------------------------------ helpers

    private static Component owner() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    }

    /** Lets the focus changes that are already on their way arrive. */
    private static void settle() throws Exception {
        for (int i = 0; i < 3; i++) {
            Thread.sleep(40);
            onEdt(() -> { });
        }
    }

    /** One key press as the system sends it: to the focus owner, whatever it is. */
    private void press(int key) throws Exception {
        assumeTrue(call(() -> nav.frame().isFocused()), "another program took the window's focus");
        onEdt(() -> {
            Component to = owner() != null ? owner() : nav.frame();
            long now = System.currentTimeMillis();
            char typed = key == KeyEvent.VK_SPACE ? ' ' : (char) key;
            to.dispatchEvent(new KeyEvent(to, KeyEvent.KEY_PRESSED, now, 0, key, typed));
            to.dispatchEvent(new KeyEvent(to, KeyEvent.KEY_TYPED, now, 0, KeyEvent.VK_UNDEFINED, typed));
            to.dispatchEvent(new KeyEvent(to, KeyEvent.KEY_RELEASED, now, 0, key, typed));
        });
    }

    private static Object openPopup() {
        for (var part : MenuSelectionManager.defaultManager().getSelectedPath()) {
            if (part instanceof JPopupMenu menu) {
                return menu.getName();
            }
        }
        return null;
    }

    private static boolean becomes(BooleanSupplier wanted) throws Exception {
        long end = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < end) {
            if (call(wanted::getAsBoolean)) {
                return true;
            }
            Thread.sleep(15);
        }
        return false;
    }

    private static Component named(Component root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                Component hit = named(child, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static <T> T find(Component root, Class<T> type) {
        if (type.isInstance(root)) {
            return type.cast(root);
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                T hit = find(child, type);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static <T> T call(Supplier<T> body) throws Exception {
        AtomicReference<T> out = new AtomicReference<>();
        onEdt(() -> out.set(body.get()));
        return out.get();
    }

    private static void onEdt(Runnable body) throws Exception {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }
}
