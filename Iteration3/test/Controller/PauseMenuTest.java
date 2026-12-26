package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.event.KeyEvent;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Model.Difficulty;
import Model.GameEvent;
import Model.GameModel;
import Model.GameSettings;
import Model.HistoryStore;
import Model.PlayerColor;
import View.ConfirmDialog;
import View.PauseMenu;
import View.components.Animations;
import View.components.ModalOverlay;
import View.components.Sfx;
import View.components.ToggleChip;

/**
 * Bonus B13, the pause menu: Esc or the pause button stops the game and its clock, Resume and Esc go on, the
 * rules can be read over the paused game, leaving still asks first and saves nothing, and a pause asked for
 * during a move waits for the move to end.
 *
 * <p>The window is never shown; every step runs on the event thread. Owner: Rakan Ziyan.
 */
class PauseMenuTest {

    @TempDir
    Path temp;

    private NavigationController nav;
    private HistoryStore history;
    private boolean mutedBefore;

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: NavigationController owns a JFrame");
        Animations.instant = true;
        mutedBefore = Sfx.isMuted();
        onEdt(() -> {
            nav = IsolatedNavigation.create();
            nav.setExitHandler(() -> { });
            history = new HistoryStore(temp.resolve("data").resolve("Game.csv"));
            nav.game().useHistory(history);
            nav.startGame(twoPlayers(), new Random(3));
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (nav != null) {
            onEdt(() -> {
                nav.game().stop();
                ModalOverlay.closeAll();
                nav.frame().dispose();
            });
        }
        Animations.instant = false;
        Sfx.setMuted(mutedBefore);
    }

    private static GameSettings twoPlayers() {
        return new GameSettings(Difficulty.EASY, List.of(
                new GameSettings.PlayerSetup("Rakan", PlayerColor.RED),
                new GameSettings.PlayerSetup("Mohamed", PlayerColor.BLUE)));
    }

    private GameController game() {
        return nav.game();
    }

    private GameModel model() {
        return nav.game().model();
    }

    // ------------------------------------------------------------------ opening

    @Test
    @DisplayName("B13: the pause opens the pause menu over the board and stops the game clock")
    void pauseOpensTheMenuAndStopsTheClock() throws Exception {
        onEdt(() -> {
            game().togglePause();
            assertTrue(game().isPaused());
            assertInstanceOf(PauseMenu.class, ModalOverlay.top().card());
            assertTrue(model().clock().paused(), "the game clock is paused");
            assertTrue(model().clock().running(), "the game itself goes on afterwards");
            long reading = model().clock().elapsedMillis();
            sleep(40);
            assertEquals(reading, model().clock().elapsedMillis(), "the reading stands still during the pause");
            assertEquals(NavigationController.GAME, nav.currentScreen());
        });
    }

    @Test
    @DisplayName("B13: Esc is bound to the pause for the whole board screen, and the pause button pauses")
    void escAndThePauseButtonPause() throws Exception {
        onEdt(() -> {
            JComponent board = nav.gameView();
            Object key = board.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
                    .get(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0));
            assertEquals("pause", key);
            assertNotNull(board.getActionMap().get("pause"));
            button(nav.gameView(), "game.pause").doClick();
            assertTrue(game().isPaused());
        });
    }

    // ------------------------------------------------------------------ while paused

    @Test
    @DisplayName("B13: while paused nothing can be rolled or moved")
    void nothingMovesWhilePaused() throws Exception {
        onEdt(() -> {
            List<GameEvent.Type> events = new ArrayList<>();
            model().addListener(e -> events.add(e.type()));
            game().togglePause();
            game().roll();
            assertFalse(events.contains(GameEvent.Type.ROLLED), "a roll while paused must be refused");
            assertTrue(model().legalMoves().isEmpty());
        });
    }

    @Test
    @DisplayName("B13: Resume closes the menu and the clock counts on from where it stopped")
    void resumeGoesOn() throws Exception {
        onEdt(() -> {
            game().togglePause();
            long reading = model().clock().elapsedMillis();
            sleep(30);
            button(ModalOverlay.top().card(), "pause.resume").doClick();
            assertFalse(game().isPaused());
            assertFalse(model().clock().paused());
            assertNull(ModalOverlay.top(), "the menu is closed");
            assertTrue(model().clock().elapsedMillis() >= reading);
            assertTrue(model().clock().elapsedMillis() < reading + 30,
                    "the 30 ms of the pause are not counted");
            List<GameEvent.Type> events = new ArrayList<>();
            model().addListener(e -> events.add(e.type()));
            game().roll();
            assertTrue(events.contains(GameEvent.Type.ROLLED), "after Resume the player can roll again");
        });
    }

    @Test
    @DisplayName("B13: Esc a second time resumes the game")
    void secondEscResumes() throws Exception {
        onEdt(() -> {
            game().togglePause();
            game().togglePause();
            assertFalse(game().isPaused());
            assertNull(ModalOverlay.top());
        });
    }

    @Test
    @DisplayName("B13: Esc while another card is open (a question, a message) does not pause")
    void noPauseOverAnotherCard() throws Exception {
        onEdt(() -> {
            nav.info("Test", "A card that is not the pause menu.", View.components.Icons.Type.INFO);
            game().togglePause();
            assertFalse(game().isPaused());
            assertEquals(1, ModalOverlay.openCount());
        });
    }

    @Test
    @DisplayName("B13: Esc on a card opened from the pause menu is left to that card, the game stays paused")
    void escOnACardAboveThePauseDoesNotResume() throws Exception {
        onEdt(() -> {
            game().togglePause();
            button(ModalOverlay.top().card(), "pause.rules").doClick();
            assertEquals(2, ModalOverlay.openCount());
            game().togglePause();           // Esc that reached the board while the rules are on top
            assertTrue(game().isPaused(), "only the pause menu on top may be closed by Esc");
            assertEquals(2, ModalOverlay.openCount());
        });
    }

    // ------------------------------------------------------------------ menu choices

    @Test
    @DisplayName("B13: How to Play shows the rules over the paused game, and Back returns to the pause menu")
    void rulesOverThePausedGame() throws Exception {
        onEdt(() -> {
            game().togglePause();
            ModalOverlay pauseOverlay = ModalOverlay.top();
            button(pauseOverlay.card(), "pause.rules").doClick();
            Component rules = ModalOverlay.top().card();
            assertEquals("pause.rulesCard", rules.getName());
            assertNotNull(find((Container) rules, "howto.square.question"), "the B12 rules are on the card");
            assertTrue(model().clock().paused(), "reading the rules keeps the game paused");
            button((Container) rules, "pause.rulesBack").doClick();
            assertSame(pauseOverlay, ModalOverlay.top());
            assertTrue(game().isPaused());
        });
    }

    @Test
    @DisplayName("B13, FR-03: Main Menu asks first; Keep Playing stays paused, Leave goes to the menu unsaved")
    void leavingFromThePauseAsksFirst() throws Exception {
        onEdt(() -> {
            game().togglePause();
            button(ModalOverlay.top().card(), "pause.leave").doClick();
            ConfirmDialog confirm = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            confirm.cancelButton().doClick();
            assertTrue(game().isPaused(), "Keep Playing returns to the pause menu");
            assertInstanceOf(PauseMenu.class, ModalOverlay.top().card());

            button(ModalOverlay.top().card(), "pause.leave").doClick();
            ((ConfirmDialog) ModalOverlay.top().card()).confirmButton().doClick();
            assertEquals(NavigationController.MENU, nav.currentScreen());
            assertEquals(0, ModalOverlay.openCount());
            assertFalse(game().isPaused());
            assertFalse(model().clock().running(), "the left game is stopped");
            assertTrue(history.games().isEmpty(), "a game left before its end is not saved (FR-03)");
        });
    }

    @Test
    @DisplayName("B13: the Sound switch of the pause menu mutes the game, and the board's switch follows")
    void soundSwitchInThePauseMenu() throws Exception {
        onEdt(() -> {
            Sfx.setMuted(false);
            nav.gameView().syncSound();
            game().togglePause();
            ToggleChip sound = (ToggleChip) find(ModalOverlay.top().card(), "pause.sound");
            assertTrue(sound.isSelected());
            sound.doClick();
            assertTrue(Sfx.isMuted());
            game().resume();
            ToggleChip boardSound = (ToggleChip) find(nav.gameView(), "game.sound");
            assertFalse(boardSound.isSelected(), "the board shows the sound as off");
        });
    }

    @Test
    @DisplayName("B13: the pause menu shows the game time it stopped at; Resume has the focus and Enter on it resumes")
    void menuShowsTheTimeAndEnterResumes() throws Exception {
        onEdt(() -> {
            game().togglePause();
            ModalOverlay overlay = ModalOverlay.top();
            PauseMenu menu = (PauseMenu) overlay.card();
            String text = ((javax.swing.JLabel) find(menu, "pause.time")).getText();
            assertTrue(text.matches("The game clock stopped at \\d\\d:\\d\\d:\\d\\d\\."), text);
            assertNull(menu.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).get(ENTER),
                    "the card itself does not catch Enter");
            pressEnter(menu.resumeButton());
            assertFalse(game().isPaused());
        });
    }

    @Test
    @DisplayName("B13: Resume has the focus when the pause menu opens, so Enter alone goes on playing")
    void resumeHasTheFocusAtOpening() throws Exception {
        onEdt(() -> {
            javax.swing.JFrame frame = nav.frame();
            frame.setFocusableWindowState(false);   // shown off screen, never takes the focus of the computer
            frame.setLocation(-4000, -4000);
            frame.setSize(1024, 640);
            frame.setVisible(true);
            game().togglePause();
            frame.validate();
            ModalOverlay overlay = ModalOverlay.top();
            assertSame(((PauseMenu) overlay.card()).resumeButton(),
                    overlay.getFocusTraversalPolicy().getDefaultComponent(overlay));
        });
    }

    @Test
    @DisplayName("B13: Enter presses the focused button: on Main Menu it asks to leave, it does not resume")
    void enterPressesTheFocusedButton() throws Exception {
        onEdt(() -> {
            game().togglePause();
            pressEnter(button(ModalOverlay.top().card(), "pause.leave"));
            assertTrue(game().isPaused(), "Enter on Main Menu must not resume (Mohamed's review on #192)");
            ConfirmDialog confirm = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            confirm.cancelButton().doClick();
            pressEnter(button(ModalOverlay.top().card(), "pause.rules"));
            assertTrue(game().isPaused());
            pressEnter(button(ModalOverlay.top().card(), "pause.rulesBack"));
            assertInstanceOf(PauseMenu.class, ModalOverlay.top().card(), "Enter on Back returns to the menu");
            ToggleChip sound = (ToggleChip) button(ModalOverlay.top().card(), "pause.sound");
            boolean on = sound.isSelected();
            pressEnter(sound);
            assertEquals(!on, sound.isSelected());
            pressEnter(sound);
            assertTrue(game().isPaused(), "the sound switch does not resume either");
        });
    }

    private static final KeyStroke ENTER = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0);

    /** What Swing does when Enter is pressed on a component with the focus. */
    private static void pressEnter(JComponent c) {
        Object key = c.getInputMap(JComponent.WHEN_FOCUSED).get(ENTER);
        assertNotNull(key, c.getName() + " has no Enter binding");
        c.getActionMap().get(key).actionPerformed(new java.awt.event.ActionEvent(c, 0, "enter"));
    }

    // ------------------------------------------------------------------ timing

    @Test
    @DisplayName("B13: a pause asked for while the dice roll opens as soon as the roll is over")
    void pauseDuringARollWaitsForTheRoll() throws Exception {
        onEdt(() -> {
            Animations.instant = false;     // the dice really tumble, on Swing timers
            game().roll();
            assertTrue(game().isBusy(), "the dice are rolling");
            game().togglePause();
            assertFalse(game().isPaused(), "no pause in the middle of an animation");
        });
        long deadline = System.currentTimeMillis() + 8_000;
        boolean[] opened = {false};
        while (!opened[0] && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
            onEdt(() -> opened[0] = game().isPaused());
        }
        assertTrue(opened[0], "the pause opens when the roll is over");
        onEdt(() -> {
            assertFalse(game().isBusy());
            assertInstanceOf(PauseMenu.class, ModalOverlay.top().card());
        });
    }

    @Test
    @DisplayName("B13: a second Esc while the dice roll cancels the pause that was asked for")
    void secondEscDuringARollCancelsThePause() throws Exception {
        onEdt(() -> {
            Animations.instant = false;
            game().roll();
            game().togglePause();
            game().togglePause();
        });
        long deadline = System.currentTimeMillis() + 8_000;
        boolean[] busy = {true};
        while (busy[0] && System.currentTimeMillis() < deadline) {
            Thread.sleep(50);
            onEdt(() -> busy[0] = game().isBusy());
        }
        assertFalse(busy[0], "the roll ends");
        onEdt(() -> {
            assertFalse(game().isPaused(), "the second Esc took the pause back");
            assertEquals(0, ModalOverlay.openCount());
        });
    }

    @Test
    @DisplayName("B13: no pause after the game is over")
    void noPauseAfterTheEnd() throws Exception {
        onEdt(() -> {
            int steps = 0;
            while (!NavigationController.RESULTS.equals(nav.currentScreen())) {
                assertTrue(++steps < 20_000, "the game must end");
                GameModel m = model();
                if (m.legalMoves().isEmpty()) {
                    game().roll();
                } else {
                    game().pieceSelected(m.legalMoves().keySet().iterator().next());
                }
            }
            game().togglePause();
            assertFalse(game().isPaused());
            assertEquals(1, history.games().size(), "the finished game was saved as usual");
        });
    }

    // ------------------------------------------------------------------ helpers

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static AbstractButton button(Container root, String name) {
        Component c = find(root, name);
        assertNotNull(c, "no component named " + name);
        return (AbstractButton) c;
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

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void onEdt(ThrowingRunnable body) throws Exception {
        Throwable[] failure = new Throwable[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    body.run();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            });
        } catch (InvocationTargetException e) {
            failure[0] = e.getCause();
        }
        if (failure[0] instanceof Exception e) {
            throw e;
        }
        if (failure[0] instanceof Error e) {
            throw e;
        }
    }
}
