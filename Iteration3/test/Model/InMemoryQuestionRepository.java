package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Test double of {@link QuestionRepository}: the same contract as the H2 one (ordered by id, update by id,
 * the minimum on delete), kept in memory. {@link #failNext} makes the next call fail like an unreadable file.
 */
public final class InMemoryQuestionRepository implements QuestionRepository {

    private final List<Question> stored;
    /** When true, the next call throws {@link DataStoreException} once. */
    public boolean failNext;

    public InMemoryQuestionRepository(List<Question> start) {
        stored = new ArrayList<>(start);
    }

    @Override
    public List<Question> loadAll() {
        failIfAsked();
        List<Question> all = new ArrayList<>(stored);
        all.sort(Comparator.comparing(Question::id));
        return all;
    }

    @Override
    public void save(Question question) {
        failIfAsked();
        Question old = stored.stream().filter(q -> q.id().equals(question.id())).findFirst().orElse(null);
        if (old != null && old.level() != question.level()) {
            refuseTheLastOfItsLevel(old);
        }
        stored.removeIf(q -> q.id().equals(question.id()));
        stored.add(question);
    }

    @Override
    public void delete(String id) {
        failIfAsked();
        if (stored.size() <= QuestionBank.MINIMUM_QUESTIONS) {
            throw new IllegalStateException("at least " + QuestionBank.MINIMUM_QUESTIONS + " must remain");
        }
        Question target = stored.stream().filter(q -> q.id().equals(id)).findFirst().orElse(null);
        if (target != null) {
            refuseTheLastOfItsLevel(target);
        }
        if (!stored.removeIf(q -> q.id().equals(id))) {
            throw new IllegalArgumentException("no question " + id);
        }
    }

    @Override
    public String nextId() {
        int highest = stored.stream().mapToInt(q -> Integer.parseInt(q.id().substring(2))).max().orElse(0);
        return String.format("Q-%03d", highest + 1);
    }

    /** FR-34, as in H2QuestionRepository: the last question of a level may not leave it. */
    private void refuseTheLastOfItsLevel(Question q) {
        if (stored.stream().filter(other -> other.level() == q.level()).count() <= 1) {
            throw new IllegalStateException("Question " + q.id() + " is the last " + q.level().label()
                    + " question. Every level needs at least one; add another " + q.level().label()
                    + " question first.");
        }
    }

        private void failIfAsked() {
        if (failNext) {
            failNext = false;
            throw new DataStoreException("simulated", new java.io.IOException("disk full"));
        }
    }
}
