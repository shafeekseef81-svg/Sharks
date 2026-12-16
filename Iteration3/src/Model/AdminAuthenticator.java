package Model;

import java.util.Arrays;
import java.util.function.LongSupplier;

/**
 * Administrator login, lockout and session for Question Management (SRS FR-51..FR-55, NFR-15..NFR-17).
 * Task T3-03, owner: Mohamed Zereny. This is Model code: it has no GUI, and the login screen only shows
 * the result and the message.
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li><b>Login (FR-51).</b> The username (case-sensitive) and the password must both match the account.
 *       The password is always hashed, even for a wrong username, so the answer time does not reveal
 *       whether the username exists.</li>
 *   <li><b>General error (FR-53).</b> A wrong username and a wrong password give the same result and the
 *       same {@link #GENERAL_ERROR}, and no access.</li>
 *   <li><b>Lockout (NFR-17).</b> The {@value #MAX_FAILED_ATTEMPTS}rd consecutive failure locks the login for
 *       {@value #LOCKOUT_MILLIS} ms. While locked every attempt is refused without checking the credentials,
 *       and is not counted. The lock ends at exactly {@value #LOCKOUT_MILLIS} ms and the count then starts
 *       again from 0. A successful login also resets the count.</li>
 *   <li><b>Session (FR-54, NFR-15).</b> A successful login opens a session; {@link #logout()}, called when
 *       the administrator leaves the screens, ends it. Admin screens call {@link #requireSession()}.</li>
 *   <li><b>Password change (FR-55).</b> Only in a session, with the current password, and the new one must
 *       meet {@link PasswordPolicy} (NFR-16). It gets a new salt.</li>
 *   <li>Every password array passed in is wiped after use.</li>
 * </ul>
 *
 * <p>The time source is injectable, like {@link GameClock}, so tests move time by hand.
 */
public final class AdminAuthenticator {

    /** Consecutive failed attempts that lock the login (NFR-17). */
    public static final int MAX_FAILED_ATTEMPTS = 3;

    /** How long the login stays locked, in milliseconds (NFR-17). */
    public static final long LOCKOUT_MILLIS = 30_000L;

    /** The one message for any wrong credential (FR-53). */
    public static final String GENERAL_ERROR = "Incorrect username or password.";

    /** The message while the login is locked (NFR-17). */
    public static final String LOCKED_MESSAGE =
            "Too many failed attempts. Login is disabled for " + lockoutSeconds() + " seconds.";

    /** The message when a password change gives a wrong current password (FR-55). */
    public static final String WRONG_CURRENT_PASSWORD = "The current password is incorrect.";

    /** The outcome of one login attempt. */
    public enum LoginResult {
        /** The credentials match: a session is open. */
        SUCCESS,
        /** A wrong or missing credential: no access (FR-53). */
        FAILED,
        /** The login is locked, now or by this attempt (NFR-17). */
        LOCKED
    }

    private final PasswordHasher hasher;
    private final LongSupplier clock;
    private AdminAccount account;
    private int failures;
    private long lockedUntil = Long.MIN_VALUE;
    private boolean sessionActive;

    /**
     * @param account the stored administrator account
     * @param hasher the hasher that created it
     * @param clock the time in milliseconds; only differences are used, so a monotonic clock fits
     */
    public AdminAuthenticator(AdminAccount account, PasswordHasher hasher, LongSupplier clock) {
        this.account = account;
        this.hasher = hasher;
        this.clock = clock;
    }

    /**
     * An authenticator for the predefined account (FR-52). It uses a monotonic clock, so changing the computer's
     * clock neither ends nor extends a lock (NFR-17). The failure count and the lock are kept in memory only, so a
     * restart of the program clears them (a known limitation, recorded in the system report).
     */
    public static AdminAuthenticator forPredefinedAccount() {
        return new AdminAuthenticator(AdminAccount.PREDEFINED, new PasswordHasher(), AdminAuthenticator::monotonicMillis);
    }

    /** @return the lock length in whole seconds, derived from {@link #LOCKOUT_MILLIS} so the texts stay in step */
    public static long lockoutSeconds() {
        return LOCKOUT_MILLIS / 1000;
    }

    private static long monotonicMillis() {
        return System.nanoTime() / 1_000_000;
    }

    /**
     * One login attempt. The {@code password} array is wiped before this method returns.
     *
     * @param username the typed username; may be null
     * @param password the typed password; may be null
     * @return the outcome; on {@link LoginResult#SUCCESS} a session is open
     */
    public LoginResult login(String username, char[] password) {
        try {
            long now = clock.getAsLong();
            if (now < lockedUntil) {
                return LoginResult.LOCKED;
            }
            // Both parts are always evaluated (& not &&), so a wrong username costs the same time as a wrong password.
            boolean match = account.username().equals(username) & hasher.matches(password, account);
            if (match) {
                failures = 0;
                sessionActive = true;
                return LoginResult.SUCCESS;
            }
            failures++;
            if (failures >= MAX_FAILED_ATTEMPTS) {
                failures = 0;
                lockedUntil = now + LOCKOUT_MILLIS;
                return LoginResult.LOCKED;
            }
            return LoginResult.FAILED;
        } finally {
            wipe(password);
        }
    }

    /** @return the message the login screen shows for a result, or null for {@link LoginResult#SUCCESS} */
    public static String messageFor(LoginResult result) {
        switch (result) {
            case FAILED:
                return GENERAL_ERROR;
            case LOCKED:
                return LOCKED_MESSAGE;
            default:
                return null;
        }
    }

    /** @return whether the login is locked at this moment */
    public boolean isLocked() {
        return clock.getAsLong() < lockedUntil;
    }

    /** @return the milliseconds until the lock ends, or 0 when not locked */
    public long lockRemainingMillis() {
        return Math.max(0L, lockedUntil - clock.getAsLong());
    }

    /** @return the failed attempts in a row since the last success or lock */
    public int consecutiveFailures() {
        return failures;
    }

    /** @return whether an administrator session is open */
    public boolean isSessionActive() {
        return sessionActive;
    }

    /**
     * Guards the administrator screens (NFR-15).
     *
     * @throws IllegalStateException if no session is open
     */
    public void requireSession() {
        if (!sessionActive) {
            throw new IllegalStateException("administrator login required");
        }
    }

    /** Ends the session, for example when the administrator leaves Question Management (FR-54). */
    public void logout() {
        sessionActive = false;
    }

    /**
     * Changes the administrator password (FR-55). Both arrays are wiped before this method returns. On
     * success the caller saves {@link #account()}.
     *
     * @return null on success, otherwise {@link #WRONG_CURRENT_PASSWORD} or the {@link PasswordPolicy} message
     * @throws IllegalStateException if no session is open
     */
    public String changePassword(char[] current, char[] replacement) {
        return changePassword(current, replacement, saved -> { });
    }

    /**
     * Changes the password and saves the new account in one step (FR-55): the new password is in force only once
     * {@code save} has returned, so the password in use and the stored one never differ. Both arrays are wiped.
     *
     * @param save stores the new account, for example in the database
     * @return null on success, otherwise {@link #WRONG_CURRENT_PASSWORD} or the {@link PasswordPolicy} message
     * @throws IllegalStateException if no session is open
     * @throws RuntimeException      whatever {@code save} throws; the old password then stays in force
     */
    public String changePassword(char[] current, char[] replacement, java.util.function.Consumer<AdminAccount> save) {
        try {
            requireSession();
            if (!hasher.matches(current, account)) {
                return WRONG_CURRENT_PASSWORD;
            }
            String problem = PasswordPolicy.problem(replacement);
            if (problem != null) {
                return problem;
            }
            AdminAccount changed = hasher.createAccount(account.username(), replacement);
            save.accept(changed);
            account = changed;
            return null;
        } finally {
            wipe(current);
            wipe(replacement);
        }
    }

    /** @return the current account, to be saved after a password change */
    public AdminAccount account() {
        return account;
    }

    private static void wipe(char[] secret) {
        if (secret != null) {
            Arrays.fill(secret, '\0');
        }
    }
}
