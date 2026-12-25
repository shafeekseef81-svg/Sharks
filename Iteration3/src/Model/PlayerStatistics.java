package Model;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Bonus B14: statistics over the completed games of the history (T3-02, {@link HistoryStore}). It answers who
 * wins most often, how each player usually finishes, and how long the games of each level take. It is pure
 * model code (NFR-08): it reads {@link GameRecord}s and never touches a file or the screen.
 *
 * <p><b>Players are matched by name</b>, because the history keeps names only (staff CSV template). Spaces
 * around a name and upper or lower case do not matter, so "Rakan", "rakan " and "RAKAN" are one player. The
 * name is shown as it was written in that player's first game (lowest game ID). This is the rule the setup
 * screen uses as well: two players of one game cannot have the same name, ignoring case (FR-06).
 *
 * <p><b>Words used:</b> a <i>win</i> is a 1st place; a <i>podium</i> is a 1st, 2nd or 3rd place; the
 * <i>average place</i> is the mean of the places the player finished in (1 is best). The win rate is wins
 * divided by games played, in percent.
 *
 * <p>Owner: Rakan Ziyan (Assignment 7 bonus B14).
 */
public final class PlayerStatistics {

    /** Places 1 to 3 count as a podium. */
    public static final int PODIUM_PLACES = 3;

    /**
     * One player's line in the Hall of Fame.
     *
     * @param name         the name as written in the player's first game
     * @param games        games played
     * @param wins         1st places
     * @param podiums      1st, 2nd or 3rd places
     * @param averagePlace the mean finishing place, 1.0 at best
     */
    public record PlayerRow(String name, int games, int wins, int podiums, double averagePlace) {
        /** @return wins divided by games, in percent (0 to 100) */
        public double winRate() {
            return games == 0 ? 0 : 100.0 * wins / games;
        }
    }

    /**
     * The games of one level.
     *
     * @param level    the level
     * @param games    completed games of this level
     * @param average  the mean duration, empty if there is no game
     * @param shortest the shortest game, empty if there is no game
     * @param topName  the player with the most wins at this level (ties: the Hall of Fame order), empty if none
     * @param topWins  that player's wins
     */
    public record LevelRow(Difficulty level, int games, Optional<Duration> average, Optional<Duration> shortest,
                           Optional<String> topName, int topWins) {
    }

    /** Hall of Fame order: most wins, then the better win rate, more games, the better average place, the name. */
    public static final Comparator<PlayerRow> HALL_OF_FAME = Comparator
            .comparingInt(PlayerRow::wins).reversed()
            .thenComparing(Comparator.comparingDouble(PlayerRow::winRate).reversed())
            .thenComparing(Comparator.comparingInt(PlayerRow::games).reversed())
            .thenComparingDouble(PlayerRow::averagePlace)
            .thenComparing(r -> r.name().toLowerCase(Locale.ROOT));

    private final List<GameRecord> games;

    /**
     * @param games the completed games, in any order (the damaged rows are already left out by the store)
     * @throws NullPointerException if {@code games} or one of them is null
     */
    public PlayerStatistics(Collection<GameRecord> games) {
        List<GameRecord> sorted = new ArrayList<>(Objects.requireNonNull(games, "games"));
        sorted.forEach(g -> Objects.requireNonNull(g, "game"));
        sorted.sort(Comparator.comparingInt(GameRecord::gameId));
        this.games = List.copyOf(sorted);
    }

    /**
     * @param level a level, or null for every level
     * @return the number of completed games of that level
     */
    public int totalGames(Difficulty level) {
        return (int) games.stream().filter(g -> level == null || g.difficulty() == level).count();
    }

    /**
     * The Hall of Fame: one row per player, in {@link #HALL_OF_FAME} order.
     *
     * @param level only the games of this level, or null for every level
     * @return the rows; empty if there is no game; the list cannot be modified
     */
    public List<PlayerRow> players(Difficulty level) {
        Map<String, Tally> byKey = new LinkedHashMap<>();
        for (GameRecord g : games) {
            if (level != null && g.difficulty() != level) {
                continue;
            }
            Set<String> seen = new HashSet<>();
            for (int i = 0; i < GameRecord.PLACES; i++) {
                String name = g.place(i);
                // The game never lets two players of one game share a name, ignoring case (FR-06). A file
                // edited by hand could; such a player is then counted once, with the better place.
                if (name.isBlank() || !seen.add(key(name))) {
                    continue;
                }
                byKey.computeIfAbsent(key(name), k -> new Tally(name.strip())).add(i + 1);
            }
        }
        return byKey.values().stream().map(Tally::row).sorted(HALL_OF_FAME).toList();
    }

    /**
     * The summary of one level: number of games, mean and shortest duration, and who won it most.
     *
     * @param level the level
     * @return the summary; the durations and the top player are empty if the level has no game
     */
    public LevelRow level(Difficulty level) {
        Objects.requireNonNull(level, "level");
        List<Duration> times = games.stream().filter(g -> g.difficulty() == level)
                .map(g -> parseDuration(g.duration())).toList();
        Optional<Duration> average = times.isEmpty() ? Optional.empty()
                : Optional.of(times.stream().reduce(Duration.ZERO, Duration::plus).dividedBy(times.size()));
        Optional<Duration> shortest = times.stream().min(Comparator.naturalOrder());
        Optional<PlayerRow> top = players(level).stream().filter(r -> r.wins() > 0).findFirst();
        return new LevelRow(level, times.size(), average, shortest, top.map(PlayerRow::name),
                top.map(PlayerRow::wins).orElse(0));
    }

    /** @return the summary of every level, Easy to Hard */
    public Map<Difficulty, LevelRow> levels() {
        Map<Difficulty, LevelRow> out = new EnumMap<>(Difficulty.class);
        for (Difficulty d : Difficulty.values()) {
            out.put(d, level(d));
        }
        return out;
    }

    /**
     * Reads a duration of the history, HH:MM:SS with hours that may go past 24 (FR-46).
     *
     * @param text the duration text of a {@link GameRecord}
     * @return the duration
     * @throws IllegalArgumentException if the text is not HH:MM:SS
     */
    public static Duration parseDuration(String text) {
        String[] parts = Objects.requireNonNull(text, "text").split(":", -1);
        if (parts.length != 3) {
            throw new IllegalArgumentException("not HH:MM:SS: " + text);
        }
        try {
            long h = Long.parseLong(parts[0]);
            long m = Long.parseLong(parts[1]);
            long s = Long.parseLong(parts[2]);
            if (h < 0 || m < 0 || m > 59 || s < 0 || s > 59) {
                throw new IllegalArgumentException("not HH:MM:SS: " + text);
            }
            return Duration.ofHours(h).plusMinutes(m).plusSeconds(s);
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("not HH:MM:SS: " + text, e);
        }
    }

    /**
     * Shows a duration the way the board and the history do, HH:MM:SS (the same text as {@link GameClock}).
     *
     * @param d a duration
     * @return the text
     */
    public static String format(Duration d) {
        return GameClock.format(d.toMillis());
    }

    /** The key that matches one player's names: no surrounding spaces, lower case. */
    static String key(String name) {
        return name.strip().toLowerCase(Locale.ROOT);
    }

    /** Running totals of one player. */
    private static final class Tally {
        private final String name;
        private int games;
        private int wins;
        private int podiums;
        private int placeSum;

        Tally(String name) {
            this.name = name;
        }

        void add(int place) {
            games++;
            placeSum += place;
            if (place == 1) {
                wins++;
            }
            if (place <= PODIUM_PLACES) {
                podiums++;
            }
        }

        PlayerRow row() {
            return new PlayerRow(name, games, wins, podiums, (double) placeSum / games);
        }
    }
}
