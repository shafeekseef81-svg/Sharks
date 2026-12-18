package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.AbstractButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.AdminAccount;
import Model.AdminAuthenticator;
import Model.PasswordHasher;
import View.AdminLoginView;

/**
 * Integration tests of the administrator login: {@link AdminLoginView}, {@link AdminLoginController} and
 * {@link AdminAuthenticator} together, driven through the screen's own fields and buttons (FR-51, FR-53,
 * FR-54, NFR-11, NFR-17). Time is a fake clock, so the 30-second lock is tested without waiting.
 *
 * <p>Owner: Mohamed Zereny (T3-03).
 */
class AdminLoginControllerTest {

    private static final String PASSWORD = "Secret123";
    /** What the screen shows after a first failure, whichever credential was wrong (FR-53). */
    private static final String FIRST_FAILURE_MESSAGE =
            AdminAuthenticator.GENERAL_ERROR + " 2 attempts left before a 30-second lock.";
    private static AdminAccount account;

    private long now;
    private AdminAuthenticator auth;
    private AdminLoginView view;
    private AdminLoginController controller;
    private final AtomicInteger opened = new AtomicInteger();
    private final AtomicInteger wentBack = new AtomicInteger();

    @BeforeAll
    static void createAccount() {
        account = new PasswordHasher().createAccount("admin", PASSWORD.toCharArray());
    }

    @BeforeEach
    void setUp() throws Exception {
        now = 5_000_000L;
        auth = new AdminAuthenticator(account, new PasswordHasher(), () -> now);
        onEdt(() -> {
            view = new AdminLoginView();
            controller = new AdminLoginController(view, auth, opened::incrementAndGet, wentBack::incrementAndGet);
            controller.show();
        });
    }

    @AfterEach
    void stopTimers() throws Exception {
        onEdt(controller::back);   // also stops the lock countdown timer
    }

    private void type(String user, String password) throws Exception {
        onEdt(() -> {
            ((JTextField) find(view, "login.username")).setText(user);
            ((JPasswordField) find(view, "login.password")).setText(password);
        });
    }

    private void clickLogIn() throws Exception {
        onEdt(() -> ((AbstractButton) find(view, "login.submit")).doClick());
    }

    private String message() throws Exception {
        String[] text = new String[1];
        onEdt(() -> text[0] = view.messageText());
        return text[0];
    }

    @Test
    @DisplayName("FR-51: the right credentials open Question Management once and clear the screen")
    void rightCredentialsOpenQuestionManagement() throws Exception {
        type("admin", PASSWORD);
        clickLogIn();
        assertEquals(1, opened.get());
        assertTrue(auth.isSessionActive());
        onEdt(() -> {
            assertEquals("", ((JTextField) find(view, "login.username")).getText());
            assertEquals(0, ((JPasswordField) find(view, "login.password")).getPassword().length);
        });
    }

    @Test
    @DisplayName("FR-53: a wrong password shows the general error and the attempts left, and opens nothing")
    void aWrongPasswordShowsTheGeneralError() throws Exception {
        type("admin", "Wrong9999");
        clickLogIn();
        assertEquals(0, opened.get());
        assertEquals(FIRST_FAILURE_MESSAGE, message());
        onEdt(() -> assertEquals(0, ((JPasswordField) find(view, "login.password")).getPassword().length,
                "the password field is emptied after every attempt"));
    }

    @Test
    @DisplayName("FR-53: a wrong username gives exactly the message a wrong password gives")
    void aWrongUsernameLooksTheSame() throws Exception {
        type("nobody", PASSWORD);
        clickLogIn();
        assertEquals(FIRST_FAILURE_MESSAGE, message());
    }

    @Test
    @DisplayName("NFR-11: empty fields are explained and do not count as a failed attempt")
    void emptyFieldsAreExplainedNotCounted() throws Exception {
        type("", "");
        clickLogIn();
        assertEquals(AdminLoginController.FILL_BOTH, message());
        type("admin", "");
        clickLogIn();
        assertEquals(0, auth.consecutiveFailures());
    }

    @Test
    @DisplayName("NFR-17: the 3rd failure disables the screen and shows the 30-second countdown")
    void theThirdFailureLocksTheScreen() throws Exception {
        for (int i = 0; i < 3; i++) {
            type("admin", "Wrong9999");
            clickLogIn();
        }
        assertEquals("Too many failed attempts. Try again in 30 seconds.", message());
        onEdt(() -> {
            assertFalse(view.isInputEnabled());
            assertFalse(find(view, "login.username").isEnabled());
            assertFalse(find(view, "login.password").isEnabled());
        });
    }

    @Test
    @DisplayName("NFR-17 boundary: 1 second left at 29,001 ms; the screen opens again at exactly 30,000 ms")
    void theCountdownEndsAtThirtySeconds() throws Exception {
        for (int i = 0; i < 3; i++) {
            type("admin", "Wrong9999");
            clickLogIn();
        }
        now += 29_001;
        onEdt(controller::refreshLock);
        assertEquals("Too many failed attempts. Try again in 1 second.", message());
        now += 999;
        onEdt(controller::refreshLock);
        onEdt(() -> assertTrue(view.isInputEnabled()));
        assertEquals("", message());
        type("admin", PASSWORD);
        clickLogIn();
        assertEquals(1, opened.get());
    }

    @Test
    @DisplayName("FR-54: Main Menu ends the administrator session and returns to the menu")
    void backEndsTheSession() throws Exception {
        type("admin", PASSWORD);
        clickLogIn();
        onEdt(() -> ((AbstractButton) find(view, "login.back")).doClick());
        assertFalse(auth.isSessionActive());
        assertEquals(1, wentBack.get());
    }

    @Test
    @DisplayName("NFR-17: leaving and coming back during the lock keeps the screen locked")
    void theLockSurvivesLeavingTheScreen() throws Exception {
        for (int i = 0; i < 3; i++) {
            type("admin", "Wrong9999");
            clickLogIn();
        }
        onEdt(controller::back);
        now += 10_000;
        onEdt(controller::show);
        assertEquals("Too many failed attempts. Try again in 20 seconds.", message());
        onEdt(() -> assertFalse(view.isInputEnabled()));
    }

    static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container) {
                Component found = find((Container) c, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void onEdt(Runnable body) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) {
            body.run();
        } else {
            SwingUtilities.invokeAndWait(body);
        }
    }
}
