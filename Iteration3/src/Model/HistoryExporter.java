package Model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Bonus B15: writes the games shown on the Game History screen to a CSV file that Excel opens correctly,
 * Hebrew names included.
 *
 * <p><b>Why a separate file.</b> {@code Game.csv} follows the staff template exactly (T3-02, FR-63) and is
 * written without a byte order mark, so double-clicking it in Excel shows Hebrew names as gibberish (found in
 * the 16/12 playthrough, recorded as a known limitation). The export is a copy for people, so it can be what
 * Excel needs, while {@code Game.csv} stays as the template asks:
 * <ul>
 *   <li>UTF-8 <b>with</b> a byte order mark (EF BB BF), which tells Excel the text is UTF-8;</li>
 *   <li>no {@code sep=,} line: Excel ignores the byte order mark when that line is there;</li>
 *   <li>CRLF line ends, and RFC 4180 quoting of commas, quotes and line breaks;</li>
 *   <li>the columns of the Game History screen, with readable level names and dates.</li>
 * </ul>
 *
 * <p><b>Formula guard.</b> A cell that starts with {@code = + - @}, a tab or a carriage return would be run as a
 * formula by a spreadsheet (CSV injection, OWASP). Player names are typed by players, so such a cell gets a
 * leading apostrophe and is shown as text.
 *
 * <p><b>No half files.</b> The text is written to a temporary file in the target folder first and then moved
 * over the target, so a full disk or a locked file leaves the old file (or no file), never a cut one.
 *
 * <p>Owner: Rakan Ziyan (Assignment 7 bonus B15).
 */
public final class HistoryExporter {

    /** The byte order mark that makes Excel read the file as UTF-8. */
    public static final String BOM = "\uFEFF";
    /** The columns, as on the Game History screen. */
    public static final List<String> COLUMNS = List.of("Game ID", "Difficulty", "Date & Time", "1st Place",
            "2nd Place", "3rd Place", "4th Place", "Duration");
    private static final String CRLF = "\r\n";
    private static final DateTimeFormatter FILE_DATE = DateTimeFormatter.ofPattern("dd-MM-yyyy", Locale.ROOT);

    private HistoryExporter() {
    }

    /**
     * @param today the date of the export
     * @return the suggested file name, e.g. {@code Sharks_history_24-12-2026.csv}
     */
    public static String defaultFileName(LocalDate today) {
        return "Sharks_history_" + FILE_DATE.format(Objects.requireNonNull(today, "today")) + ".csv";
    }

    /**
     * The whole file as text: byte order mark, header and one line per game, in the given order.
     *
     * @param games the games to export, as the screen shows them
     * @return the CSV text
     */
    public static String toCsv(List<GameRecord> games) {
        Objects.requireNonNull(games, "games");
        StringBuilder out = new StringBuilder(BOM);
        line(out, COLUMNS);
        for (GameRecord g : games) {
            Objects.requireNonNull(g, "game");
            line(out, List.of(String.valueOf(g.gameId()), g.difficulty().label(), g.timestampText(),
                    g.place(0), g.place(1), g.place(2), g.place(3), g.duration()));
        }
        return out.toString();
    }

    /**
     * Writes the games to {@code target}, replacing it if it exists. The folder must exist.
     *
     * @param target the file to write
     * @param games  the games to export
     * @throws IOException if the file cannot be written; the target is then unchanged
     */
    public static void write(Path target, List<GameRecord> games) throws IOException {
        Objects.requireNonNull(target, "target");
        String text = toCsv(games);
        Path folder = target.toAbsolutePath().getParent();
        Path temp = Files.createTempFile(folder, ".sharks-export-", ".tmp");
        try {
            Files.writeString(temp, text, StandardCharsets.UTF_8);
            try {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException e) {
                Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    /**
     * One cell: the formula guard first, then RFC 4180 quoting.
     *
     * @param value the text of the cell
     * @return the cell as written to the file
     */
    static String cell(String value) {
        String v = value == null ? "" : value;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) {
            v = "'" + v;
        }
        boolean quote = v.contains(",") || v.contains("\"") || v.contains("\n") || v.contains("\r")
                || (!v.isEmpty() && (Character.isWhitespace(v.charAt(0)) || Character.isWhitespace(v.charAt(v.length() - 1))));
        return quote ? "\"" + v.replace("\"", "\"\"") + "\"" : v;
    }

    private static void line(StringBuilder out, List<String> cells) {
        for (int i = 0; i < cells.size(); i++) {
            if (i > 0) {
                out.append(',');
            }
            out.append(cell(cells.get(i)));
        }
        out.append(CRLF);
    }
}
