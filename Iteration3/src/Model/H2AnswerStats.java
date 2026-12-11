package Model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * Answer statistics in the encrypted database (bonus B3, Learning Loop, part 3).
 *
 * <ul>
 *   <li><b>The game never waits:</b> {@link #record} only hands the answer to one background thread, which
 *       writes it; a write that fails is dropped, never shown to the player.</li>
 *   <li><b>Each answer once:</b> one row per question and content, counted up by one per recorded answer.</li>
 *   <li><b>No mixing:</b> rows are keyed by the question's id <i>and</i> its {@link AnswerStat#fingerprint},
 *       so an edited question, or a new question that reuses a deleted id, starts from zero.</li>
 * </ul>
 * Owner: Mohamed Zereny.
 */
public final class H2AnswerStats implements AnswerLog, AnswerStatistics {

    private final SharksDatabase db;
    private final Executor writer;

    /** Writes on one background daemon thread, in the order the answers were given. */
    public H2AnswerStats(SharksDatabase db) {
        this(db, Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "answer-statistics");
            t.setDaemon(true);
            return t;
        }));
    }

    /** @param writer runs the writes; tests pass one that runs them at once */
    H2AnswerStats(SharksDatabase db, Executor writer) {
        this.db = Objects.requireNonNull(db, "db");
        this.writer = Objects.requireNonNull(writer, "writer");
    }

    @Override
    public void record(Question question, boolean correct) {
        String id = question.id();
        String fingerprint = AnswerStat.fingerprint(question);
        try {
            writer.execute(() -> write(id, fingerprint, correct));
        } catch (RuntimeException ignored) {
            // a rejected task loses one statistic, never the answer
        }
    }

    private void write(String id, String fingerprint, boolean correct) {
        try (Connection c = db.connect()) {
            int updated;
            try (PreparedStatement p = c.prepareStatement("UPDATE answer_stats SET answers = answers + 1, "
                    + "correct = correct + ? WHERE question_id = ? AND fingerprint = ?")) {
                p.setInt(1, correct ? 1 : 0);
                p.setString(2, id);
                p.setString(3, fingerprint);
                updated = p.executeUpdate();
            }
            if (updated == 0) {
                try (PreparedStatement p = c.prepareStatement("INSERT INTO answer_stats "
                        + "(question_id, fingerprint, answers, correct) VALUES (?, ?, 1, ?)")) {
                    p.setString(1, id);
                    p.setString(2, fingerprint);
                    p.setInt(3, correct ? 1 : 0);
                    p.executeUpdate();
                }
            }
        } catch (SQLException | RuntimeException ignored) {
            // statistics are best effort (NFR-11): the game goes on without this one
        }
    }

    @Override
    public Map<String, AnswerStat> forQuestions(List<Question> questions) {
        Map<String, AnswerStat> stats = new HashMap<>();
        try (Connection c = db.connect();
             PreparedStatement p = c.prepareStatement("SELECT answers, correct FROM answer_stats "
                     + "WHERE question_id = ? AND fingerprint = ?")) {
            for (Question q : questions) {
                p.setString(1, q.id());
                p.setString(2, AnswerStat.fingerprint(q));
                try (ResultSet r = p.executeQuery()) {
                    stats.put(q.id(), r.next() ? new AnswerStat(r.getInt(1), r.getInt(2)) : AnswerStat.NONE);
                }
            }
            return stats;
        } catch (SQLException e) {
            throw new DataStoreException("The answer statistics could not be read", e);
        }
    }
}
