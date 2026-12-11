package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The Learning Loop notes of a question: its course topic and its "why" explanation (bonus B3). */
class QuestionNotesTest {

    private static final Question PLAIN = new Question("Q-100", Difficulty.EASY, "What is a unit test?", 1,
            "A system test", "A test of one small part", "A load test", "A review");

    @Test
    @DisplayName("B3: the existing constructors make a question without notes, so all callers keep working")
    void existingConstructorsHaveNoNotes() {
        assertNull(PLAIN.topic());
        assertEquals("", PLAIN.explanation());
        assertFalse(PLAIN.hasExplanation());
        Question canonical = new Question("Q-100", Difficulty.EASY, "What is a unit test?", PLAIN.answers(), 1);
        assertEquals(PLAIN, canonical, "the five-part constructor still exists and gives the same question");
    }

    @Test
    @DisplayName("B3: withNotes keeps the question and adds a topic and a trimmed explanation")
    void withNotesAddsOnlyTheNotes() {
        Question noted = PLAIN.withNotes(CourseTopic.TESTING, "  It checks one unit in isolation.  ");
        assertEquals(CourseTopic.TESTING, noted.topic());
        assertEquals("It checks one unit in isolation.", noted.explanation());
        assertTrue(noted.hasExplanation());
        assertEquals(List.of(PLAIN.id(), PLAIN.level(), PLAIN.text(), PLAIN.answers(), PLAIN.correctIndex()),
                List.of(noted.id(), noted.level(), noted.text(), noted.answers(), noted.correctIndex()));
        assertNotEquals(PLAIN, noted, "the notes are part of the question");
        assertEquals("", PLAIN.withNotes(null, null).explanation(), "no explanation is an empty one");
        assertEquals("", PLAIN.withNotes(null, "   ").explanation());
    }

    @Test
    @DisplayName("B3: an explanation may be empty or up to 300 characters")
    void explanationLength() {
        assertNull(QuestionValidator.explanationError(null));
        assertNull(QuestionValidator.explanationError(""));
        assertNull(QuestionValidator.explanationError("x".repeat(QuestionValidator.MAX_EXPLANATION)));
        assertEquals("The explanation is 301 characters long; at most 300 are allowed.",
                QuestionValidator.explanationError("x".repeat(QuestionValidator.MAX_EXPLANATION + 1)));
        assertNull(QuestionValidator.explanationError("  " + "x".repeat(300) + "  "), "it is measured trimmed");
    }

    @Test
    @DisplayName("B3: the six course topics of the brief have readable labels and are found by their name")
    void topics() {
        assertEquals(6, CourseTopic.values().length);
        assertEquals("Testing and QA", CourseTopic.TESTING.label());
        assertEquals(CourseTopic.MAINTENANCE, CourseTopic.fromName("MAINTENANCE"));
        assertNull(CourseTopic.fromName(null));
        assertNull(CourseTopic.fromName("NO_SUCH_TOPIC"), "an unknown stored name is treated as no topic");
    }

    @Test
    @DisplayName("B3: every course question has a topic and an explanation within the limit")
    void everyCourseQuestionHasNotes() {
        for (Question q : CourseQuestions.all()) {
            assertTrue(q.topic() != null, q.id() + " has a topic");
            assertTrue(q.hasExplanation(), q.id() + " has an explanation");
            assertNull(QuestionValidator.explanationError(q.explanation()), q.id());
        }
    }
}
