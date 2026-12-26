package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Unit tests of {@link HistoryStore} (T3-02): the staff template's CSV format (SRS 3.6, FR-48, FR-63), the
 * Singleton (NFR-09), missing and damaged files (NFR-12) and the time limits (NFR-06).
 *
 * <p>Every test uses its own temporary file; the real {@code data/Game.csv} is never touched.
 *
 * <p>Owner: Rakan Ziyan.
 */
class HistoryStoreTest {

    private static final String CRLF = "\r\n";
    private static final LocalDateTime END = LocalDateTime.of(2026, 12, 11, 9, 5, 7);

    @TempDir
    Path temp;

    private Path file;
    private HistoryStore store;

    @BeforeEach
    void setUp() {
        file = temp.resolve("data").resolve("Game.csv");
        store = new HistoryStore(file);
    }

    private String content() throws IOException {
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    private GameRecord saveFour() throws IOException {
        return store.save(Difficulty.HARD, END, List.of("Mor", "Noy", "Safa", "Muhammed"), "01:05:04");
    }

    // ------------------------------------------------------------------ format (FR-63)

    @Test
    @DisplayName("FR-63, NFR-12: the first save creates data/ and the file, starting with the template's header")
    void firstSaveCreatesFileWithHeader() throws IOException {
        assertFalse(Files.exists(file.getParent()));
        saveFour();
        assertTrue(content().startsWith(HistoryStore.HEADER + CRLF));
        assertEquals("gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,2nd_place_name,"
                + "3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)", HistoryStore.HEADER,
                "the header is the staff template's, character for character");
    }

    @Test
    @DisplayName("FR-63: a 4-player game is one row with the template's fields in order")
    void rowHasFieldsInOrder() throws IOException {
        saveFour();
        assertEquals(HistoryStore.HEADER + CRLF + "1,hard,11/12/2026;09:05:07,Mor,Noy,Safa,Muhammed,01:05:04" + CRLF,
                content());
    }

    @Test
    @DisplayName("FR-63: a 2-player game leaves the 3rd and 4th places blank")
    void twoPlayersLeaveEmptyPlacesBlank() throws IOException {
        store.save(Difficulty.EASY, END, List.of("Rakan", "Shafeek"), "00:12:30");
        assertTrue(content().endsWith(CRLF + "1,easy,11/12/2026;09:05:07,Rakan,Shafeek,,,00:12:30" + CRLF));
        GameRecord read = store.games().get(0);
        assertEquals(List.of("Rakan", "Shafeek", "", ""), read.places());
        assertEquals(2, read.playerCount());
    }

    @Test
    @DisplayName("FR-63: each level is written in lowercase, as in the template's example row")
    void levelsInLowercase() throws IOException {
        for (Difficulty d : Difficulty.values()) {
            store.save(d, END, List.of("A", "B", "C"), "00:00:01");
        }
        List<String> levels = content().lines().skip(1).map(l -> l.split(",")[1]).toList();
        assertEquals(List.of("easy", "medium", "hard"), levels);
    }

    @Test
    @DisplayName("FR-63: game IDs count up, also after the store is reopened")
    void idsContinueAfterReopening() throws IOException {
        assertEquals(1, saveFour().gameId());
        assertEquals(2, saveFour().gameId());
        HistoryStore reopened = new HistoryStore(file);
        assertEquals(3, reopened.save(Difficulty.MEDIUM, END, List.of("X", "Y"), "00:01:00").gameId());
        assertEquals(List.of(1, 2, 3), reopened.games().stream().map(GameRecord::gameId).toList());
    }

    @Test
    @DisplayName("FR-63: a saved game reads back as the same record")
    void roundTrip() throws IOException {
        GameRecord saved = store.save(Difficulty.MEDIUM, END.withNano(123), List.of("A", "B", "C"), "00:42:09");
        assertEquals(List.of(saved), store.games());
        assertEquals(END, saved.finishedAt(), "the template keeps whole seconds");
    }

    @Test
    @DisplayName("FR-63: a name with a comma or a quote is quoted and reads back unchanged")
    void commaAndQuoteInNames() throws IOException {
        store.save(Difficulty.EASY, END, List.of("Lee, Jr", "Ann \"A\""), "00:00:09");
        assertTrue(content().contains(",\"Lee, Jr\",\"Ann \"\"A\"\"\",,,"));
        assertEquals(List.of("Lee, Jr", "Ann \"A\"", "", ""), store.games().get(0).places());
    }

    @Test
    @DisplayName("FR-63: Hebrew names are written in UTF-8 and read back unchanged on any default code page")
    void hebrewNamesInUtf8() throws IOException {
        store.save(Difficulty.EASY, END, List.of("רקאן", "שפיק", "מוחמד"), "00:20:00");
        byte[] bytes = Files.readAllBytes(file);
        assertTrue(new String(bytes, StandardCharsets.UTF_8).contains(",רקאן,שפיק,מוחמד,,"), "UTF-8 on disk");
        assertEquals(List.of("רקאן", "שפיק", "מוחמד", ""), store.games().get(0).places());
    }

    @Test
    @DisplayName("FR-63: the staff template file itself, with its example row, is read as one game")
    void readsTheStaffTemplate() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, HistoryStore.HEADER + CRLF
                + "1,hard,19/10/2026;12:01:00 ,Mor,Noy,Safa,Muhammed,01:05:04", StandardCharsets.UTF_8);
        HistoryStore.Contents c = store.load();
        assertEquals(List.of(), c.damagedLines());
        assertEquals(LocalDateTime.of(2026, 10, 19, 12, 1, 0), c.games().get(0).finishedAt());
        assertEquals(2, saveFour().gameId());
        assertTrue(content().contains("01:05:04" + CRLF + "2,hard,"), "a missing last line break is added first");
    }

    // ------------------------------------------------------------------ missing and damaged files (NFR-12)

    @Test
    @DisplayName("NFR-12: a missing file is an empty history, and the next save recreates it with the header")
    void missingFileIsRecreated() throws IOException {
        saveFour();
        Files.delete(file);
        assertEquals(List.of(), store.games());
        assertEquals(1, saveFour().gameId());
        assertTrue(content().startsWith(HistoryStore.HEADER + CRLF));
    }

    @Test
    @DisplayName("NFR-12: damaged rows are skipped and their line numbers reported; the valid rows are kept")
    void damagedRowsSkippedAndReported() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, String.join(CRLF,
                HistoryStore.HEADER,
                "1,easy,01/12/2026;10:00:00,A,B,,,00:10:00",      // 2 valid
                "2,easy,01/12/2026;10:00:00,A,B,,,00:10:00,extra", // 3 too many fields
                "x,easy,01/12/2026;10:00:00,A,B,,,00:10:00",      // 4 ID not a number
                "4,expert,01/12/2026;10:00:00,A,B,,,00:10:00",    // 5 unknown level
                "5,easy,31/02/2026;10:00:00,A,B,,,00:10:00",      // 6 no such date
                "6,easy,01/12/2026;10:00:00,A,,,,00:10:00",       // 7 one player
                "7,easy,01/12/2026;10:00:00,A,B,,D,00:10:00",     // 8 name after an empty place
                "8,easy,01/12/2026;10:00:00,\"A,B,,,00:10:00",    // 9 unclosed quote
                "",
                "10,hard,02/12/2026;11:30:00,C,D,E,,1:5:0",       // 11 duration not HH:MM:SS
                "11,hard,02/12/2026;11:30:00,C,D,E,,00:45:00"),   // 12 valid
                StandardCharsets.UTF_8);
        HistoryStore.Contents c = store.load();
        assertEquals(List.of(1, 11), c.games().stream().map(GameRecord::gameId).toList());
        assertEquals(List.of(3, 4, 5, 6, 7, 8, 9, 11), c.damagedLines());
        assertEquals(12, c.nextId());
    }

    @Test
    @DisplayName("FR-63, NFR-12 (review of #158): a damaged row's ID is not given again to the next game")
    void damagedRowIdIsNotReused() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, HistoryStore.HEADER + CRLF
                + "1,easy,01/12/2026;10:00:00,A,B,,,00:10:00" + CRLF
                + "2,easy,01/12/2026;10:30:00,A,B,,,1:10:00" + CRLF, StandardCharsets.UTF_8);
        assertEquals(List.of(3), store.load().damagedLines());
        assertEquals(3, saveFour().gameId());
    }

    @Test
    @DisplayName("NFR-12 (review of #158): a file with only a BOM and blank lines gets the header as line 1")
    void blankFileGetsTheHeader() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "\uFEFF" + CRLF + "  " + CRLF, StandardCharsets.UTF_8);
        saveFour();
        assertEquals(HistoryStore.HEADER + CRLF + "1,hard,11/12/2026;09:05:07,Mor,Noy,Safa,Muhammed,01:05:04" + CRLF,
                content());
        assertEquals(List.of(), store.load().damagedLines());
    }

    @Test
    @DisplayName("NFR-12: a wrong header is reported, not overwritten; saving appends after it")
    void wrongHeaderReportedNotOverwritten() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "id,level" + CRLF, StandardCharsets.UTF_8);
        assertEquals(List.of(1), store.load().damagedLines());
        saveFour();
        assertTrue(content().startsWith("id,level" + CRLF + "1,hard,"), "the old content is kept");
    }

    @Test
    @DisplayName("FR-48: a record that is not a complete game is refused and the file is not changed")
    void invalidGameNotSaved() throws IOException {
        assertThrows(IllegalArgumentException.class,
                () -> store.save(Difficulty.EASY, END, List.of("Only one"), "00:01:00"));
        assertThrows(IllegalArgumentException.class,
                () -> store.save(Difficulty.EASY, END, List.of("A", "B", "C", "D", "E"), "00:01:00"));
        assertThrows(NullPointerException.class, () -> store.save(null, END, List.of("A", "B"), "00:01:00"));
        assertFalse(Files.exists(file));
    }

    // ------------------------------------------------------------------ Singleton and performance

    @Test
    @DisplayName("NFR-09, NFR-22: getInstance() is always the same store, for data/Game.csv next to the program")
    void singleton() {
        HistoryStore one = HistoryStore.getInstance();
        assertSame(one, HistoryStore.getInstance());
        assertEquals(DataFolder.data().resolve("Game.csv"), one.file());
    }

    @Test
    @DisplayName("NFR-06: with 1,000 games, saving takes under 1 s and reading under 2 s")
    void thousandGamesWithinLimits() throws IOException {
        StringBuilder rows = new StringBuilder(HistoryStore.HEADER).append(CRLF);
        for (int id = 1; id <= 1000; id++) {
            rows.append(id).append(",medium,05/12/2026;20:00:00,Player A,Player B,Player C,Player D,00:30:00")
                    .append(CRLF);
        }
        Files.createDirectories(file.getParent());
        Files.writeString(file, rows, StandardCharsets.UTF_8);

        long t0 = System.nanoTime();
        GameRecord saved = saveFour();
        long saveMs = (System.nanoTime() - t0) / 1_000_000;
        t0 = System.nanoTime();
        List<GameRecord> games = new HistoryStore(file).games();
        long loadMs = (System.nanoTime() - t0) / 1_000_000;

        assertEquals(1001, saved.gameId());
        assertEquals(1001, games.size());
        assertTrue(saveMs < 1000, "save took " + saveMs + " ms");
        assertTrue(loadMs < 2000, "load took " + loadMs + " ms");
    }

    // ------------------------------------------------------------------ B16: tests added for surviving mutants
    // Each test below was written because a PIT mutant of HistoryStore survived the earlier tests
    // (docs/B16_QA_Report.md, part 3). The line in the comment is the mutated line.

    @Test
    @DisplayName("B16 (line 136): more than four players is refused with its own message")
    void moreThanFourPlayersIsRefused() {
        IllegalArgumentException e = assertThrows(IllegalArgumentException.class, () -> store.save(Difficulty.HARD,
                END, List.of("A", "B", "C", "D", "E"), "00:01:00"));
        assertEquals("at most 4 players: 5", e.getMessage());
    }

    @Test
    @DisplayName("B16 (line 172): a file saved by Excel with a byte order mark keeps its header and all rows")
    void byteOrderMarkBeforeTheHeader() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "\uFEFF" + HistoryStore.HEADER + CRLF + "1,easy,01/12/2026;10:00:00,Ann,Ben,,,00:12:00"
                + CRLF, StandardCharsets.UTF_8);
        HistoryStore.Contents c = store.load();
        assertEquals(List.of(), c.damagedLines(), "the header after the BOM is not a damaged row");
        assertEquals(1, c.games().size());
    }

    @Test
    @DisplayName("B16 (line 172): a byte order mark before a first data row (no header) is not part of the ID")
    void byteOrderMarkBeforeAFirstRow() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, "\uFEFF1,easy,01/12/2026;10:00:00,Ann,Ben,,,00:12:00" + CRLF, StandardCharsets.UTF_8);
        HistoryStore.Contents c = store.load();
        assertEquals(1, c.games().size());
        assertEquals(1, c.games().get(0).gameId());
    }

    @Test
    @DisplayName("B16 (line 190): a damaged row with no comma still counts its number for the next game ID")
    void damagedRowWithoutComma() throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, HistoryStore.HEADER + CRLF + "41" + CRLF, StandardCharsets.UTF_8);
        HistoryStore.Contents c = store.load();
        assertEquals(List.of(2), c.damagedLines());
        assertEquals(42, c.nextId(), "a new game must not reuse the number of the damaged row");
    }

    @Test
    @DisplayName("B16 (line 231): a file ending with LF only, or with CR only, gets the new row on a line of its own")
    void fileEndingWithLfOrCr() throws IOException {
        for (String end : new String[] {"\n", "\r"}) {
            Files.createDirectories(file.getParent());
            Files.writeString(file, HistoryStore.HEADER + end + "1,easy,01/12/2026;10:00:00,Ann,Ben,,,00:12:00" + end,
                    StandardCharsets.UTF_8);
            store.save(Difficulty.EASY, END, List.of("Cid", "Dan"), "00:05:00");
            HistoryStore.Contents c = store.load();
            assertEquals(List.of(), c.damagedLines(), "line end " + (end.equals("\n") ? "LF" : "CR"));
            assertEquals(2, c.games().size());
            assertFalse(content().contains(end + CRLF), "no empty line is put before the new row");
            assertTrue(content().endsWith(end + "2,easy,11/12/2026;09:05:07,Cid,Dan,,,00:05:00" + CRLF), content());
        }
    }

    @Test
    @DisplayName("B16 (line 255): a name that starts with a comma or a quote is quoted and read back unchanged")
    void nameStartingWithCommaOrQuote() throws IOException {
        store.save(Difficulty.EASY, END, List.of(",Ann", "\"Ben"), "00:05:00");
        assertTrue(content().contains(",\",Ann\",\"\"\"Ben\","), content());
        assertEquals(List.of(",Ann", "\"Ben", "", ""), store.games().get(0).places());
    }

    @Test
    @DisplayName("B16 (lines 286-308): split() follows RFC 4180 and refuses broken quoting with its own message")
    void splitRules() {
        assertEquals(List.of("a", ""), HistoryStore.split("a,"), "a trailing comma is an empty last field");
        assertEquals(List.of("a"), HistoryStore.split("\"a\""), "a quoted last field");
        assertEquals(List.of("a\"b", "c"), HistoryStore.split("\"a\"\"b\",c"));
        assertEquals(List.of("", ""), HistoryStore.split(","));
        assertEquals("unclosed quote",
                assertThrows(IllegalArgumentException.class, () -> HistoryStore.split("\"abc")).getMessage());
        assertEquals("unclosed quote",
                assertThrows(IllegalArgumentException.class, () -> HistoryStore.split("x,\"")).getMessage());
        assertEquals("text after a closing quote",
                assertThrows(IllegalArgumentException.class, () -> HistoryStore.split("\"a\"b,c")).getMessage());
        assertEquals("text after a closing quote",
                assertThrows(IllegalArgumentException.class, () -> HistoryStore.split("\"a\"b")).getMessage());
        assertEquals("quote inside an unquoted field",
                assertThrows(IllegalArgumentException.class, () -> HistoryStore.split("a\"b,c")).getMessage());
    }
}
