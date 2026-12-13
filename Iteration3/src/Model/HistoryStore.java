package Model;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.ResolverStyle;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * The game history file (T3-02): every completed game is appended as one CSV row in the course staff's template
 * (SRS 3.6, FR-48, FR-63).
 *
 * <p><b>Singleton</b> (NFR-09): the game uses one store, {@link #getInstance()}, for {@code data/Game.csv} in the
 * program folder ({@link DataFolder}, NFR-22). The public constructor takes another file, for tests.
 *
 * <p>Format, kept exactly as in the template:
 * <ul>
 *   <li>the header row {@link #HEADER}, field names and order unchanged (including the template's
 *       {@code 4rd_place_name});</li>
 *   <li>one row per game: {@code gameID,difficulty,DD/MM/YYYY;HH:MM:SS,1st,2nd,3rd,4th,HH:MM:SS}, the level in
 *       lowercase as in the template's example row, empty places blank;</li>
 *   <li>CRLF line endings, UTF-8 for reading and writing (Hebrew names stay readable on any Windows code page);
 *       a name with a comma or a quote is quoted the standard CSV way (RFC 4180).</li>
 * </ul>
 *
 * <p>Reliability (NFR-12, NFR-11): a missing file or folder is created with the header row on the next save; a
 * damaged row is skipped and its line number is reported in {@link Contents#damagedLines()}; nothing in an
 * existing file is ever rewritten or deleted, only appended to.
 */
public final class HistoryStore {

    /** Name of the history file in {@code data/}: the template's name. */
    public static final String FILE_NAME = "Game.csv";

    /** The staff template's header row, character for character. */
    public static final String HEADER = "gameID,difficulty,timestamp(DD/MM/YYYY; HH:MM:SS),1st_place_name,"
            + "2nd_place_name,3rd_place_name,4rd_place_name,game_duration(HH:MM:SS)";

    /** The template's timestamp format. */
    public static final DateTimeFormatter TIMESTAMP =
            DateTimeFormatter.ofPattern("dd/MM/uuuu;HH:mm:ss", Locale.ROOT).withResolverStyle(ResolverStyle.STRICT);

    /** Number of fields in a row. */
    static final int FIELDS = 4 + GameRecord.PLACES;

    private static final String NEWLINE = "\r\n";
    private static final char BOM = '﻿';

    private static HistoryStore instance;

    private final Path file;

    /**
     * What the history file holds.
     *
     * @param games        the valid records, in file order (oldest first)
     * @param damagedLines the 1-based line numbers of the rows that were skipped as damaged (NFR-12)
     */
    public record Contents(List<GameRecord> games, List<Integer> damagedLines) {

        public Contents {
            games = List.copyOf(games);
            damagedLines = List.copyOf(damagedLines);
        }

        /** @return the ID for the next game: one more than the largest valid ID, 1 for an empty history */
        public int nextId() {
            int max = 0;
            for (GameRecord g : games) {
                max = Math.max(max, g.gameId());
            }
            return max + 1;
        }
    }

    /** @return the game's history store, for {@code data/Game.csv} next to the program (NFR-09, NFR-22) */
    public static synchronized HistoryStore getInstance() {
        if (instance == null) {
            instance = new HistoryStore(DataFolder.data().resolve(FILE_NAME));
        }
        return instance;
    }

    /**
     * A store for another file. The game itself uses {@link #getInstance()}; tests use a temporary file.
     *
     * @param file the CSV file; it and its folder may not exist yet
     */
    public HistoryStore(Path file) {
        this.file = Objects.requireNonNull(file, "file").toAbsolutePath();
    }

    /** @return the CSV file of this store */
    public Path file() {
        return file;
    }

    /**
     * Appends a completed game (FR-48, FR-63). Called only at game over, so unfinished games are never saved.
     *
     * @param difficulty the game level
     * @param finishedAt when the game ended
     * @param ranking    the players' names in finishing order: 2 to 4 names
     * @param duration   the game time as HH:MM:SS
     * @return the saved record, with its new game ID
     * @throws IOException              if the file cannot be read or written
     * @throws IllegalArgumentException if the game data is not a valid record
     */
    public synchronized GameRecord save(Difficulty difficulty, LocalDateTime finishedAt, List<String> ranking,
                                        String duration) throws IOException {
        Objects.requireNonNull(ranking, "ranking");
        if (ranking.size() > GameRecord.PLACES) {
            throw new IllegalArgumentException("at most " + GameRecord.PLACES + " players: " + ranking.size());
        }
        List<String> places = new ArrayList<>(ranking);
        while (places.size() < GameRecord.PLACES) {
            places.add("");
        }
        GameRecord record = new GameRecord(load().nextId(), difficulty, finishedAt.withNano(0), places, duration);
        append(record);
        return record;
    }

    /** @return the valid records in file order; damaged rows are left out (see {@link #load()}) */
    public List<GameRecord> games() throws IOException {
        return load().games();
    }

    /**
     * Reads the history. A missing file is an empty history. A row that is not a valid record (wrong number of
     * fields, bad quotes, an unknown level, a bad date or time, missing players) is skipped and its line number
     * reported (NFR-12). A first line that is not the template's header is reported too, unless it is a valid
     * record. Bytes that are not valid UTF-8 are read as the replacement character, so they cannot stop the load.
     *
     * @return the valid records and the line numbers of the damaged rows
     * @throws IOException if the file exists but cannot be read
     */
    public synchronized Contents load() throws IOException {
        if (!Files.exists(file)) {
            return new Contents(List.of(), List.of());
        }
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        String[] lines = text.split("\r\n|\r|\n", -1);
        List<GameRecord> games = new ArrayList<>();
        List<Integer> damaged = new ArrayList<>();
        for (int i = 0; i < lines.length; i++) {
            String line = i == 0 && !lines[0].isEmpty() && lines[0].charAt(0) == BOM ? lines[0].substring(1) : lines[i];
            if (line.isBlank() || (i == 0 && line.equals(HEADER))) {
                continue;
            }
            try {
                games.add(parse(line));
            } catch (RuntimeException e) {
                damaged.add(i + 1);
            }
        }
        return new Contents(games, damaged);
    }

    // ------------------------------------------------------------------ writing

    private void append(GameRecord record) throws IOException {
        Path folder = file.getParent();
        if (folder != null) {
            Files.createDirectories(folder);
        }
        StringBuilder out = new StringBuilder();
        if (!Files.exists(file) || Files.size(file) == 0) {
            out.append(HEADER).append(NEWLINE);
        } else if (!endsWithLineBreak()) {
            out.append(NEWLINE);    // a file edited by hand may lack the last line break
        }
        out.append(format(record)).append(NEWLINE);
        Files.writeString(file, out, StandardCharsets.UTF_8, StandardOpenOption.CREATE, StandardOpenOption.APPEND);
    }

    private boolean endsWithLineBreak() throws IOException {
        try (SeekableByteChannel channel = Files.newByteChannel(file)) {
            ByteBuffer last = ByteBuffer.allocate(1);
            channel.position(channel.size() - 1).read(last);
            byte b = last.get(0);
            return b == '\n' || b == '\r';
        }
    }

    /** @return the record as one CSV row, without the line break */
    static String format(GameRecord r) {
        List<String> fields = new ArrayList<>(FIELDS);
        fields.add(Integer.toString(r.gameId()));
        fields.add(r.difficulty().name().toLowerCase(Locale.ROOT));
        fields.add(TIMESTAMP.format(r.finishedAt()));
        fields.addAll(r.places());
        fields.add(r.duration());
        StringBuilder row = new StringBuilder();
        for (String f : fields) {
            if (row.length() > 0) {
                row.append(',');
            }
            row.append(escape(f));
        }
        return row.toString();
    }

    private static String escape(String field) {
        String oneLine = field.replace('\r', ' ').replace('\n', ' ');
        if (oneLine.indexOf(',') < 0 && oneLine.indexOf('"') < 0) {
            return oneLine;
        }
        return '"' + oneLine.replace("\"", "\"\"") + '"';
    }

    // ------------------------------------------------------------------ reading

    /**
     * @param line one row, without the line break
     * @return the record of the row
     * @throws RuntimeException if the row is damaged
     */
    static GameRecord parse(String line) {
        List<String> f = split(line);
        if (f.size() != FIELDS) {
            throw new IllegalArgumentException("expected " + FIELDS + " fields, got " + f.size());
        }
        int id = Integer.parseInt(f.get(0).trim());
        Difficulty difficulty = Difficulty.valueOf(f.get(1).trim().toUpperCase(Locale.ROOT));
        // trim(): the template's own example row has a space after the time
        LocalDateTime finishedAt = LocalDateTime.parse(f.get(2).trim(), TIMESTAMP);
        return new GameRecord(id, difficulty, finishedAt, f.subList(3, 3 + GameRecord.PLACES), f.get(FIELDS - 1).trim());
    }

    /** Splits one CSV row into fields (RFC 4180 quotes). */
    static List<String> split(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        int i = 0;
        while (true) {
            if (i < line.length() && line.charAt(i) == '"') {
                i++;
                while (true) {
                    if (i >= line.length()) {
                        throw new IllegalArgumentException("unclosed quote");
                    }
                    char c = line.charAt(i++);
                    if (c != '"') {
                        field.append(c);
                    } else if (i < line.length() && line.charAt(i) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        break;
                    }
                }
                if (i < line.length() && line.charAt(i) != ',') {
                    throw new IllegalArgumentException("text after a closing quote");
                }
            } else {
                while (i < line.length() && line.charAt(i) != ',') {
                    char c = line.charAt(i++);
                    if (c == '"') {
                        throw new IllegalArgumentException("quote inside an unquoted field");
                    }
                    field.append(c);
                }
            }
            fields.add(field.toString());
            field.setLength(0);
            if (i >= line.length()) {
                return Collections.unmodifiableList(fields);
            }
            i++;    // the comma
        }
    }
}
