package Model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;

/**
 * Tests of {@link PasswordHasher} and {@link AdminAccount}: salted PBKDF2 hashing, and an account that keeps
 * only the username, the salt and the hash (SRS NFR-16, FR-65).
 *
 * <p>Owner: Mohamed Zereny (T3-03).
 */
class PasswordHasherTest {

    private final PasswordHasher hasher = new PasswordHasher();

    @Test
    @DisplayName("FR-65: an account keeps the username, a 16-byte salt and a 256-bit hash, never the password")
    void anAccountKeepsOnlyUsernameSaltAndHash() {
        AdminAccount account = hasher.createAccount("admin", "Secret123".toCharArray());

        assertEquals("admin", account.username());
        assertEquals(PasswordHasher.SALT_BYTES, account.salt().length);
        assertEquals(PasswordHasher.HASH_BITS / 8, account.hash().length);
        byte[] plain = "Secret123".getBytes(StandardCharsets.UTF_8);
        assertFalse(contains(account.hash(), plain), "the hash must not contain the password");
        assertFalse(contains(account.salt(), plain), "the salt must not contain the password");
    }

    @Test
    @DisplayName("NFR-16: the same password gets a different salt and hash for every account")
    void theSamePasswordHashesDifferently() {
        AdminAccount a = hasher.createAccount("admin", "Secret123".toCharArray());
        AdminAccount b = hasher.createAccount("admin", "Secret123".toCharArray());

        assertFalse(Arrays.equals(a.salt(), b.salt()), "a new random salt each time");
        assertFalse(Arrays.equals(a.hash(), b.hash()), "so equal passwords do not give equal hashes");
    }

    @Test
    @DisplayName("NFR-16: the right password matches; a wrong, empty or missing one does not")
    void onlyTheRightPasswordMatches() {
        AdminAccount account = hasher.createAccount("admin", "Secret123".toCharArray());

        assertTrue(hasher.matches("Secret123".toCharArray(), account));
        assertFalse(hasher.matches("secret123".toCharArray(), account), "case matters");
        assertFalse(hasher.matches("Secret1234".toCharArray(), account));
        assertFalse(hasher.matches(new char[0], account));
        assertFalse(hasher.matches(null, account));
    }

    @Test
    @DisplayName("PBKDF2 is deterministic for a given password and salt")
    void hashingIsDeterministicForAGivenSalt() {
        byte[] salt = new byte[PasswordHasher.SALT_BYTES];
        assertArrayEquals(hasher.hash("Secret123".toCharArray(), salt), hasher.hash("Secret123".toCharArray(), salt));
    }

    @Test
    @DisplayName("NFR-16: an account cannot be created with a password that breaks the policy")
    void aWeakPasswordIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                () -> hasher.createAccount("admin", "short1".toCharArray()));
        assertEquals(PasswordPolicy.TOO_SHORT, e.getMessage());
    }

    @Test
    @DisplayName("FR-65: the account copies its arrays, so outside code cannot change the stored hash")
    void theAccountIsImmutable() {
        AdminAccount account = hasher.createAccount("admin", "Secret123".toCharArray());
        account.hash()[0] ^= 1;
        account.salt()[0] ^= 1;
        assertTrue(hasher.matches("Secret123".toCharArray(), account));
    }

    @Test
    @DisplayName("FR-52: the predefined administrator account is well formed and stores no password")
    void thePredefinedAccountIsWellFormed() {
        AdminAccount account = AdminAccount.PREDEFINED;
        assertEquals("admin", account.username());
        assertEquals(PasswordHasher.SALT_BYTES, account.salt().length);
        assertEquals(PasswordHasher.HASH_BITS / 8, account.hash().length);
    }

    /**
     * FR-52 / NFR-16: the predefined hash really belongs to the predefined password, and that password meets the
     * policy. The password is never in the repository, so this test runs only when a team member provides it in the
     * {@code SHARKS_ADMIN_PASSWORD} environment variable for one local run; otherwise it is skipped. It prints nothing.
     */
    @Test
    @EnabledIfEnvironmentVariable(named = "SHARKS_ADMIN_PASSWORD", matches = ".+")
    @DisplayName("FR-52, NFR-16: the predefined password (given privately) matches the stored hash and meets the policy")
    void thePredefinedPasswordMatchesAndMeetsThePolicy() {
        char[] password = System.getenv("SHARKS_ADMIN_PASSWORD").toCharArray();
        try {
            assertEquals(null, PasswordPolicy.problem(password.clone()), "the predefined password breaks the policy");
            assertTrue(hasher.matches(password.clone(), AdminAccount.PREDEFINED),
                    "the predefined hash does not match the given password");
        } finally {
            Arrays.fill(password, '\0');
        }
    }

    private static boolean contains(byte[] haystack, byte[] needle) {
        for (int i = 0; i + needle.length <= haystack.length; i++) {
            if (Arrays.equals(Arrays.copyOfRange(haystack, i, i + needle.length), needle)) {
                return true;
            }
        }
        return false;
    }
}
