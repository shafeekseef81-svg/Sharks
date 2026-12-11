package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * JUnit tests of {@link GameHistoryQuery}, the class Shafeek chose for the tests report (Assignment 6,
 * section 6): what the Game History screen lists, newest first (FR-49), and its level filter (FR-50).
 * The IDs JU-S-01 to JU-S-12 are the ones used in {@code docs/T3-05_TestDesign.md}.
 *
 * <p>Owner: Shafeek Saif (Iteration 3, task T3-05).
 */
class GameHistoryQueryTest {

    private static final Difficulty E = Difficulty.EASY;
    private static final Difficulty M = Difficulty.MEDIUM;
    private static final Difficulty H = Difficulty.HARD;

    /** A completed two-player game that ended on the given day of December 2026 at hh:mm:ss. */
    private static GameRecord game(int id, Difficulty level, int day, int hour, int minute, int second) {
        return new GameRecord(id, level, LocalDateTime.of(2026, 12, day, hour, minute, second),
                List.of("Shafeek", "Rakan", "", ""), "00:20:00");
    }

    private static List<Integer> ids(List<GameRecord> games) {
        return games.stream().map(GameRecord::gameId).toList();
    }

    /** Five games of three levels, in no particular order. */
    private static List<GameRecord> fiveGames() {
        return List.of(
                game(1002, M, 2, 10, 0, 0),
                game(1005, E, 5, 9, 30, 0),
                game(1001, E, 1, 18, 45, 10),
                game(1004, M, 4, 21, 5, 59),
                game(1003, H, 3, 12, 0, 0));
    }

    @Test
    @DisplayName("JU-S-01 FR-49: the games are listed newest first, whatever order they were given in")
    void newestFirst() {
        GameHistoryQuery q = new GameHistoryQuery(fiveGames());
        assertEquals(List.of(1005, 1004, 1003, 1002, 1001), ids(q.games(null)));
    }

    @Test
    @DisplayName("JU-S-02 FR-49: two games that ended in the same second - the higher game ID comes first")
    void sameSecondHigherIdFirst() {
        GameHistoryQuery q = new GameHistoryQuery(List.of(
                game(1006, E, 6, 10, 0, 0), game(1007, H, 6, 10, 0, 0), game(1005, M, 6, 9, 59, 59)));
        assertEquals(List.of(1007, 1006, 1005), ids(q.games(null)));
    }

    @Test
    @DisplayName("JU-S-03 FR-49: the time decides the order, not the game ID")
    void timeDecidesNotTheId() {
        // 1010 has the higher ID but ended one second before 1009.
        GameHistoryQuery q = new GameHistoryQuery(List.of(game(1010, E, 7, 10, 0, 0), game(1009, E, 7, 10, 0, 1)));
        assertEquals(List.of(1009, 1010), ids(q.games(null)));
    }

    @Test
    @DisplayName("JU-S-04 FR-50: with no level chosen, every game of every level is shown")
    void noLevelShowsEveryGame() {
        GameHistoryQuery q = new GameHistoryQuery(fiveGames());
        assertEquals(5, q.games(null).size());
        assertEquals(5, q.count(null));
    }

    @Test
    @DisplayName("JU-S-05 FR-50: choosing a level shows only the games of that level")
    void aLevelShowsOnlyItsGames() {
        GameHistoryQuery q = new GameHistoryQuery(fiveGames());
        assertEquals(List.of(1005, 1001), ids(q.games(E)));
        assertEquals(List.of(1003), ids(q.games(H)));
        assertTrue(q.games(M).stream().allMatch(g -> g.difficulty() == M), "only Medium games");
    }

    @Test
    @DisplayName("JU-S-06 FR-49 + FR-50: the games of one level are still newest first")
    void filteredGamesStayNewestFirst() {
        GameHistoryQuery q = new GameHistoryQuery(fiveGames());
        assertEquals(List.of(1004, 1002), ids(q.games(M)));
    }

    @Test
    @DisplayName("JU-S-07 FR-50: a level with no games gives an empty list, while the history is not empty")
    void aLevelWithoutGames() {
        GameHistoryQuery q = new GameHistoryQuery(List.of(game(1001, E, 1, 10, 0, 0), game(1002, M, 2, 10, 0, 0)));
        assertTrue(q.games(H).isEmpty());
        assertEquals(0, q.count(H));
        assertFalse(q.isEmpty(), "the history itself has two games");
    }

    @Test
    @DisplayName("JU-S-08 an empty history: no games for any level, and isEmpty is true")
    void emptyHistory() {
        GameHistoryQuery q = new GameHistoryQuery(List.of());
        assertTrue(q.isEmpty());
        assertTrue(q.games(null).isEmpty());
        for (Difficulty d : Difficulty.values()) {
            assertEquals(0, q.count(d), d.label());
        }
    }

    @Test
    @DisplayName("JU-S-09 the games of the three levels add up to all the games")
    void levelCountsAddUp() {
        GameHistoryQuery q = new GameHistoryQuery(fiveGames());
        int sum = Arrays.stream(Difficulty.values()).mapToInt(q::count).sum();
        assertEquals(q.count(null), sum);
        assertEquals(List.of(2, 2, 1), List.of(q.count(E), q.count(M), q.count(H)));
    }

    @Test
    @DisplayName("JU-S-10 the query keeps its own copy, and the lists it returns cannot be changed")
    void theQueryCannotBeChangedFromOutside() {
        List<GameRecord> input = new ArrayList<>(fiveGames());
        GameHistoryQuery q = new GameHistoryQuery(input);
        input.clear();
        assertEquals(5, q.count(null), "clearing the caller's list must not change the query");
        assertThrows(UnsupportedOperationException.class, () -> q.games(null).clear());
        assertThrows(UnsupportedOperationException.class, () -> q.games(E).remove(0));
    }

    @Test
    @DisplayName("JU-S-11 a missing history or a missing game is refused at once (NFR-11)")
    void nullIsRefused() {
        assertThrows(NullPointerException.class, () -> new GameHistoryQuery(null));
        List<GameRecord> withHole = new ArrayList<>(fiveGames());
        withHole.add(2, null);
        assertThrows(NullPointerException.class, () -> new GameHistoryQuery(withHole));
    }

    @Test
    @DisplayName("JU-S-12 FR-50: the filter rule - no level shows a game, its own level shows it, another hides it")
    void theFilterRule() {
        GameRecord easy = game(1001, E, 1, 10, 0, 0);
        assertTrue(GameHistoryQuery.shows(easy, null), "no level chosen");
        assertTrue(GameHistoryQuery.shows(easy, E), "its own level");
        assertFalse(GameHistoryQuery.shows(easy, M), "another level");
        assertFalse(GameHistoryQuery.shows(easy, H), "another level");
    }
}
