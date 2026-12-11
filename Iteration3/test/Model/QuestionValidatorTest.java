package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;


import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * T3-04 FR-58: the question form is checked field by field, with the same rules as {@link Question}, so a form
 * that passes always makes a valid question and the administrator sees exactly which field to fix.
 */
class QuestionValidatorTest {

    private static final String[] GOOD = {"Corrective", "Adaptive", "Perfective", "Preventive"};

    private static QuestionValidator.Result check(String text, String[] answers, int correct, Difficulty level) {
        return QuestionValidator.validate(text, answers, correct, level);
    }

    @Test
    @DisplayName("FR-58: a complete form is valid and makes the question, with the spaces around each field trimmed")
    void aCompleteFormMakesTheQuestion() {
        QuestionValidator.Result r = check("  Which type fixes bugs?  ",
                new String[] {" Corrective ", "Adaptive", "Perfective", "Preventive"}, 0, Difficulty.EASY);
        assertTrue(r.isValid());
        Question q = r.toQuestion("Q-037");
        assertEquals(new Question("Q-037", Difficulty.EASY, "Which type fixes bugs?", 0, GOOD), q);
    }

    @Test
    @DisplayName("FR-58: an empty form gets a message on every field")
    void anEmptyFormMarksEveryField() {
        QuestionValidator.Result r = check(" ", new String[] {"", " ", null, ""}, -1, null);
        assertFalse(r.isValid());
        assertNotNull(r.levelError());
        assertNotNull(r.textError());
        assertNotNull(r.correctError());
        for (int i = 0; i < Question.ANSWER_COUNT; i++) {
            assertNotNull(r.answerErrors().get(i), "answer " + i);
        }
    }

    @Test
    @DisplayName("FR-58: only the field that is wrong gets a message")
    void onlyTheWrongFieldIsMarked() {
        QuestionValidator.Result r = check("Which type fixes bugs?",
                new String[] {"Corrective", "", "Perfective", "Preventive"}, 0, Difficulty.EASY);
        assertFalse(r.isValid());
        assertNull(r.levelError());
        assertNull(r.textError());
        assertNull(r.correctError());
        assertEquals(java.util.Arrays.asList(null, "Enter answer B.", null, null), r.answerErrors());
    }

    @Test
    @DisplayName("FR-34: a repeated answer is marked on the later copy, naming the first (spaces and case ignored)")
    void aRepeatedAnswerIsMarked() {
        QuestionValidator.Result r = check("Which type fixes bugs?",
                new String[] {"Corrective", "Adaptive", " adaptive ", "Preventive"}, 0, Difficulty.EASY);
        assertFalse(r.isValid());
        assertEquals(java.util.Arrays.asList(null, null, "Same as answer B.", null), r.answerErrors());
    }

    @Test
    @DisplayName("FR-58: the correct answer must be chosen; only 0 to 3 count (boundaries -1, 0, 3, 4)")
    void theCorrectAnswerBoundaries() {
        assertNotNull(check("Q?", GOOD, -1, Difficulty.HARD).correctError());
        assertNull(check("Q?", GOOD, 0, Difficulty.HARD).correctError());
        assertNull(check("Q?", GOOD, 3, Difficulty.HARD).correctError());
        assertNotNull(check("Q?", GOOD, 4, Difficulty.HARD).correctError());
    }

    @Test
    @DisplayName("FR-58: the text may be up to 600 characters and each answer up to 120 (boundaries)")
    void lengthBoundaries() {
        String[] long120 = {"a".repeat(120), "b", "c", "d"};
        String[] long121 = {"a".repeat(121), "b", "c", "d"};
        assertTrue(check("q".repeat(QuestionValidator.MAX_TEXT), GOOD, 0, Difficulty.EASY).isValid());
        assertNotNull(check("q".repeat(QuestionValidator.MAX_TEXT + 1), GOOD, 0, Difficulty.EASY).textError());
        assertTrue(check("Q?", long120, 0, Difficulty.EASY).isValid());
        assertNotNull(check("Q?", long121, 0, Difficulty.EASY).answerErrors().get(0));
    }

    @Test
    @DisplayName("A form that is not valid cannot make a question")
    void anInvalidFormMakesNoQuestion() {
        QuestionValidator.Result r = check("", GOOD, 0, Difficulty.EASY);
        assertThrows(IllegalStateException.class, () -> r.toQuestion("Q-037"));
    }

    @Test
    @DisplayName("Every course question passes the form check unchanged (the rules agree with Question)")
    void everyCourseQuestionPasses() {
        for (Question q : CourseQuestions.all()) {
            QuestionValidator.Result r = check(q.text(), q.answers().toArray(String[]::new), q.correctIndex(),
                    q.level());
            assertTrue(r.isValid(), q.id() + ": " + r);
            assertEquals(q.withNotes(null, ""), r.toQuestion(q.id()), "the form fields make the same question; "
                    + "the notes (bonus B3) are checked on their own");
        }
    }
}
