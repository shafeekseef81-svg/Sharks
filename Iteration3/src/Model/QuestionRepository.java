package Model;

import java.util.List;

/**
 * Where the questions are kept (T3-01, the <i>Repository</i> pattern): the game and the question management
 * screen use this interface and do not know that the questions are in an H2 database.
 *
 * @see H2QuestionRepository
 */
public interface QuestionRepository {

    /**
     * @return every stored question, ordered by id
     * @throws DataStoreException if the data file cannot be read, or a stored question is damaged
     */
    List<Question> loadAll();

    /**
     * Adds {@code question}, or replaces the stored one with the same id (FR-59). Saved at once (FR-61).
     *
     * @throws IllegalStateException if the edit moves the last question of a level to another level (FR-34); the
     *         stored question is then unchanged
     * @throws DataStoreException if the data file cannot be written
     */
    void save(Question question);

    /**
     * Deletes the question with this id (FR-60).
     *
     * @throws IllegalStateException if only {@link QuestionBank#MINIMUM_QUESTIONS} questions are left, or if it is
     *         the last question of its level (a game of that level could not start)
     * @throws IllegalArgumentException if there is no question with this id
     * @throws DataStoreException if the data file cannot be written
     */
    void delete(String id);

    /** @return an id that no stored question has, following the highest one ({@code "Q-037"} after Q-036) */
    String nextId();

    /** @return the stored questions as the bank a new game draws from */
    default QuestionBank loadBank() {
        return new QuestionBank(loadAll());
    }
}
