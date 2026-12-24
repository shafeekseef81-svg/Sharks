package Model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Bonus B15: {@link HistoryExporter}, the CSV file for Excel. It checks the bytes Excel needs (byte order
 * mark, CRLF), that Hebrew names come back unchanged, RFC 4180 quoting, the formula guard, and that a failed
 * write leaves no cut file.
 *
 * <p>Owner: Rakan Ziyan.
 */
class HistoryExporterTest {

    @TempDir
    Path temp;

    private static GameRecord game(int id, Difficulty level, String... places) {
        List<String> p = new ArrayList<>(List.of(places));
        while (p.size() < GameRecord.PLACES) {
            p.add("");
        }
        return new GameRecord(id, level, LocalDateTime.of(2026, 12, 16, 18, 22, 40), p, "00:13:00");
    }

    private static List<String> lines(String csv) {
        return Arrays.asList(csv.substring(HistoryExporter.BOM.length()).split("\r\n", -1));
    }

    @Test
    @DisplayName("B15: the file starts with the UTF-8 byte order mark EF BB BF that Excel needs")
    void startsWithTheByteOrderMark() throws IOException {
        Path file = temp.resolve("out.csv");
        HistoryExporter.write(file, List.of(game(1, Difficulty.EASY, "Ann", "Ben")));
        byte[] bytes = Files.readAllBytes(file);
        assertArrayEquals(new byte[] {(byte) 0xEF, (byte) 0xBB, (byte) 0xBF}, Arrays.copyOf(bytes, 3));
        assertFalse(new String(bytes, StandardCharsets.UTF_8).contains("sep="),
                "no sep= line: Excel would ignore the byte order mark");
    }

    @Test
    @DisplayName("B15: header and one line per game, in the screen's columns and order, with CRLF line ends")
    void headerAndRows() {
        String csv = HistoryExporter.toCsv(List.of(
                game(2, Difficulty.HARD, "Ann", "Ben", "Cid"),
                game(1, Difficulty.EASY, "Ben", "Ann")));
        List<String> lines = lines(csv);
        assertEquals("Game ID,Difficulty,Date & Time,1st Place,2nd Place,3rd Place,4th Place,Duration", lines.get(0));
        assertEquals("2,Hard,16/12/2026; 18:22:40,Ann,Ben,Cid,,00:13:00", lines.get(1));
        assertEquals("1,Easy,16/12/2026; 18:22:40,Ben,Ann,,,00:13:00", lines.get(2));
        assertEquals("", lines.get(3), "the last line ends with CRLF");
        assertEquals(4, lines.size());
        assertFalse(csv.replace("\r\n", "").contains("\n"), "no bare LF");
    }

    @Test
    @DisplayName("B15: Hebrew names are written as UTF-8 and read back unchanged")
    void hebrewRoundTrip() throws IOException {
        Path file = temp.resolve("hebrew.csv");
        HistoryExporter.write(file, List.of(game(1, Difficulty.EASY, "רכאן", "שפיק", "מוחמד")));
        String back = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(back.contains(",רכאן,שפיק,מוחמד,"), back);
    }

    @Test
    @DisplayName("B15: commas, quotes, line breaks and edge spaces are quoted the RFC 4180 way")
    void rfc4180Quoting() {
        assertEquals("plain", HistoryExporter.cell("plain"));
        assertEquals("\"a,b\"", HistoryExporter.cell("a,b"));
        assertEquals("\"say \"\"hi\"\"\"", HistoryExporter.cell("say \"hi\""));
        assertEquals("\"two\nlines\"", HistoryExporter.cell("two\nlines"));
        assertEquals("\" pad\"", HistoryExporter.cell(" pad"));
        assertEquals("\"pad \"", HistoryExporter.cell("pad "), "B16 (line 114): a trailing space is kept by quoting");
        assertEquals("", HistoryExporter.cell(""));
        assertEquals("", HistoryExporter.cell(null));
    }

    @Test
    @DisplayName("B15: a cell that a spreadsheet would run as a formula is written as text")
    void formulaGuard() {
        assertEquals("'=SUM(A1:A9)", HistoryExporter.cell("=SUM(A1:A9)"));
        assertEquals("'+972", HistoryExporter.cell("+972"));
        assertEquals("'-1", HistoryExporter.cell("-1"));
        assertEquals("'@cmd", HistoryExporter.cell("@cmd"));
        assertEquals("\"'=1,2\"", HistoryExporter.cell("=1,2"), "guard first, then quoting");
        assertEquals("a=b", HistoryExporter.cell("a=b"), "only the first character matters");
        String csv = HistoryExporter.toCsv(List.of(game(1, Difficulty.EASY, "=HYPERLINK(\"x\")", "Ben")));
        assertTrue(lines(csv).get(1).contains(",\"'=HYPERLINK(\"\"x\"\")\",Ben,"), csv);
    }

    @Test
    @DisplayName("B15: an export replaces an older file of the same name completely")
    void replacesAnOlderFile() throws IOException {
        Path file = temp.resolve("out.csv");
        Files.writeString(file, "old content that is longer than the new file will be, much longer...........");
        HistoryExporter.write(file, List.of());
        assertEquals(HistoryExporter.BOM + String.join(",", HistoryExporter.COLUMNS) + "\r\n",
                Files.readString(file, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("B15: a write that fails throws, leaves the target as it was and no temporary file behind")
    void failedWriteLeavesNothingBehind() throws IOException {
        Path folderAsTarget = Files.createDirectory(temp.resolve("taken.csv"));
        Files.writeString(folderAsTarget.resolve("inside.txt"), "x");
        assertThrows(IOException.class, () -> HistoryExporter.write(folderAsTarget, List.of(game(1, Difficulty.EASY, "Ann", "Ben"))));
        assertTrue(Files.isDirectory(folderAsTarget), "the target is unchanged");
        try (Stream<Path> files = Files.list(temp)) {
            assertEquals(List.of(folderAsTarget), files.toList(), "no .tmp file is left in the folder");
        }
        assertThrows(IOException.class, () -> HistoryExporter.write(temp.resolve("missing").resolve("x.csv"), List.of()),
                "a folder that does not exist is an error, not a crash");
    }

    @Test
    @DisplayName("B15: the suggested file name carries the date")
    void defaultFileName() {
        assertEquals("Sharks_history_24-12-2026.csv", HistoryExporter.defaultFileName(LocalDate.of(2026, 12, 24)));
        assertEquals("Sharks_history_01-01-2027.csv", HistoryExporter.defaultFileName(LocalDate.of(2027, 1, 1)));
    }

    @Test
    @DisplayName("B15: Game.csv itself keeps the staff template: no byte order mark is added by the store")
    void gameCsvIsUnchanged() throws IOException {
        HistoryStore store = new HistoryStore(temp.resolve("data").resolve("Game.csv"));
        store.save(Difficulty.EASY, LocalDateTime.of(2026, 12, 16, 18, 22, 40), List.of("רכאן", "Ben"), "00:13:00");
        byte[] bytes = Files.readAllBytes(store.file());
        assertFalse(bytes.length >= 3 && bytes[0] == (byte) 0xEF && bytes[1] == (byte) 0xBB,
                "the export must not change how Game.csv is written");
    }

    @Test
    @DisplayName("B15: null games are refused")
    void nullsAreRefused() {
        assertThrows(NullPointerException.class, () -> HistoryExporter.toCsv(null));
        List<GameRecord> withNull = new ArrayList<>();
        withNull.add(null);
        assertThrows(NullPointerException.class, () -> HistoryExporter.toCsv(withNull));
        assertThrows(NullPointerException.class, () -> HistoryExporter.write(null, List.of()));
    }
}
