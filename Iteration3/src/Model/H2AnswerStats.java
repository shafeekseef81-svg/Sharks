package Model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.concurrent.Executor;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Answer statistics in the encrypted database (bonus B3, Learning Loop, part 3).
 *
 * <ul>
 *   <li><b>The game never waits:</b> {@link #record} only queues the answer; one background thread writes
 *       everything queued through one connection. A write that fails is dropped, never shown to the
 *       player.</li>
 *   <li><b>Each answer once:</b> one row per question and content, counted up by one per recorded answer.</li>
 *   <li><b>No mixing:</b> rows are keyed by the question's id <i>and</i> its {@link AnswerStat#fingerprint},
 *       so an edited question, or a new question that reuses a deleted id, starts from zero.</li>
 * </ul>
 * Owner: Mohamed Zereny.
 */
public final class H2AnswerStats implements AnswerLog, AnswerStatistics {

    /** How long a normal shutdown waits for answers still queued (NFR-04: closing must stay quick). */
    static final long SHUTDOWN_WAIT_MILLIS = 1000;

    private final SharksDatabase db;
    private final Executor writer;
    private final Queue<Pending> queue = new ConcurrentLinkedQueue<>();
    private final AtomicBoolean draining = new AtomicBoolean();

    /**
     * Writes on one background daemon thread, in the order the answers were given. On a normal shutdown of the
     * program, the answers still queued are written first, for at most {@link #SHUTDOWN_WAIT_MILLIS}.
     */
    public H2AnswerStats(SharksDatabase db) {
        this(db, backgroundWriter());
        Runtime.getRuntime().addShutdownHook(new Thread(this::finishWriting, "answer-statistics-shutdown"));
    }

    private static ExecutorService backgroundWriter() {
        return Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "answer-statistics");
            t.setDaemon(true);
            return t;
        });
    }

    /**
     * Stops taking answers and waits, for at most {@link #SHUTDOWN_WAIT_MILLIS}, until the queued ones are
     * written. Later answers are dropped without an error. Runs on a normal shutdown; tests call it directly.
     *
     * @return whether every queued answer was written in time
     */
    boolean finishWriting() {
        if (!(writer instanceof ExecutorService service)) {
            return true;
        }
        service.shutdown();
        try {
            return service.awaitTermination(SHUTDOWN_WAIT_MILLIS, TimeUnit.MILLISECONDS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** @param writer runs the writes; tests pass one that runs them at once */
    H2AnswerStats(SharksDatabase db, Executor writer) {
        this.db = Objects.requireNonNull(db, "db");
        this.writer = Objects.requireNonNull(writer, "writer");
    }

    @Override
    public void record(Question question, boolean correct) {
        queue.add(new Pending(question.id(), AnswerStat.fingerprint(question), correct));
        if (draining.compareAndSet(false, true)) {
            try {
                writer.execute(this::drain);
            } catch (RuntimeException rejected) {
                draining.set(false);                       // after shutdown: the answer is dropped, never an error
            }
        }
    }

    private record Pending(String id, String fingerprint, boolean correct) {
    }

    /** Writes every queued answer through one connection, so a burst costs one database open, not one each. */
    private void drain() {
        while (true) {
            try (Connection c = db.connect()) {
                for (Pending p = queue.poll(); p != null; p = queue.poll()) {
                    write(c, p);
                }
            } catch (SQLException | RuntimeException ignored) {
                queue.clear();                             // statistics are best effort (NFR-11)
            }
            draining.set(false);
            if (queue.isEmpty() || !draining.compareAndSet(false, true)) {
                return;                                    // nothing left, or another drain took over
            }
        }
    }

    private static void write(Connection c, Pending a) throws SQLException {
        int updated;
        try (PreparedStatement p = c.prepareStatement("UPDATE answer_stats SET answers = answers + 1, "
                + "correct = correct + ? WHERE question_id = ? AND fingerprint = ?")) {
            p.setInt(1, a.correct() ? 1 : 0);
            p.setString(2, a.id());
            p.setString(3, a.fingerprint());
            updated = p.executeUpdate();
        }
        if (updated == 0) {
            try (PreparedStatement p = c.prepareStatement("INSERT INTO answer_stats "
                    + "(question_id, fingerprint, answers, correct) VALUES (?, ?, 1, ?)")) {
                p.setString(1, a.id());
                p.setString(2, a.fingerprint());
                p.setInt(3, a.correct() ? 1 : 0);
                p.executeUpdate();
            }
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
