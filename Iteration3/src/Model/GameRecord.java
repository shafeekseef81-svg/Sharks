package Model;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One completed game in the game history (SRS 3.6, FR-63): the staff template's fields in their order.
 *
 * <p>A record is always complete and consistent. The constructor rejects a damaged one, so a damaged history row
 * cannot become a record: {@link HistoryStore} skips that row and reports it (NFR-12).
 *
 * <p>Temporary T3-02 version. Shafeek's T3-05 {@code GameRecord} has the same fields and replaces this file when
 * T3-05 is merged (#139).
 *
 * @param gameId     the game number in the history file, from 1
 * @param difficulty the game level
 * @param finishedAt the date and time the game ended
 * @param places     exactly four names in finishing order; the places of a 2- or 3-player game are {@code ""}
 * @param duration   the game time as HH:MM:SS (FR-46)
 */
public record GameRecord(int gameId, Difficulty difficulty, LocalDateTime finishedAt, List<String> places,
                         String duration) {

    /** Number of place columns in the staff template. */
    public static final int PLACES = 4;

    private static final Pattern DURATION = Pattern.compile("\\d{2,}:[0-5]\\d:[0-5]\\d");

    /**
     * @throws IllegalArgumentException if a field is out of range: an ID below 1, not exactly four places, fewer
     *                                  than two names, a name after an empty place, or a duration not in HH:MM:SS
     * @throws NullPointerException     if a field or a place is {@code null}
     */
    public GameRecord {
        Objects.requireNonNull(difficulty, "difficulty");
        Objects.requireNonNull(finishedAt, "finishedAt");
        Objects.requireNonNull(places, "places");
        Objects.requireNonNull(duration, "duration");
        if (gameId < 1) {
            throw new IllegalArgumentException("gameID must be 1 or more: " + gameId);
        }
        places = List.copyOf(places);
        if (places.size() != PLACES) {
            throw new IllegalArgumentException("expected " + PLACES + " places, got " + places.size());
        }
        if (places.get(0).isBlank() || places.get(1).isBlank()) {
            throw new IllegalArgumentException("a game has at least two players");
        }
        for (int i = 1; i < PLACES; i++) {
            if (places.get(i - 1).isBlank() && !places.get(i).isBlank()) {
                throw new IllegalArgumentException("place " + (i + 1) + " follows an empty place");
            }
        }
        if (!DURATION.matcher(duration).matches()) {
            throw new IllegalArgumentException("duration is not HH:MM:SS: " + duration);
        }
    }

    /** @return the number of players in the game: the non-empty places */
    public int playerCount() {
        return (int) places.stream().filter(p -> !p.isBlank()).count();
    }
}
