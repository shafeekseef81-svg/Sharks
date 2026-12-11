package Model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The answer-key audit for administrators (bonus B5, a follow-up to the Learning Loop). Owner: Mohamed Zereny. */
class AnswerKeyAuditTest {

    private static String x(int n) {
        return "x".repeat(n);
    }

    @Test
    @DisplayName("B5: a correct answer at least 1.25 times as long as every other gets a review suggestion "
            + "(boundary 1.25 / just under)")
    void theLengthBoundary() {
        assertNotNull(AnswerKeyAudit.lengthSuggestion(List.of(x(25), x(20), x(5), x(5)), 0), "25 / 20 = 1.25");
        assertNull(AnswerKeyAudit.lengthSuggestion(List.of(x(24), x(20), x(5), x(5)), 0), "24 / 20 = 1.2");
        assertTrue(AnswerKeyAudit.lengthSuggestion(List.of(x(5), x(5), x(40), x(5)), 2).startsWith("Suggestion:"),
                "worded as a suggestion, not as a defect");
    }

    @Test
    @DisplayName("B5: no suggestion when the correct answer is not the longest, shares the longest length, "
            + "or answers are missing")
    void noSuggestion() {
        assertNull(AnswerKeyAudit.lengthSuggestion(List.of(x(40), x(5), x(5), x(5)), 1), "another one is longest");
        assertNull(AnswerKeyAudit.lengthSuggestion(List.of(x(40), x(40), x(5), x(5)), 0), "a tie gives nothing away");
        assertNull(AnswerKeyAudit.lengthSuggestion(List.of(x(40), "", "", ""), 0), "an unfinished form");
        assertNull(AnswerKeyAudit.lengthSuggestion(List.of(x(40), x(5), x(5), x(5)), -1), "no correct answer yet");
        assertNull(AnswerKeyAudit.lengthSuggestion(List.of(x(40), x(5)), 0), "not four answers");
        assertEquals(AnswerKeyAudit.lengthSuggestion(List.of("  " + x(25) + "  ", x(20), "a", "b"), 0),
                AnswerKeyAudit.lengthSuggestion(List.of(x(25), x(20), "a", "b"), 0), "spaces around do not count");
    }

    @Test
    @DisplayName("B5: the report of the 39 course questions: correct answers stored at A/B/C/D = 14/15/8/2")
    void theCourseBank() {
        List<Question> bank = CourseQuestions.all();
        AnswerKeyAudit.Report report = AnswerKeyAudit.of(bank);
        assertArrayEquals(new int[] {14, 15, 8, 2}, report.correctAt());
        assertEquals("A 14 · B 15 · C 8 · D 2", report.positions());
        for (Question q : bank) {
            assertEquals(AnswerKeyAudit.lengthSuggestion(q.answers(), q.correctIndex()) != null,
                    report.flagged().contains(q.id()), q.id());
        }
    }

    @Test
    @DisplayName("B5: the audit only reads: the questions are the same afterwards")
    void theAuditChangesNothing() {
        List<Question> before = new ArrayList<>(CourseQuestions.all());
        List<Question> input = new ArrayList<>(before);
        AnswerKeyAudit.of(input);
        assertEquals(before, input);
    }
}
