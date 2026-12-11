package Model;

/**
 * The administrator password policy: at least 8 characters, including a letter and a digit (SRS NFR-16).
 * Task T3-03, owner: Mohamed Zereny.
 *
 * <p>The password is a {@code char[]} rather than a {@code String} so that callers can wipe it after use;
 * this class only reads it and never keeps it.
 */
public final class PasswordPolicy {

    /** The shortest password allowed (NFR-16). */
    public static final int MIN_LENGTH = 8;

    /** The message for a password that is missing or shorter than {@link #MIN_LENGTH}. */
    public static final String TOO_SHORT = "The password must have at least " + MIN_LENGTH + " characters.";

    /** The message for a password without a letter. */
    public static final String NO_LETTER = "The password must contain at least one letter.";

    /** The message for a password without a digit. */
    public static final String NO_DIGIT = "The password must contain at least one digit.";

    private PasswordPolicy() {
    }

    /**
     * Checks a password against the policy. Other characters, such as symbols, are allowed but count as
     * neither a letter nor a digit.
     *
     * @param password the password to check; may be null
     * @return null if the password is acceptable, otherwise the message that explains the first problem
     */
    public static String problem(char[] password) {
        if (password == null || password.length < MIN_LENGTH) {
            return TOO_SHORT;
        }
        boolean letter = false;
        boolean digit = false;
        for (char c : password) {
            letter |= Character.isLetter(c);
            digit |= Character.isDigit(c);
        }
        if (!letter) {
            return NO_LETTER;
        }
        return digit ? null : NO_DIGIT;
    }
}
