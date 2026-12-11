package Model;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * The questions in the encrypted H2 database (T3-01, FR-64). On first use an empty database is seeded with
 * {@code seed}, in one transaction. Every statement is a {@link PreparedStatement}, so text an administrator
 * types can never change the SQL.
 */
public final class H2QuestionRepository implements QuestionRepository {

    private static final String COLUMNS = "id, level, text, a, b, c, d, correct, topic, explanation";
    private static final String VALUES = "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";

    private final SharksDatabase db;
    private final List<Question> seed;
    private boolean seeded;

    /**
     * @param db   the database file
     * @param seed the questions an empty database starts with (the course questions)
     */
    public H2QuestionRepository(SharksDatabase db, List<Question> seed) {
        this.db = Objects.requireNonNull(db, "db");
        this.seed = List.copyOf(seed);
    }

    @Override
    public List<Question> loadAll() {
        try (Connection c = connect(); Statement s = c.createStatement();
             ResultSet r = s.executeQuery("SELECT " + COLUMNS + " FROM questions ORDER BY id")) {
            List<Question> all = new ArrayList<>();
            while (r.next()) {
                all.add(new Question(r.getString("id"), Difficulty.valueOf(r.getString("level")), r.getString("text"),
                        List.of(r.getString("a"), r.getString("b"), r.getString("c"), r.getString("d")),
                        r.getInt("correct"), CourseTopic.fromName(r.getString("topic")), r.getString("explanation")));
            }
            return all;
        } catch (SQLException e) {
            throw new DataStoreException("The questions could not be read", e);
        }
    }

    @Override
    public void save(Question question) {
        Objects.requireNonNull(question, "question");
        try (Connection c = connect();
             PreparedStatement p = c.prepareStatement("MERGE INTO questions (" + COLUMNS + ") KEY(id) " + VALUES)) {
            bind(p, question);
            p.executeUpdate();
        } catch (SQLException e) {
            throw new DataStoreException("Question " + question.id() + " could not be saved", e);
        }
    }

    @Override
    public void delete(String id) {
        try (Connection c = connect()) {
            c.setAutoCommit(false);
            try {
                int count;
                try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM questions")) {
                    r.next();
                    count = r.getInt(1);
                }
                if (count <= QuestionBank.MINIMUM_QUESTIONS) {
                    throw new IllegalStateException("A question cannot be deleted: the game needs at least "
                            + QuestionBank.MINIMUM_QUESTIONS + " questions.");
                }
                refuseTheLastOfItsLevel(c, id);
                int deleted;
                try (PreparedStatement p = c.prepareStatement("DELETE FROM questions WHERE id = ?")) {
                    p.setString(1, id);
                    deleted = p.executeUpdate();
                }
                if (deleted == 0) {
                    throw new IllegalArgumentException("There is no question " + id);
                }
                c.commit();
            } catch (SQLException | RuntimeException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw new DataStoreException("Question " + id + " could not be deleted", e);
        }
    }

    /**
     * FR-34: every level keeps at least one question, or a game of that level could not ask one and would not
     * start.
     */
    private static void refuseTheLastOfItsLevel(Connection c, String id) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("SELECT level, (SELECT COUNT(*) FROM questions q "
                + "WHERE q.level = questions.level) FROM questions WHERE id = ?")) {
            p.setString(1, id);
            try (ResultSet r = p.executeQuery()) {
                if (r.next() && r.getInt(2) <= 1) {
                    String level = Difficulty.valueOf(r.getString(1)).label();
                    throw new IllegalStateException("Question " + id + " is the last " + level + " question. Every "
                            + "level needs at least one; add another " + level + " question first.");
                }
            }
        }
    }

    @Override
    public String nextId() {
        int highest = 0;
        for (Question q : loadAll()) {
            String digits = q.id().replaceFirst("^Q-", "");
            if (!digits.isEmpty() && digits.chars().allMatch(Character::isDigit)) {
                highest = Math.max(highest, Integer.parseInt(digits));
            }
        }
        return String.format("Q-%03d", highest + 1);
    }

    /** A connection to a database that has been seeded. */
    private Connection connect() throws SQLException {
        Connection c = db.connect();
        if (!seeded) {
            try {
                seedIfEmpty(c);
            } catch (SQLException e) {
                c.close();
                throw e;
            }
            seeded = true;
        }
        return c;
    }

    private void seedIfEmpty(Connection c) throws SQLException {
        try (Statement s = c.createStatement(); ResultSet r = s.executeQuery("SELECT COUNT(*) FROM questions")) {
            r.next();
            if (r.getInt(1) > 0) {
                addSeedNotes(c);
                return;
            }
        }
        c.setAutoCommit(false);
        try (PreparedStatement p = c.prepareStatement("INSERT INTO questions (" + COLUMNS + ") " + VALUES)) {
            for (Question q : seed) {
                bind(p, q);
                p.addBatch();
            }
            p.executeBatch();
            c.commit();
        } catch (SQLException e) {
            c.rollback();
            throw e;
        } finally {
            c.setAutoCommit(true);
        }
    }

    private static void bind(PreparedStatement p, Question q) throws SQLException {
        p.setString(1, q.id());
        p.setString(2, q.level().name());
        p.setString(3, q.text());
        for (int i = 0; i < Question.ANSWER_COUNT; i++) {
            p.setString(4 + i, q.answer(i));
        }
        p.setInt(8, q.correctIndex());
        // Never NULL from this version: NULL marks a row written before bonus B3 (see addSeedNotes), so notes an
        // administrator cleared on purpose are not filled in again.
        p.setString(9, q.topic() == null ? "" : q.topic().name());
        p.setString(10, q.explanation());
    }

    /**
     * Bonus B3: a database seeded by an earlier version has questions without notes. A seed question that the
     * administrator never changed, and that was written before this version (its notes are NULL), gets the
     * seed's topic and explanation. A question that was edited, or saved by this version - even with its notes
     * cleared - is left exactly as it is, and a deleted one is not added back.
     */
    private void addSeedNotes(Connection c) throws SQLException {
        try (PreparedStatement p = c.prepareStatement("UPDATE questions SET topic = ?, explanation = ? "
                + "WHERE id = ? AND level = ? AND text = ? AND a = ? AND b = ? AND c = ? AND d = ? AND correct = ? "
                + "AND topic IS NULL AND explanation IS NULL")) {
            for (Question q : seed) {
                if (q.topic() == null && !q.hasExplanation()) {
                    continue;
                }
                p.setString(1, q.topic() == null ? null : q.topic().name());
                p.setString(2, q.hasExplanation() ? q.explanation() : null);
                p.setString(3, q.id());
                p.setString(4, q.level().name());
                p.setString(5, q.text());
                for (int i = 0; i < Question.ANSWER_COUNT; i++) {
                    p.setString(6 + i, q.answer(i));
                }
                p.setInt(10, q.correctIndex());
                p.addBatch();
            }
            p.executeBatch();
        }
    }
}
