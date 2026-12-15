package Model;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;

/**
 * What the Game History screen shows: the completed games newest first (FR-49), all of them or only those of
 * one level (FR-50).
 *
 * <p>The games are sorted once, when the query is made. Showing a level then only filters a sorted list, so
 * changing the filter on a history of 1,000 games stays far inside the 2 seconds of NFR-06.
 *
 * <p>Owner: Shafeek Saif (Iteration 3, task T3-05).
 */
public final class GameHistoryQuery {

    /**
     * Newest first: the later timestamp first, and for two games that ended in the same second, the higher
     * game ID first, because IDs are given in the order the games were saved.
     */
    public static final Comparator<GameRecord> NEWEST_FIRST =
            Comparator.comparing(GameRecord::finishedAt).thenComparingInt(GameRecord::gameId).reversed();

    private final List<GameRecord> newestFirst;

    /**
     * @param records the completed games, in any order; the query keeps its own copy
     * @throws NullPointerException if {@code records} or one of its games is null
     */
    public GameHistoryQuery(Collection<GameRecord> records) {
        Objects.requireNonNull(records, "records");
        List<GameRecord> sorted = new ArrayList<>(records.size());
        for (GameRecord r : records) {
            sorted.add(Objects.requireNonNull(r, "a game in the history is null"));
        }
        sorted.sort(NEWEST_FIRST);
        this.newestFirst = List.copyOf(sorted);
    }

    /**
     * @param level the level to show, or null for every level (FR-50)
     * @return the games of that level, newest first (FR-49); the list cannot be changed
     */
    public List<GameRecord> games(Difficulty level) {
        if (level == null) {
            return newestFirst;
        }
        return newestFirst.stream().filter(r -> shows(r, level)).toList();
    }

    /**
     * @param level the level, or null for every level
     * @return how many games {@link #games(Difficulty)} returns for it
     */
    public int count(Difficulty level) {
        return (int) newestFirst.stream().filter(r -> shows(r, level)).count();
    }

    /** @return true if no game has been completed yet */
    public boolean isEmpty() {
        return newestFirst.isEmpty();
    }

    /**
     * The level filter of the screen (FR-50).
     *
     * @param game  a completed game
     * @param level the level shown, or null for every level
     * @return true if the screen shows {@code game} under {@code level}
     */
    public static boolean shows(GameRecord game, Difficulty level) {
        return level == null || game.difficulty() == level;
    }
}
