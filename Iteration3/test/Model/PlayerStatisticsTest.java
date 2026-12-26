package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B14: {@link PlayerStatistics}, the numbers of the Statistics screen. Every expected value below is
 * worked out by hand from the games of the test.
 *
 * <p>Owner: Rakan Ziyan.
 */
class PlayerStatisticsTest {

    private static int nextId = 1;

    private static GameRecord game(Difficulty level, String duration, String... places) {
        List<String> p = new ArrayList<>(List.of(places));
        while (p.size() < GameRecord.PLACES) {
            p.add("");
        }
        return new GameRecord(nextId++, level, LocalDateTime.of(2026, 12, 24, 10, 0), p, duration);
    }

    private static GameRecord game(int id, Difficulty level, String duration, String... places) {
        List<String> p = new ArrayList<>(List.of(places));
        while (p.size() < GameRecord.PLACES) {
            p.add("");
        }
        return new GameRecord(id, level, LocalDateTime.of(2026, 12, 24, 10, 0), p, duration);
    }

    private static PlayerStatistics.PlayerRow row(PlayerStatistics s, Difficulty level, String name) {
        return s.players(level).stream().filter(r -> r.name().equalsIgnoreCase(name.strip())).findFirst()
                .orElseThrow(() -> new AssertionError("no row for " + name));
    }

    @Test
    @DisplayName("B14: no games: no players, zero games, every level empty")
    void emptyHistory() {
        PlayerStatistics s = new PlayerStatistics(List.of());
        assertTrue(s.players(null).isEmpty());
        assertEquals(0, s.totalGames(null));
        for (Difficulty d : Difficulty.values()) {
            PlayerStatistics.LevelRow l = s.level(d);
            assertEquals(0, l.games());
            assertEquals(Optional.empty(), l.average());
            assertEquals(Optional.empty(), l.shortest());
            assertEquals(Optional.empty(), l.topName());
            assertEquals(0, l.topWins());
        }
    }

    @Test
    @DisplayName("B14: one 2-player game: the winner has 1 win, both have a podium, places 1 and 2")
    void oneGame() {
        PlayerStatistics s = new PlayerStatistics(List.of(game(Difficulty.EASY, "00:12:00", "Ann", "Ben")));
        List<PlayerStatistics.PlayerRow> rows = s.players(null);
        assertEquals(2, rows.size());
        assertEquals(new PlayerStatistics.PlayerRow("Ann", 1, 1, 1, 1.0), rows.get(0));
        assertEquals(new PlayerStatistics.PlayerRow("Ben", 1, 0, 1, 2.0), rows.get(1));
        assertEquals(100.0, rows.get(0).winRate());
        assertEquals(0.0, rows.get(1).winRate());
    }

    @Test
    @DisplayName("B14: wins, podiums, win rate and average place over several games")
    void totalsOverSeveralGames() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(Difficulty.EASY, "00:10:00", "Ann", "Ben", "Cid", "Dan"),
                game(Difficulty.MEDIUM, "00:20:00", "Ben", "Ann", "Dan", "Cid"),
                game(Difficulty.HARD, "00:30:00", "Ann", "Dan", "Ben", "Cid")));
        PlayerStatistics.PlayerRow ann = row(s, null, "Ann");
        assertEquals(3, ann.games());
        assertEquals(2, ann.wins());
        assertEquals(3, ann.podiums());
        assertEquals((1 + 2 + 1) / 3.0, ann.averagePlace(), 1e-9);
        assertEquals(200.0 / 3, ann.winRate(), 1e-9);
        PlayerStatistics.PlayerRow cid = row(s, null, "Cid");
        assertEquals(0, cid.wins());
        assertEquals(1, cid.podiums(), "only the 3rd place of the first game is a podium; 4th is not");
        assertEquals((3 + 4 + 4) / 3.0, cid.averagePlace(), 1e-9);
    }

    @Test
    @DisplayName("B14: the Hall of Fame is ordered by wins first")
    void orderedByWins() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(Difficulty.EASY, "00:10:00", "Ann", "Ben"),
                game(Difficulty.EASY, "00:10:00", "Ben", "Ann"),
                game(Difficulty.EASY, "00:10:00", "Ben", "Cid")));
        assertEquals(List.of("Ben", "Ann", "Cid"), s.players(null).stream().map(PlayerStatistics.PlayerRow::name).toList());
    }

    @Test
    @DisplayName("B14: equal wins: the better win rate comes first, then more games, then the better average place")
    void tieBreakers() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(Difficulty.EASY, "00:10:00", "Ann", "Ben"),         // Ann 1 win in 1 game
                game(Difficulty.EASY, "00:10:00", "Cid", "Dan"),         // Cid 1 win
                game(Difficulty.EASY, "00:10:00", "Dan", "Cid"),         // Dan 1 win; Cid and Dan 1 of 2
                game(Difficulty.EASY, "00:10:00", "Eve", "Ann")));       // Ann 1 of 2 now, Eve 1 of 1
        List<String> order = s.players(null).stream().map(PlayerStatistics.PlayerRow::name).toList();
        assertEquals("Eve", order.get(0), "1 win in 1 game: 100%");
        // Ann, Cid, Dan: 1 win in 2 games each; Ann's places 1,2 = 1.5, Cid 1,2 = 1.5, Dan 2,1 = 1.5: by name.
        assertEquals(List.of("Ann", "Cid", "Dan"), order.subList(1, 4));
        assertEquals("Ben", order.get(4));
    }

    @Test
    @DisplayName("B14: the same name with other case or spaces is one player, shown as first written")
    void namesMatchIgnoringCaseAndSpaces() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(2, Difficulty.EASY, "00:10:00", " RAKAN ", "Ben"),
                game(1, Difficulty.EASY, "00:10:00", "Rakan", "Ben"),
                game(3, Difficulty.EASY, "00:10:00", "Ben", "rakan")));
        List<PlayerStatistics.PlayerRow> rows = s.players(null);
        assertEquals(2, rows.size(), "Rakan, RAKAN and rakan are one player");
        PlayerStatistics.PlayerRow rakan = rows.get(0);
        assertEquals("Rakan", rakan.name(), "the spelling of the first game by ID, not by list order");
        assertEquals(3, rakan.games());
        assertEquals(2, rakan.wins());
    }

    @Test
    @DisplayName("B14: Hebrew names are counted like any other name")
    void hebrewNames() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(Difficulty.EASY, "00:10:00", "רכאן", "שפיק"),
                game(Difficulty.EASY, "00:10:00", "רכאן", "מוחמד")));
        assertEquals("רכאן", s.players(null).get(0).name());
        assertEquals(2, s.players(null).get(0).wins());
    }

    @Test
    @DisplayName("B14: a name twice in one hand-edited game is counted once, with the better place")
    void duplicateNameInOneGameCountsOnce() {
        PlayerStatistics s = new PlayerStatistics(List.of(game(Difficulty.EASY, "00:10:00", "Ann", "Ben", "ann")));
        PlayerStatistics.PlayerRow ann = row(s, null, "Ann");
        assertEquals(1, ann.games());
        assertEquals(1, ann.wins());
        assertEquals(1.0, ann.averagePlace());
    }

    @Test
    @DisplayName("B14: 3-player games: the empty 4th place is nobody")
    void emptyPlacesAreNobody() {
        PlayerStatistics s = new PlayerStatistics(List.of(game(Difficulty.MEDIUM, "00:10:00", "Ann", "Ben", "Cid")));
        assertEquals(3, s.players(null).size());
        assertEquals(3, row(s, null, "Cid").podiums() + row(s, null, "Ann").podiums() + row(s, null, "Ben").podiums());
    }

    @Test
    @DisplayName("B14: the level filter counts only that level's games")
    void levelFilter() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(Difficulty.EASY, "00:10:00", "Ann", "Ben"),
                game(Difficulty.HARD, "00:30:00", "Ben", "Ann"),
                game(Difficulty.HARD, "00:40:00", "Ben", "Cid")));
        assertEquals(1, s.totalGames(Difficulty.EASY));
        assertEquals(2, s.totalGames(Difficulty.HARD));
        assertEquals(0, s.totalGames(Difficulty.MEDIUM));
        assertEquals(3, s.totalGames(null));
        assertEquals(List.of("Ben", "Ann", "Cid"),
                s.players(Difficulty.HARD).stream().map(PlayerStatistics.PlayerRow::name).toList());
        assertEquals(1, row(s, Difficulty.EASY, "Ann").wins());
        assertEquals(0, row(s, Difficulty.HARD, "Ann").wins());
        assertTrue(s.players(Difficulty.MEDIUM).isEmpty());
    }

    @Test
    @DisplayName("B14: a level's average and shortest time, and who won it most")
    void levelSummary() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(Difficulty.HARD, "00:30:00", "Ben", "Ann"),
                game(Difficulty.HARD, "00:20:01", "Ben", "Cid"),
                game(Difficulty.HARD, "01:00:02", "Ann", "Cid"),
                game(Difficulty.EASY, "00:05:00", "Cid", "Ann")));
        PlayerStatistics.LevelRow hard = s.level(Difficulty.HARD);
        assertEquals(3, hard.games());
        assertEquals(Optional.of(Duration.ofSeconds((1800 + 1201 + 3602) / 3)), hard.average());
        assertEquals(Optional.of(Duration.parse("PT20M1S")), hard.shortest());
        assertEquals(Optional.of("Ben"), hard.topName());
        assertEquals(2, hard.topWins());
        assertEquals("00:36:41", PlayerStatistics.format(hard.average().orElseThrow()));
        assertEquals(Optional.of("Cid"), s.level(Difficulty.EASY).topName());
        assertEquals(3, s.levels().size());
    }

    @Test
    @DisplayName("B14: durations: hours past 24 are read, and anything not HH:MM:SS is refused")
    void parseDuration() {
        assertEquals(Duration.ofHours(25).plusMinutes(1).plusSeconds(2), PlayerStatistics.parseDuration("25:01:02"));
        assertEquals(Duration.ZERO, PlayerStatistics.parseDuration("00:00:00"));
        for (String bad : new String[] {"", "12:00", "aa:bb:cc", "00:60:00", "00:00:60", "-1:00:00", "1:2:3:4"}) {
            assertThrows(IllegalArgumentException.class, () -> PlayerStatistics.parseDuration(bad), bad);
        }
    }

    @Test
    @DisplayName("B14: the result lists cannot be changed, and a null game is refused")
    void immutableAndNullSafe() {
        PlayerStatistics s = new PlayerStatistics(List.of(game(Difficulty.EASY, "00:10:00", "Ann", "Ben")));
        assertThrows(UnsupportedOperationException.class, () -> s.players(null).clear());
        List<GameRecord> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> new PlayerStatistics(withNull));
        assertThrows(NullPointerException.class, () -> new PlayerStatistics(null));
        assertThrows(NullPointerException.class, () -> s.level(null));
    }

    @Test
    @DisplayName("B14: changing the list given to the constructor afterwards changes nothing")
    void defensiveCopy() {
        List<GameRecord> games = new ArrayList<>(List.of(game(Difficulty.EASY, "00:10:00", "Ann", "Ben")));
        PlayerStatistics s = new PlayerStatistics(games);
        games.add(game(Difficulty.EASY, "00:10:00", "Ben", "Ann"));
        assertEquals(1, s.totalGames(null));
        assertFalse(s.players(null).isEmpty());
    }

    // ------------------------------------------------------------------ B16: tests added for surviving mutants

    @Test
    @DisplayName("B16 (line 74): a full tie is broken by the name, not by who played first")
    void fullTieIsOrderedByName() {
        PlayerStatistics s = new PlayerStatistics(List.of(
                game(1, Difficulty.EASY, "00:10:00", "Zed", "Yan"),
                game(2, Difficulty.EASY, "00:10:00", "amy", "Bob")));
        assertEquals(List.of("amy", "Zed", "Bob", "Yan"),
                s.players(null).stream().map(PlayerStatistics.PlayerRow::name).toList(),
                "Zed played first, but amy comes first by name (upper or lower case does not matter)");
    }

    @Test
    @DisplayName("B16 (line 166): 59 minutes and 59 seconds are valid, 60 is not")
    void fiftyNineIsTheLastValidMinuteAndSecond() {
        assertEquals(java.time.Duration.ofSeconds(3599), PlayerStatistics.parseDuration("00:59:59"));
        assertEquals(java.time.Duration.ofSeconds(3600 + 59 * 60), PlayerStatistics.parseDuration("01:59:00"));
        assertThrows(IllegalArgumentException.class, () -> PlayerStatistics.parseDuration("00:59:60"));
    }
}
