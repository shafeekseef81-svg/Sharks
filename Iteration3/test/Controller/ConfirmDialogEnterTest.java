package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.event.KeyEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.AdminAccount;
import Model.AdminAuthenticator;
import Model.CourseQuestions;
import Model.Difficulty;
import Model.GameSettings;
import Model.InMemoryAdminAccountStore;
import Model.InMemoryQuestionRepository;
import Model.PasswordHasher;
import Model.PlayerColor;
import Model.Question;
import View.ConfirmDialog;
import View.QuestionManagementView;
import View.components.Icons;
import View.components.ModalOverlay;

/**
 * Enter on a confirmation card presses the button that has the focus. Before this, Enter always confirmed, so
 * it left a running game or deleted a question while the focus was on Cancel.
 *
 * <p>The tests send a real key event to the component that has the focus, so Swing's own key bindings decide
 * what happens. "Right after opening" uses the same focus-policy call as {@link ModalOverlay#show}; that policy
 * only finds components that are showing, so the frame is shown off screen and never takes the OS focus.
 * Owner: Mohamed Zereny.
 */
class ConfirmDialogEnterTest {

    private final List<String> fired = new ArrayList<>();

    private ConfirmDialog dialog(String cancelText) {
        return new ConfirmDialog("Title", "Message", "Confirm", cancelText, true, Icons.Type.WARNING,
                () -> fired.add("confirmed"), () -> fired.add("cancelled"));
    }

    @Test
    @DisplayName("Enter with the focus on Cancel cancels and never confirms")
    void enterOnCancel() throws Exception {
        onEdt(() -> pressEnter(dialog("Cancel").cancelButton()));
        assertEquals(List.of("cancelled"), fired);
    }

    @Test
    @DisplayName("Enter with the focus on Confirm confirms exactly once")
    void enterOnConfirm() throws Exception {
        onEdt(() -> pressEnter(dialog("Cancel").confirmButton()));
        assertEquals(List.of("confirmed"), fired);
    }

    @Test
    @DisplayName("A card with a Cancel button opens with the focus on Cancel")
    void opensOnCancel() throws Exception {
        onWindow(frame -> {
            ConfirmDialog card = dialog("Cancel");
            ModalOverlay overlay = ModalOverlay.show(frame.getLayeredPane(), card);
            assertSame(card.cancelButton(), focusedAtOpening(frame, overlay));
        });
    }

    @Test
    @DisplayName("A card with one button still closes with Enter")
    void oneButton() throws Exception {
        onWindow(frame -> {
            ModalOverlay overlay = ModalOverlay.show(frame.getLayeredPane(), dialog(null));
            pressEnter(focusedAtOpening(frame, overlay));
        });
        assertEquals(List.of("confirmed"), fired);
    }

    @Test
    @DisplayName("FR-03: Enter right after 'Leave this game?' opens keeps the game running")
    void leaveGame() throws Exception {
        assumeDisplay();
        onEdt(() -> {
            NavigationController nav = IsolatedNavigation.create();
            try {
                nav.startGame(new GameSettings(Difficulty.EASY, List.of(
                        new GameSettings.PlayerSetup("Ann", PlayerColor.RED),
                        new GameSettings.PlayerSetup("Ben", PlayerColor.GREEN))), new Random(1));
                ((AbstractButton) find(nav.gameView(), "game.back")).doClick();
                pressEnter(focusedAtOpening(nav.frame(), ModalOverlay.top()));
                assertEquals(NavigationController.GAME, nav.currentScreen());
                assertEquals(0, ModalOverlay.openCount());
            } finally {
                nav.game().stop();
                ModalOverlay.closeAll();
                nav.frame().dispose();
            }
        });
    }

    @Test
    @DisplayName("FR-60: Enter right after 'Delete question?' opens deletes nothing")
    void deleteQuestion() throws Exception {
        String password = "Passw0rd123";
        InMemoryQuestionRepository repository = new InMemoryQuestionRepository(CourseQuestions.all());
        AdminAccount account = new PasswordHasher().createAccount("admin", password.toCharArray());
        AdminAuthenticator auth = new AdminAuthenticator(account, new PasswordHasher(), () -> 0L);
        assertEquals(AdminAuthenticator.LoginResult.SUCCESS, auth.login("admin", password.toCharArray()));
        Question question = CourseQuestions.all().get(5);
        onWindow(frame -> {
            QuestionManagementView view = new QuestionManagementView();
            frame.setContentPane(view);
            QuestionManagementController controller = new QuestionManagementController(view, repository, auth,
                    new InMemoryAdminAccountStore(), () -> { });
            controller.show();
            controller.delete(question);
            pressEnter(focusedAtOpening(frame, ModalOverlay.top()));
            assertEquals(0, ModalOverlay.openCount());
        });
        assertEquals(CourseQuestions.all(), repository.loadAll());
    }

    // ------------------------------------------------------------------ helpers

    private static void pressEnter(Component focused) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(focused, new KeyEvent(focused,
                KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, KeyEvent.VK_ENTER, '\n'));
    }

    /** The component {@link ModalOverlay#show} asks the focus for. */
    private static Component focusedAtOpening(JFrame frame, ModalOverlay overlay) {
        frame.setFocusableWindowState(false);
        frame.setLocation(-4000, -4000);
        frame.setSize(1024, 640);
        frame.setVisible(true);
        frame.validate();
        overlay.setBounds(0, 0, 1024, 640);
        overlay.validate();
        Component first = overlay.getFocusTraversalPolicy().getDefaultComponent(overlay);
        assertNotNull(first, "the card has no component to focus");
        return first;
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container sub) {
                Component found = find(sub, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void assumeDisplay() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: a JFrame");
    }

    private interface FrameTest {
        void run(JFrame frame);
    }

    private static void onWindow(FrameTest body) throws Exception {
        assumeDisplay();
        onEdt(() -> {
            JFrame frame = new JFrame();
            try {
                body.run(frame);
            } finally {
                ModalOverlay.closeAll();
                frame.dispose();
            }
        });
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
