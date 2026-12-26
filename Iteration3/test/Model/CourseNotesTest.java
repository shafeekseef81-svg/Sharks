package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** B18: every course question explains its answer, and an edited question never shows a stale one. */
class CourseNotesTest {

    @Test
    @DisplayName("All course questions have a topic and a short explanation, also after a database round trip")
    void everyCourseQuestionHasANote(@TempDir Path folder) {
        List<Question> stored = new H2QuestionRepository(new SharksDatabase(folder), CourseQuestions.all()).loadAll();
        assertEquals(45, stored.size());
        EnumSet<CourseNotes.Topic> topics = EnumSet.noneOf(CourseNotes.Topic.class);
        for (Question question : stored) {
            CourseNotes.Note note = CourseNotes.of(question).orElseThrow(
                    () -> new AssertionError("no note for " + question.id()));
            assertTrue(note.why().length() >= 40 && note.why().length() <= 260,
                    question.id() + " is " + note.why().length() + " characters; the card has room for 40 to 260");
            topics.add(note.topic());
        }
        assertEquals(EnumSet.allOf(CourseNotes.Topic.class), topics);
    }

    @Test
    @DisplayName("A question whose text, answers or correct answer changed, or a new one, has no explanation")
    void anEditedQuestionHasNoNote() {
        Question q = CourseQuestions.all().get(0);
        List<String> answers = new ArrayList<>(q.answers());
        answers.set(3, "Something else");
        List<Question> changed = List.of(
                new Question(q.id(), q.level(), q.text() + "?", q.answers(), q.correctIndex()),
                new Question(q.id(), q.level(), q.text(), answers, q.correctIndex()),
                new Question(q.id(), q.level(), q.text(), q.answers(), (q.correctIndex() + 1) % 4),
                new Question("Q-999", q.level(), q.text(), q.answers(), q.correctIndex()));
        for (Question c : changed) {
            assertTrue(CourseNotes.of(c).isEmpty(), c.toString());
        }
        Difficulty other = q.level() == Difficulty.HARD ? Difficulty.EASY : Difficulty.HARD;
        assertTrue(CourseNotes.of(new Question(q.id(), other, q.text(), q.answers(), q.correctIndex())).isPresent(),
                "moving a question to another level does not change why its answer is right");
    }
}
