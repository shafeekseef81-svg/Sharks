package Model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.LongSupplier;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.AdminAuthenticator.LoginResult;

/**
 * Unit tests of {@link AdminAuthenticator}, the class chosen by Mohamed for the Assignment 6 JUnit part
 * (at least 10 tests on one class). They cover administrator login (FR-51), the general error (FR-53), the
 * session (FR-54, NFR-15), the lockout after 3 failures for 30 seconds (NFR-17), and changing the password
 * (FR-55, NFR-16).
 *
 * <p>Time is a fake clock moved by hand, so the 30-second lockout is tested to the millisecond without
 * sleeping. Test IDs JU-M-01..JU-M-14 match the results table in {@code docs/T3-03_TestDesign.md}.
 *
 * <p>Owner: Mohamed Zereny (T3-03).
 */
class AdminAuthenticatorTest {

    private static final String USER = "admin";
    private static final String PASSWORD = "Secret123";

    /** One account for all tests: PBKDF2 is deliberately slow, so it is hashed only once. */
    private static AdminAccount account;

    private long now;
    private final LongSupplier clock = () -> now;
    private AdminAuthenticator auth;

    @BeforeAll
    static void createAccount() {
        account = new PasswordHasher().createAccount(USER, PASSWORD.toCharArray());
    }

    @BeforeEach
    void setUp() {
        now = 1_000_000L;
        auth = new AdminAuthenticator(account, new PasswordHasher(), clock);
    }

    private LoginResult login(String user, String password) {
        return auth.login(user, password == null ? null : password.toCharArray());
    }

    private void failTimes(int n) {
        for (int i = 0; i < n; i++) {
            login(USER, "Wrong9999");
        }
    }

    @Test
    @DisplayName("JU-M-01 FR-51: the right username and password open an administrator session")
    void rightCredentialsOpenASession() {
        assertFalse(auth.isSessionActive(), "no session before login");
        assertEquals(LoginResult.SUCCESS, login(USER, PASSWORD));
        assertTrue(auth.isSessionActive());
    }

    @Test
    @DisplayName("JU-M-02 FR-53: a wrong password gives the general error and no session")
    void aWrongPasswordIsRefused() {
        assertEquals(LoginResult.FAILED, login(USER, "Secret124"));
        assertFalse(auth.isSessionActive());
        assertEquals(AdminAuthenticator.GENERAL_ERROR, AdminAuthenticator.messageFor(LoginResult.FAILED));
    }

    @Test
    @DisplayName("JU-M-03 FR-53: a wrong username with the right password gives the same general error")
    void aWrongUsernameIsRefusedTheSameWay() {
        assertEquals(LoginResult.FAILED, login("Admin", PASSWORD), "the username is case-sensitive");
        assertEquals(LoginResult.FAILED, login("root", PASSWORD));
        assertFalse(auth.isSessionActive());
        assertFalse(AdminAuthenticator.GENERAL_ERROR.toLowerCase().contains("password is"),
                "the message must not say which credential was wrong");
        assertFalse(AdminAuthenticator.GENERAL_ERROR.toLowerCase().contains("username is"));
    }

    @Test
    @DisplayName("JU-M-04 NFR-11: empty or missing input counts as a failed attempt and does not throw")
    void emptyInputIsAFailedAttempt() {
        assertEquals(LoginResult.FAILED, login(null, null));
        assertEquals(LoginResult.FAILED, login("", ""));
        assertEquals(2, auth.consecutiveFailures());
    }

    @Test
    @DisplayName("JU-M-05 NFR-17 boundary: 2 consecutive failures do not lock the login")
    void twoFailuresDoNotLock() {
        failTimes(2);
        assertFalse(auth.isLocked());
        assertEquals(LoginResult.SUCCESS, login(USER, PASSWORD), "the third attempt may still succeed");
    }

    @Test
    @DisplayName("JU-M-06 NFR-17 boundary: the 3rd consecutive failure locks the login for 30 seconds")
    void theThirdFailureLocks() {
        failTimes(2);
        assertEquals(LoginResult.LOCKED, login(USER, "Wrong9999"));
        assertTrue(auth.isLocked());
        assertEquals(30_000L, auth.lockRemainingMillis());
    }

    @Test
    @DisplayName("JU-M-07 NFR-17: while locked, even the right credentials are refused")
    void whileLockedEvenTheRightPasswordIsRefused() {
        failTimes(3);
        now += 10_000;
        assertEquals(LoginResult.LOCKED, login(USER, PASSWORD));
        assertFalse(auth.isSessionActive());
        assertEquals(20_000L, auth.lockRemainingMillis());
    }

    @Test
    @DisplayName("JU-M-08 NFR-17 boundary: still locked at 29,999 ms, open again at exactly 30,000 ms")
    void theLockEndsAtExactlyThirtySeconds() {
        failTimes(3);
        now += 29_999;
        assertEquals(LoginResult.LOCKED, login(USER, PASSWORD));
        assertEquals(1L, auth.lockRemainingMillis());
        now += 1;
        assertFalse(auth.isLocked());
        assertEquals(0L, auth.lockRemainingMillis());
        assertEquals(LoginResult.SUCCESS, login(USER, PASSWORD));
    }

    @Test
    @DisplayName("JU-M-09 NFR-17: attempts while locked are not counted, and after the lock the count starts again")
    void afterTheLockTheCountStartsAgain() {
        failTimes(3);
        login(USER, "Wrong9999");               // refused while locked: not a new failure
        now += 30_000;
        assertEquals(0, auth.consecutiveFailures());
        assertEquals(LoginResult.FAILED, login(USER, "Wrong9999"), "one failure after the lock does not lock");
        assertEquals(LoginResult.FAILED, login(USER, "Wrong9999"));
        assertEquals(LoginResult.LOCKED, login(USER, "Wrong9999"), "three new failures lock again");
    }

    @Test
    @DisplayName("JU-M-10 NFR-17: failures only lock when consecutive; a success resets the count")
    void aSuccessResetsTheCount() {
        failTimes(2);
        assertEquals(LoginResult.SUCCESS, login(USER, PASSWORD));
        assertEquals(0, auth.consecutiveFailures());
        auth.logout();
        failTimes(2);
        assertFalse(auth.isLocked(), "2 + 2 failures with a success between them do not lock");
    }

    @Test
    @DisplayName("JU-M-11 FR-54, NFR-15: logging out ends the session, and the admin screens then refuse access")
    void logoutEndsTheSession() {
        login(USER, PASSWORD);
        auth.requireSession();                  // allowed while logged in
        auth.logout();
        assertFalse(auth.isSessionActive());
        assertThrows(IllegalStateException.class, auth::requireSession);
    }

    @Test
    @DisplayName("JU-M-12 security: the password array given to login is wiped after use")
    void thePasswordArrayIsWiped() {
        char[] typed = PASSWORD.toCharArray();
        auth.login(USER, typed);
        assertArrayEquals(new char[typed.length], typed, "no copy of the password stays in memory");
    }

    @Test
    @DisplayName("JU-M-13 FR-55, NFR-16: the password can be changed only in a session, with the current password and the policy")
    void changingThePasswordFollowsTheRules() {
        assertThrows(IllegalStateException.class,
                () -> auth.changePassword(PASSWORD.toCharArray(), "NewPass456".toCharArray()), "no session");
        login(USER, PASSWORD);
        assertEquals(AdminAuthenticator.WRONG_CURRENT_PASSWORD,
                auth.changePassword("Wrong9999".toCharArray(), "NewPass456".toCharArray()));
        assertEquals(PasswordPolicy.NO_DIGIT,
                auth.changePassword(PASSWORD.toCharArray(), "NewPassword".toCharArray()));
        assertEquals(account, auth.account(), "a refused change keeps the old account");
    }

    @Test
    @DisplayName("JU-M-14 FR-55, FR-65: after a change, only the new password logs in and a new salt is stored")
    void afterAChangeOnlyTheNewPasswordWorks() {
        login(USER, PASSWORD);
        assertNull(auth.changePassword(PASSWORD.toCharArray(), "NewPass456".toCharArray()));
        AdminAccount changed = auth.account();
        assertFalse(java.util.Arrays.equals(account.salt(), changed.salt()), "a new salt for the new password");
        auth.logout();
        assertEquals(LoginResult.FAILED, login(USER, PASSWORD));
        assertEquals(LoginResult.SUCCESS, login(USER, "NewPass456"));
    }

    @Test
    @DisplayName("JU-M-15 FR-55, NFR-11: the new password is in force only once it is saved; a failed save keeps the "
            + "old one")
    void theNewPasswordIsInForceOnlyOnceSaved() {
        login(USER, PASSWORD);
        java.util.List<AdminAccount> saved = new java.util.ArrayList<>();
        assertNull(auth.changePassword(PASSWORD.toCharArray(), "NewPass456".toCharArray(), saved::add));
        assertEquals(java.util.List.of(auth.account()), saved, "the account in force is the one saved");

        RuntimeException diskFull = new IllegalStateException("disk full");
        RuntimeException thrown = assertThrows(IllegalStateException.class, () -> auth.changePassword(
                "NewPass456".toCharArray(), "Other789x".toCharArray(), a -> { throw diskFull; }));
        assertEquals(diskFull, thrown);
        assertEquals(saved.get(0), auth.account(), "the failed save changed nothing");
        auth.logout();
        assertEquals(LoginResult.SUCCESS, login(USER, "NewPass456"));
    }
}
