package Model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * How many questions the bank has for every course topic and level (bonus B3, Learning Loop, part 2). A cell
 * with no question is a gap: players of that level never meet that topic. Questions without a topic are
 * counted apart. Immutable; computed from the questions alone. Owner: Mohamed Zereny.
 */
public final class TopicCoverage {

    private final Map<CourseTopic, int[]> counts = new EnumMap<>(CourseTopic.class);
    private final int[] untagged = new int[Difficulty.values().length];

    private TopicCoverage(List<Question> questions) {
        for (CourseTopic t : CourseTopic.values()) {
            counts.put(t, new int[Difficulty.values().length]);
        }
        for (Question q : questions) {
            int[] row = q.topic() == null ? untagged : counts.get(q.topic());
            row[q.level().ordinal()]++;
        }
    }

    /** @param questions the bank, for example the questions in the database */
    public static TopicCoverage of(List<Question> questions) {
        return new TopicCoverage(questions);
    }

    /**
     * @param topic a topic, or null for the questions without one
     * @return the number of questions of that topic and level
     */
    public int count(CourseTopic topic, Difficulty level) {
        return (topic == null ? untagged : counts.get(topic))[level.ordinal()];
    }

    /** @param topic a topic, or null for the questions without one */
    public int total(CourseTopic topic) {
        int sum = 0;
        for (int n : topic == null ? untagged : counts.get(topic)) {
            sum += n;
        }
        return sum;
    }

    /** @return whether no question covers this topic at this level */
    public boolean isGap(CourseTopic topic, Difficulty level) {
        return count(topic, level) == 0;
    }

    /** @return the gaps as "Topic - Level", in topic order and then level order */
    public List<String> gaps() {
        List<String> gaps = new ArrayList<>();
        for (CourseTopic t : CourseTopic.values()) {
            for (Difficulty d : Difficulty.values()) {
                if (isGap(t, d)) {
                    gaps.add(t.label() + " - " + d.label());
                }
            }
        }
        return gaps;
    }
}
