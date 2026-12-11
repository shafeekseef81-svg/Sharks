package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Answer statistics and their review suggestions (bonus B3, Learning Loop, part 3). Owner: Mohamed Zereny. */
class AnswerStatisticsTest {

    private record Logged(String id, boolean correct) {
    }

    @Test
    @DisplayName("B3: every judged answer is logged once, with whether it was correct; No Answer counts as wrong")
    void judgingLogsEachAnswerOnce() {
        List<Logged> log = new ArrayList<>();
        QuestionBank bank = QuestionBank.ofCourseQuestions().withAnswerLog((q, ok) -> log.add(new Logged(q.id(), ok)));
        QuestionFactory easy = QuestionFactory.forBank(bank, new Random(3)).get(Difficulty.EASY);
        Question q = easy.ask();
        easy.judge(q, q.correctIndex());
        easy.judge(q, (q.correctIndex() + 1) % 4);
        easy.judge(q, QuestionResult.NO_ANSWER);
        assertEquals(List.of(new Logged(q.id(), true), new Logged(q.id(), false), new Logged(q.id(), false)), log);
    }

    @Test
    @DisplayName("B3: a failing log never changes or stops the game's judgement")
    void aFailingLogIsIgnored() {
        QuestionBank bank = QuestionBank.ofCourseQuestions().withAnswerLog((q, ok) -> {
            throw new IllegalStateException("database gone");
        });
        QuestionFactory hard = QuestionFactory.forBank(bank, new Random(3)).get(Difficulty.HARD);
        Question q = hard.ask();
        QuestionResult r = hard.judge(q, q.correctIndex());
        assertTrue(r.correct());
        assertEquals(q.steps(), r.steps());
    }

    @Test
    @DisplayName("B3: a bank without a log records nothing, and withAnswerLog keeps the same questions")
    void theDefaultBankHasNoLog() {
        QuestionBank plain = QuestionBank.ofCourseQuestions();
        assertSame(AnswerLog.NONE, plain.answerLog());
        QuestionBank logged = plain.withAnswerLog((q, ok) -> { });
        assertEquals(plain.all(), logged.all());
        assertEquals(plain.byLevel(Difficulty.MEDIUM), logged.byLevel(Difficulty.MEDIUM));
    }

    @Test
    @DisplayName("B3: the rate is correct answers over answers; no answers means no rate")
    void rates() {
        assertEquals(0.75, new AnswerStat(8, 6).correctRate(), 1e-9);
        assertEquals("75% of 8", new AnswerStat(8, 6).summary());
        assertEquals("-", AnswerStat.NONE.summary());
    }

    @Test
    @DisplayName("B3: a suggestion needs at least 10 answers (boundary 9 / 10)")
    void suggestionsNeedEnoughAnswers() {
        assertNull(Calibration.suggestion(Difficulty.EASY, new AnswerStat(9, 0)), "9 answers are too few to judge");
        assertNotNull(Calibration.suggestion(Difficulty.EASY, new AnswerStat(10, 0)));
    }

    @Test
    @DisplayName("B3: review suggestions at the boundaries of every level, never an automatic change")
    void suggestionBoundaries() {
        // Easy: under 40% correct
        assertNotNull(Calibration.suggestion(Difficulty.EASY, new AnswerStat(10, 3)));
        assertNull(Calibration.suggestion(Difficulty.EASY, new AnswerStat(10, 4)));
        // Medium: under 20% or over 95% correct
        assertNotNull(Calibration.suggestion(Difficulty.MEDIUM, new AnswerStat(10, 1)));
        assertNull(Calibration.suggestion(Difficulty.MEDIUM, new AnswerStat(10, 2)));
        assertNull(Calibration.suggestion(Difficulty.MEDIUM, new AnswerStat(20, 19)));
        assertNotNull(Calibration.suggestion(Difficulty.MEDIUM, new AnswerStat(20, 20)));
        // Hard: over 90% correct
        assertNull(Calibration.suggestion(Difficulty.HARD, new AnswerStat(10, 9)));
        assertNotNull(Calibration.suggestion(Difficulty.HARD, new AnswerStat(10, 10)));
        assertTrue(Calibration.suggestion(Difficulty.HARD, new AnswerStat(10, 10)).startsWith("Suggestion:"),
                "worded as a suggestion for the administrator");
    }

    @Test
    @DisplayName("B3: statistics belong to the question's content, so an edit or a reused id starts afresh")
    void fingerprints() {
        Question q = CourseQuestions.all().get(0);
        assertEquals(AnswerStat.fingerprint(q), AnswerStat.fingerprint(q.withNotes(null, "")),
                "notes do not change what the player answers");
        Question edited = new Question(q.id(), q.level(), q.text() + " (edited)", q.answers(), q.correctIndex());
        assertTrue(!AnswerStat.fingerprint(q).equals(AnswerStat.fingerprint(edited)));
        Question otherCorrect = new Question(q.id(), q.level(), q.text(), q.answers(), (q.correctIndex() + 1) % 4);
        assertTrue(!AnswerStat.fingerprint(q).equals(AnswerStat.fingerprint(otherCorrect)));
    }
}
