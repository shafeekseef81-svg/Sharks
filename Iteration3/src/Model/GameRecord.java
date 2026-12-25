package Model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One completed game in the game history (SRS 3.6, FR-63): the staff template's fields in their order.
 *
 * <p>A record is always complete and consistent. The constructor rejects a damaged one, so a damaged history row
 * cannot become a record: {@link HistoryStore} skips that row and reports it (NFR-12).
 *
 * <p>One shared class for T3-02 and T3-05 (#158): {@link HistoryStore} writes and reads it, and the Game History
 * screen shows it ({@link GameHistoryQuery}). The fields and their checks are Rakan's T3-02 version; T3-05 adds
 * the display helpers {@link #place(int)} and {@link #timestampText()}.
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

    /**
     * The timestamp on the screen, as the template's header writes it (SRS 3.6): "05/12/2026; 09:07:03".
     * The space after ';' is on purpose. The file keeps {@link HistoryStore#TIMESTAMP}, which has no space, so don't
     * change one to match the other. Locale.ROOT keeps the digits 0-9 (NFR-24).
     */
    public static final DateTimeFormatter TIMESTAMP_TEXT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy; HH:mm:ss", Locale.ROOT);

    /**
     * HH:MM:SS with 2 to 6 hour digits. Six digits (999,999 hours) is far more than any real game, and the limit
     * keeps a hand-edited value from overflowing when durations are added up (B14 statistics); a longer value
     * makes the row damaged (NFR-12), on Game History and on Statistics alike.
     */
    private static final Pattern DURATION = Pattern.compile("\\d{2,6}:[0-5]\\d:[0-5]\\d");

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

    /**
     * @param index 0 for the winner, up to 3
     * @return the name at that place, or {@code ""} if the game had fewer players (FR-63)
     * @throws IndexOutOfBoundsException if {@code index} is not 0 to 3
     */
    public String place(int index) {
        return places.get(index);
    }

    /** @return when the game ended, as DD/MM/YYYY; HH:MM:SS (SRS 3.6) */
    public String timestampText() {
        return TIMESTAMP_TEXT.format(finishedAt);
    }
}
