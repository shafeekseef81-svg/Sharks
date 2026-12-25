package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Bonus B18: what a finished match showed about the players' knowledge. It is counted from the match record, so
 * it needs no new state in the game and nothing in the database. It does not change the ranking. Owner: Mohamed
 * Zereny.
 *
 * @param hunters  the names of the "Bug Hunters": the most right answers, then the best rate; empty if nobody
 *                 answered anything right
 * @param right    how many questions each hunter answered right
 * @param asked    how many questions each hunter was asked
 * @param toReview the course topics missed most in the match, at most two
 */
public record LearningSummary(List<String> hunters, int right, int asked, List<CourseNotes.Topic> toReview) {

    /**
     * @param record a match
     * @return its summary, or empty when no question was answered (an Easy game has none)
     * @throws IllegalStateException if the record cannot be replayed
     */
    public static Optional<LearningSummary> of(MatchRecord record) {
        MatchReplayer replay = new MatchReplayer(record);
        Map<PlayerColor, String> names = new EnumMap<>(PlayerColor.class);
        record.settings().players().forEach(p -> names.put(p.color(), p.name()));
        Map<String, int[]> tallies = new LinkedHashMap<>();           // name -> {right, asked}
        Map<CourseNotes.Topic, Integer> missed = new EnumMap<>(CourseNotes.Topic.class);
        for (int n = 1; n <= replay.stepCount(); n++) {
            MatchReplayer.Step step = replay.step(n);
            QuestionResult answer = step.answer();
            if (answer == null) {
                continue;
            }
            int[] tally = tallies.computeIfAbsent(names.get(step.player()), k -> new int[2]);
            tally[1]++;
            if (answer.correct()) {
                tally[0]++;
            } else {
                CourseNotes.of(answer.question()).ifPresent(note -> missed.merge(note.topic(), 1, Integer::sum));
            }
        }
        return tallies.isEmpty() ? Optional.empty() : Optional.of(from(tallies, missed));
    }

    /** Picks the hunters and the topics from the counts; separate so ties can be tested directly. */
    static LearningSummary from(Map<String, int[]> tallies, Map<CourseNotes.Topic, Integer> missed) {
        int right = tallies.values().stream().mapToInt(t -> t[0]).max().orElse(0);
        int asked = tallies.values().stream().filter(t -> t[0] == right).mapToInt(t -> t[1]).min().orElse(0);
        List<String> hunters = right == 0 ? List.of() : tallies.entrySet().stream()
                .filter(e -> e.getValue()[0] == right && e.getValue()[1] == asked).map(Map.Entry::getKey).toList();
        List<CourseNotes.Topic> topics = new ArrayList<>(missed.keySet());
        topics.sort(Comparator.<CourseNotes.Topic>comparingInt(missed::get).reversed()
                .thenComparing(Comparator.naturalOrder()));
        return new LearningSummary(hunters, right, asked,
                List.copyOf(topics.subList(0, Math.min(2, topics.size()))));
    }
}
