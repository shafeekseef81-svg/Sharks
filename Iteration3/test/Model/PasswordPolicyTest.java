package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests of {@link PasswordPolicy}: at least 8 characters, including a letter and a digit (SRS NFR-16).
 * Boundary values for the length (7, 8, 9) and one test per equivalence class of the content.
 *
 * <p>Owner: Mohamed Zereny (T3-03).
 */
class PasswordPolicyTest {

    @Test
    @DisplayName("NFR-16 boundary: 7 characters are too short")
    void sevenCharactersAreTooShort() {
        assertEquals(PasswordPolicy.TOO_SHORT, PasswordPolicy.problem("abcdef1".toCharArray()));
    }

    @Test
    @DisplayName("NFR-16 boundary: exactly 8 characters with a letter and a digit are accepted")
    void eightCharactersAreAccepted() {
        assertNull(PasswordPolicy.problem("abcdefg1".toCharArray()));
    }

    @Test
    @DisplayName("NFR-16 boundary: 9 characters are accepted")
    void nineCharactersAreAccepted() {
        assertNull(PasswordPolicy.problem("1bcdefghi".toCharArray()));
    }

    @Test
    @DisplayName("NFR-16: a password without a digit is rejected")
    void aPasswordWithoutADigitIsRejected() {
        assertEquals(PasswordPolicy.NO_DIGIT, PasswordPolicy.problem("abcdefgh".toCharArray()));
    }

    @Test
    @DisplayName("NFR-16: a password without a letter is rejected")
    void aPasswordWithoutALetterIsRejected() {
        assertEquals(PasswordPolicy.NO_LETTER, PasswordPolicy.problem("12345678".toCharArray()));
    }

    @Test
    @DisplayName("NFR-16: symbols are allowed but count as neither a letter nor a digit")
    void symbolsAreAllowedButDoNotCount() {
        assertEquals(PasswordPolicy.NO_LETTER, PasswordPolicy.problem("1!@#$%^&".toCharArray()));
        assertNull(PasswordPolicy.problem("a1!@#$%^".toCharArray()));
    }

    @Test
    @DisplayName("NFR-11: a missing or empty password is rejected, not thrown")
    void aMissingPasswordIsRejected() {
        assertEquals(PasswordPolicy.TOO_SHORT, PasswordPolicy.problem(null));
        assertEquals(PasswordPolicy.TOO_SHORT, PasswordPolicy.problem(new char[0]));
    }
}
