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
    @DisplayName("FR-56, T3-08: 39 questions (SRS minimum 30), 13 of each level, ids Q-001..Q-039 each used once")
    void thirtyNineBalancedQuestionsWithUniqueIds() {
        assertEquals(39, all.size());
        for (Difficulty level : Difficulty.values()) {
            assertEquals(13, all.stream().filter(q -> q.level() == level).count(), level.label());
        }
        Set<String> ids = new HashSet<>();
        for (int i = 0; i < all.size(); i++) {
            assertTrue(ids.add(all.get(i).id()), "repeated id " + all.get(i).id());
        }
        for (int n = 1; n <= 39; n++) {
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

    private Question byId(String id) {
        return all.stream().filter(q -> q.id().equals(id)).findFirst().orElseThrow();
    }
}
