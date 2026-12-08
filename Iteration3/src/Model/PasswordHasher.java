package Model;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Salted PBKDF2 password hashing for the administrator account (SRS NFR-16, FR-65), using only the standard
 * Java library (SRS 3.5.3). Task T3-03, owner: Mohamed Zereny.
 *
 * <ul>
 *   <li><b>Salt:</b> 16 random bytes from {@link SecureRandom}, new for every password, so two accounts with
 *       the same password get different hashes and precomputed (rainbow) tables do not help.</li>
 *   <li><b>Hash:</b> PBKDF2 with HMAC-SHA256, {@value #ITERATIONS} iterations, 256 bits. The iterations make
 *       every guess slow on purpose.</li>
 *   <li><b>Comparison:</b> {@link MessageDigest#isEqual}, which takes the same time wherever the bytes
 *       differ, so the time of a failed login does not reveal how close a guess was.</li>
 * </ul>
 *
 * <p>The iteration count is a constant of the program, so the stored account needs only the username, the
 * salt and the hash (FR-65).
 */
public final class PasswordHasher {

    /** Length of the random salt in bytes. */
    public static final int SALT_BYTES = 16;

    /** Length of the hash in bits. */
    public static final int HASH_BITS = 256;

    /** PBKDF2 iterations: slow enough to make guessing expensive, fast enough for one login. */
    public static final int ITERATIONS = 120_000;

    private static final String ALGORITHM = "PBKDF2WithHmacSHA256";

    private final SecureRandom random;

    /** A hasher with a fresh {@link SecureRandom} for the salts. */
    public PasswordHasher() {
        this(new SecureRandom());
    }

    /** @param random the source of the salts */
    public PasswordHasher(SecureRandom random) {
        this.random = random;
    }

    /**
     * Creates an account for a password that meets the policy, with a new random salt.
     *
     * @throws IllegalArgumentException with the policy message if the password breaks {@link PasswordPolicy}
     */
    public AdminAccount createAccount(String username, char[] password) {
        String problem = PasswordPolicy.problem(password);
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        byte[] salt = new byte[SALT_BYTES];
        random.nextBytes(salt);
        return new AdminAccount(username, salt, hash(password, salt));
    }

    /**
     * @return the PBKDF2 hash of {@code password} with {@code salt}; the same inputs always give the same hash
     */
    public byte[] hash(char[] password, byte[] salt) {
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATIONS, HASH_BITS);
        try {
            return SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            // PBKDF2WithHmacSHA256 is part of every Java 8+ runtime, so this means a broken installation.
            throw new IllegalStateException(ALGORITHM + " is not available", e);
        } finally {
            spec.clearPassword();
        }
    }

    /**
     * @return whether {@code password} is the account's password; false for a missing or empty password
     */
    public boolean matches(char[] password, AdminAccount account) {
        if (password == null || password.length == 0) {
            return false;
        }
        byte[] candidate = hash(password, account.salt());
        try {
            return MessageDigest.isEqual(candidate, account.hash());
        } finally {
            Arrays.fill(candidate, (byte) 0);
        }
    }
}
