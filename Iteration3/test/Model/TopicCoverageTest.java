package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** The course coverage map of the question bank (bonus B3, part 2). Owner: Mohamed Zereny. */
class TopicCoverageTest {

    private final TopicCoverage course = TopicCoverage.of(CourseQuestions.all());

    @Test
    @DisplayName("B3: the course bank is counted per topic and level, and every question is counted once")
    void countsTheCourseBank() {
        assertEquals(6, course.count(CourseTopic.ARCHITECTURE, Difficulty.HARD));
        assertEquals(4, course.count(CourseTopic.REQUIREMENTS, Difficulty.EASY));
        assertEquals(1, course.count(CourseTopic.REVIEWS, Difficulty.HARD));
        assertEquals(12, course.total(CourseTopic.TESTING));
        int sum = 0;
        for (CourseTopic t : CourseTopic.values()) {
            sum += course.total(t);
        }
        assertEquals(CourseQuestions.all().size(), sum + course.total(null));
        assertEquals(0, course.total(null), "every course question has a topic");
    }

    @Test
    @DisplayName("B3: the empty cells are the gaps the team still has to fill, in topic order")
    void findsTheGaps() {
        assertEquals(List.of("Requirements - Hard", "Reviews and inspections - Easy",
                "Reviews and inspections - Medium", "Maintenance - Hard"), course.gaps());
        assertTrue(course.isGap(CourseTopic.REVIEWS, Difficulty.EASY));
        assertFalse(course.isGap(CourseTopic.TESTING, Difficulty.EASY));
    }

    @Test
    @DisplayName("B3: questions without a topic are counted apart and are not a gap")
    void untaggedQuestions() {
        List<Question> qs = new ArrayList<>(CourseQuestions.all());
        qs.add(new Question("Q-900", Difficulty.HARD, "No topic yet?", 0, "a", "b", "c", "d"));
        TopicCoverage c = TopicCoverage.of(qs);
        assertEquals(1, c.count(null, Difficulty.HARD));
        assertEquals(1, c.total(null));
        assertEquals(course.gaps(), c.gaps());
    }

    @Test
    @DisplayName("B3: an empty bank has every cell as a gap")
    void emptyBank() {
        assertEquals(CourseTopic.values().length * Difficulty.values().length, TopicCoverage.of(List.of()).gaps().size());
    }
}
