package Model;

import java.util.Arrays;
import java.util.Base64;
import java.util.Objects;

/**
 * The stored administrator account: the username, the salt and the password hash, and nothing else
 * (SRS FR-65). The password itself is never stored. Task T3-03, owner: Mohamed Zereny.
 *
 * <p>The arrays are copied in and out, so no caller can change a stored hash. Two accounts are equal when
 * their username, salt and hash are equal.
 *
 * @param username the administrator's username
 * @param salt the random salt, {@value PasswordHasher#SALT_BYTES} bytes
 * @param hash the PBKDF2 hash of the password with that salt
 */
public record AdminAccount(String username, byte[] salt, byte[] hash) {

    /**
     * The one predefined administrator account (FR-52). Only its salt and hash are in the program; the
     * password is given to the course staff with the system report and is not in the source code.
     */
    public static final AdminAccount PREDEFINED = new AdminAccount("admin",
            Base64.getDecoder().decode("ZSMAp9tBt5M/yZeSz9lZYw=="),
            Base64.getDecoder().decode("7VNOHuYIdyRmzX/soJ+ED1puCa0cLAVSsW93/H5PcDM="));

    /**
     * @throws IllegalArgumentException if the username is blank or the salt or hash is missing
     */
    public AdminAccount {
        if (username == null || username.isBlank()) {
            throw new IllegalArgumentException("the username is missing");
        }
        if (salt == null || salt.length == 0 || hash == null || hash.length == 0) {
            throw new IllegalArgumentException("the salt and the hash are required");
        }
        salt = salt.clone();
        hash = hash.clone();
    }

    /** @return a copy of the salt */
    @Override
    public byte[] salt() {
        return salt.clone();
    }

    /** @return a copy of the hash */
    @Override
    public byte[] hash() {
        return hash.clone();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AdminAccount other && username.equals(other.username)
                && Arrays.equals(salt, other.salt) && Arrays.equals(hash, other.hash);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username, Arrays.hashCode(salt), Arrays.hashCode(hash));
    }

    /** Shows the username only, so a log or error message never contains the salt or the hash. */
    @Override
    public String toString() {
        return "AdminAccount[" + username + "]";
    }
}
