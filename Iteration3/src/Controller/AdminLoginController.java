package Controller;

import java.util.Arrays;

import javax.swing.Timer;

import Model.AdminAuthenticator;
import Model.AdminAuthenticator.LoginResult;
import View.AdminLoginView;

/**
 * Connects the administrator login screen to {@link AdminAuthenticator} (SRS FR-51, FR-53, FR-54, NFR-11,
 * NFR-17). Task T3-03, owner: Mohamed Zereny.
 *
 * <ul>
 *   <li>Empty fields are explained and not sent to the Model, so they do not count as an attempt (NFR-11).</li>
 *   <li>A wrong username or password shows the one general error (FR-53) and how many attempts remain
 *       before the lock, which says nothing about which credential was wrong.</li>
 *   <li>While the login is locked (NFR-17) the screen is disabled and counts down the seconds; a Swing
 *       timer calls {@link #refreshLock()}, and tests call it directly after moving their fake clock.</li>
 *   <li>A successful login clears the screen and runs {@code onSuccess} (open Question Management).</li>
 *   <li>Back ends any administrator session (FR-54) and runs {@code onBack}.</li>
 * </ul>
 *
 * <p>Who shows this screen, and what {@code onSuccess} opens, is decided by the navigation code; that wiring
 * is a change to {@code NavigationController} and waits for its owner's agreement.
 */
public final class AdminLoginController {

    /** Shown when a field is left empty (NFR-11). */
    public static final String FILL_BOTH = "Enter the username and the password.";

    private final AdminLoginView view;
    private final AdminAuthenticator auth;
    private final Runnable onSuccess;
    private final Runnable onBack;
    private final Timer lockTicker;

    /**
     * @param view the login screen
     * @param auth the authenticator, shared with the Question Management screens
     * @param onSuccess runs after a successful login
     * @param onBack runs when the administrator goes back to the main menu
     */
    public AdminLoginController(AdminLoginView view, AdminAuthenticator auth, Runnable onSuccess, Runnable onBack) {
        this.view = view;
        this.auth = auth;
        this.onSuccess = onSuccess;
        this.onBack = onBack;
        this.lockTicker = new Timer(250, e -> refreshLock());
        view.setActions(this::submit, this::back);
    }

    /** Called when the screen is shown: continues a lock that is still running, otherwise starts clean. */
    public void show() {
        view.reset();
        refreshLock();
    }

    /** Log In: validates, asks the Model, and shows the result. */
    public void submit() {
        if (auth.isLocked()) {
            refreshLock();
            return;
        }
        String user = view.username();
        char[] password = view.takePassword();
        if (user.isEmpty() || password.length == 0) {
            Arrays.fill(password, '\0');
            view.showError(FILL_BOTH, user.isEmpty());
            return;
        }
        LoginResult result = auth.login(user, password);   // wipes the password array
        switch (result) {
            case SUCCESS:
                view.reset();
                onSuccess.run();
                break;
            case LOCKED:
                refreshLock();
                break;
            default:
                view.showError(AdminAuthenticator.GENERAL_ERROR + " " + attemptsLeft(), false);
                break;
        }
    }

    /** Updates the lock countdown, or ends the locked look once the lock is over (NFR-17). */
    public void refreshLock() {
        if (auth.isLocked()) {
            view.showLocked(lockMessage(auth.lockRemainingMillis()));
            if (!lockTicker.isRunning()) {
                lockTicker.start();
            }
        } else {
            lockTicker.stop();
            if (!view.isInputEnabled()) {
                view.unlock();
            }
        }
    }

    /** Back to the main menu: ends any administrator session (FR-54). */
    public void back() {
        lockTicker.stop();
        auth.logout();
        view.reset();
        onBack.run();
    }

    /** @return the lock message with the whole seconds left, rounded up so it never shows 0 while locked */
    static String lockMessage(long remainingMillis) {
        long seconds = Math.max(1, (remainingMillis + 999) / 1000);
        return "Too many failed attempts. Try again in " + seconds + (seconds == 1 ? " second." : " seconds.");
    }

    private String attemptsLeft() {
        int left = AdminAuthenticator.MAX_FAILED_ATTEMPTS - auth.consecutiveFailures();
        return left + (left == 1 ? " attempt" : " attempts") + " left before a " + AdminAuthenticator.lockoutSeconds() + "-second lock.";
    }
}
