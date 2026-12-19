package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The seed question bank (T2-08, T3-08; SRS FR-34, FR-56, FR-58). Owner: Mohamed Zereny. */
class CourseQuestionsTest {

    private final List<Question> all = CourseQuestions.all();

    @Test
    @DisplayName("FR-56, T3-08: 45 questions (SRS minimum 30, Assignment 6 minimum 40), 15 of each level, ids Q-001..Q-045 each used once")
    void balancedQuestionsWithUniqueIds() {
        assertEquals(45, all.size());
        for (Difficulty level : Difficulty.values()) {
            assertEquals(15, all.stream().filter(q -> q.level() == level).count(), level.label());
        }
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < all.size(); i++) {
            assertTrue(ids.add(all.get(i).id()), "repeated id " + all.get(i).id());
        }
        for (int n = 1; n <= 45; n++) {
            assertTrue(ids.contains(String.format("Q-%03d", n)), "missing Q-" + n);
        }
    }

    @Test
    @DisplayName("FR-58: every question has four distinct answers, exactly one correct, and a unique text")
    void everyQuestionIsWellFormed() {
        Set<String> texts = new HashSet<>();
        for (Question q : all) {
            assertEquals(4, q.answers().size(), q.id());
            Set<String> distinct = new HashSet<>();
            q.answers().forEach(a -> distinct.add(a.trim().toLowerCase(Locale.ROOT)));
            assertEquals(4, distinct.size(), q.id() + ": answers must differ");
            assertTrue(q.correctIndex() >= 0 && q.correctIndex() < 4, q.id() + ": one correct answer");
            assertTrue(texts.add(q.text().trim().toLowerCase(Locale.ROOT)), q.id() + ": repeated question text");
            assertTrue(QuestionValidator.validate(q.text(), q.answers().toArray(String[]::new), q.correctIndex(),
                    q.level()).isValid(), q.id() + " passes the administrator form rules");
        }
    }

    @Test
    @DisplayName("T3-08: the three new questions have the correct answers Mohamed specified")
    void theT308QuestionsHaveTheirCorrectAnswers() {
        assertEquals("Corrective maintenance", byId("Q-037").correctAnswer());
        assertEquals(Difficulty.EASY, byId("Q-037").level());
        assertEquals("Regression testing", byId("Q-038").correctAnswer());
        assertEquals(Difficulty.MEDIUM, byId("Q-038").level());
        assertEquals("Moderator", byId("Q-039").correctAnswer());
        assertEquals(Difficulty.HARD, byId("Q-039").level());
    }

    @Test
    @DisplayName("T3-08: Shafeek's three questions have the correct answers he specified, never the longest answer")
    void shafeeksT308QuestionsHaveTheirCorrectAnswers() {
        assertEquals("To find defects early, before testing", byId("Q-040").correctAnswer());
        assertEquals(Difficulty.EASY, byId("Q-040").level());
        assertEquals("Ethnography: observing the clerks at work", byId("Q-041").correctAnswer());
        assertEquals(Difficulty.MEDIUM, byId("Q-041").level());
        assertEquals("Software requirements and system testing", byId("Q-042").correctAnswer());
        assertEquals(Difficulty.HARD, byId("Q-042").level());
        for (String id : new String[] {"Q-040", "Q-041", "Q-042"}) {
            Question q = byId(id);
            int longest = q.answers().stream().mapToInt(String::length).max().orElseThrow();
            assertTrue(q.correctAnswer().length() < longest, id + ": the correct answer must not be the longest");
        }
    }

    @Test
    @DisplayName("T3-08: Rakan's three questions have the correct answers he specified, never the longest answer")
    void rakansT308QuestionsHaveTheirCorrectAnswers() {
        assertEquals("To the layer directly above it", byId("Q-043").correctAnswer());
        assertEquals(Difficulty.EASY, byId("Q-043").level());
        assertEquals("The author", byId("Q-044").correctAnswer());
        assertEquals(Difficulty.MEDIUM, byId("Q-044").level());
        assertEquals("Users report a defect in one function", byId("Q-045").correctAnswer());
        assertEquals(Difficulty.HARD, byId("Q-045").level());
        for (String id : new String[] {"Q-043", "Q-044", "Q-045"}) {
            Question q = byId(id);
            int longest = q.answers().stream().mapToInt(String::length).max().orElseThrow();
            assertTrue(q.correctAnswer().length() < longest, id + ": the correct answer must not be the longest");
        }
    }

    private Question byId(String id) {
        return all.stream().filter(q -> q.id().equals(id)).findFirst().orElseThrow();
    }
}
