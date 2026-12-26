package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests of {@link GameRecord}, the record shared by the history store (T3-02) and the Game History screen
 * (T3-05): one completed game in the fields of the history CSV template (SRS 3.6, FR-63). They support the JUnit
 * tests of {@link GameHistoryQuery} and are not counted among its 10+. The rows of a damaged file are tested in
 * {@code HistoryStoreTest}.
 *
 * <p>Owner: Shafeek Saif (Iteration 3, task T3-05).
 */
class GameRecordTest {

    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 5, 9, 7, 3);

    private static GameRecord record(String... places) {
        return new GameRecord(1001, Difficulty.MEDIUM, END, Arrays.asList(places), "01:02:03");
    }

    @Test
    @DisplayName("FR-63: a two-player game has four places, the last two blank")
    void twoPlayersLeaveTwoBlankPlaces() {
        GameRecord r = record("Shafeek", "Rakan", "", "");
        assertEquals(2, r.playerCount());
        assertEquals("Rakan", r.place(1));
        assertEquals("", r.place(3));
    }

    @Test
    @DisplayName("FR-63: a four-player game keeps the four names in finishing order")
    void fourPlayersInOrder() {
        GameRecord r = record("Mohamed", "Shafeek", "Rakan", "Noa");
        assertEquals(List.of("Mohamed", "Shafeek", "Rakan", "Noa"), r.places());
        assertEquals(4, r.playerCount());
        assertThrows(IndexOutOfBoundsException.class, () -> r.place(4));
    }

    @Test
    @DisplayName("The record keeps its own copy of the places, which cannot be changed")
    void thePlacesAreACopy() {
        List<String> names = new ArrayList<>(List.of("Shafeek", "Rakan", "", ""));
        GameRecord r = new GameRecord(1, Difficulty.EASY, END, names, "00:10:00");
        names.set(0, "Changed");
        assertEquals("Shafeek", r.place(0));
        assertThrows(UnsupportedOperationException.class, () -> r.places().set(0, "Changed"));
    }

    @Test
    @DisplayName("NFR-12: one player, not four places, or a name after a blank place is a damaged record")
    void damagedPlacesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> record("Shafeek", "", "", ""));
        assertThrows(IllegalArgumentException.class, () -> record("Shafeek", "Rakan"));
        assertThrows(IllegalArgumentException.class, () -> record("A", "B", "C", "D", "E"));
        assertEquals("place 4 follows an empty place", assertThrows(IllegalArgumentException.class,
                () -> record("Shafeek", "Rakan", "", "Noa")).getMessage(), "B16: the message names the right place");
        assertThrows(NullPointerException.class, () -> record("Shafeek", "Rakan", null, ""));
        assertThrows(NullPointerException.class,
                () -> new GameRecord(1, Difficulty.EASY, END, null, "00:00:00"));
    }

    @Test
    @DisplayName("NFR-12: a game ID below 1, a duration not in HH:MM:SS, or a missing level or time is damaged")
    void damagedFieldsAreRefused() {
        List<String> two = List.of("Shafeek", "Rakan", "", "");
        assertThrows(IllegalArgumentException.class, () -> new GameRecord(0, Difficulty.EASY, END, two, "00:00:00"));
        assertThrows(IllegalArgumentException.class, () -> new GameRecord(1, Difficulty.EASY, END, two, "1:02:03"));
        assertThrows(IllegalArgumentException.class, () -> new GameRecord(1, Difficulty.EASY, END, two, "00:60:00"));
        assertThrows(NullPointerException.class, () -> new GameRecord(1, null, END, two, "00:00:00"));
        assertThrows(NullPointerException.class, () -> new GameRecord(1, Difficulty.EASY, null, two, "00:00:00"));
        assertThrows(NullPointerException.class, () -> new GameRecord(1, Difficulty.EASY, END, two, null));
    }

    @Test
    @DisplayName("SRS 3.6: the screen shows the timestamp as DD/MM/YYYY; HH:MM:SS and the duration as HH:MM:SS")
    void textFormats() {
        GameRecord r = record("Shafeek", "Rakan", "", "");
        assertEquals("05/12/2026; 09:07:03", r.timestampText());
        assertEquals("01:02:03", r.duration());
        assertEquals("100:00:00", new GameRecord(2, Difficulty.HARD, END, r.places(), "100:00:00").duration(),
                "a game of 100 hours or more still has a valid duration");
        assertEquals("999999:59:59",
                new GameRecord(3, Difficulty.HARD, END, r.places(), "999999:59:59").duration());
    }

    @Test
    @DisplayName("B14, NFR-12: more than 6 hour digits is a damaged record (it could overflow the statistics)")
    void hugeDurationIsRefused() {
        List<String> two = List.of("Shafeek", "Rakan", "", "");
        for (String huge : new String[] {"1000000:00:00", "9999999999999999:00:00", "99999999999999999999:00:00"}) {
            assertThrows(IllegalArgumentException.class, () -> new GameRecord(1, Difficulty.EASY, END, two, huge),
                    huge);
        }
    }
}
