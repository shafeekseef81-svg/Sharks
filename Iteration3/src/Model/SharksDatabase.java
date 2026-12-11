package Model;

import java.util.List;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Optional;
import java.util.Set;

/**
 * The game's encrypted H2 database file, {@code data/sharks.mv.db} next to the program (T3-01, #138).
 *
 * <ul>
 *   <li><b>Encrypted (NFR-18):</b> {@code CIPHER=AES}, with the file key inside the program, as NFR-18 asks.
 *       This keeps the questions and the account from being read or changed with a text editor; it does not
 *       protect against someone who takes the program apart.</li>
 *   <li><b>No lock held:</b> every operation opens its own connection and closes it, so a second copy of the
 *       game can still open the file.</li>
 *   <li><b>A damaged file</b> is moved aside, never deleted, and a new one is made. {@link #recoveredFrom()}
 *       reports it, so the screen can tell the administrator (NFR-11). A file locked by another program is
 *       <i>not</i> treated as damaged.</li>
 * </ul>
 */
public final class SharksDatabase {

    /** The file is {@code FILE_NAME + ".mv.db"} in the data folder. */
    public static final String FILE_NAME = "sharks";

    /** NFR-18: the key of the file encryption is a constant inside the program. */
    private static final String FILE_KEY = "Sharks-I3-AES-file-key";
    private static final String USER = "sharks";
    private static final String USER_PASSWORD = "sharks";

    /** H2 error codes meaning the file itself cannot be read: encryption error, corrupted, unsupported version. */
    private static final Set<Integer> DAMAGED = Set.of(90049, 90030, 90048);

    private static final String SCHEMA_QUESTIONS = "CREATE TABLE IF NOT EXISTS questions("
            + "id VARCHAR PRIMARY KEY, level VARCHAR NOT NULL, text VARCHAR NOT NULL, "
            + "a VARCHAR NOT NULL, b VARCHAR NOT NULL, c VARCHAR NOT NULL, d VARCHAR NOT NULL, "
            + "correct INT NOT NULL)";
    /**
     * Bonus B3 (Learning Loop), added to databases made by earlier versions. Every step only adds, so the
     * questions and the account an administrator saved are never changed or lost, and running it again does
     * nothing.
     */
    private static final List<String> MIGRATION = List.of(
            "ALTER TABLE questions ADD COLUMN IF NOT EXISTS topic VARCHAR",
            "ALTER TABLE questions ADD COLUMN IF NOT EXISTS explanation VARCHAR",
            "CREATE TABLE IF NOT EXISTS answer_stats(question_id VARCHAR NOT NULL, fingerprint VARCHAR NOT NULL, "
                    + "answers INT NOT NULL, correct INT NOT NULL, PRIMARY KEY (question_id, fingerprint))");
    /** FR-65: only the username, the salt and the hash; never the password. */
    private static final String SCHEMA_ADMIN = "CREATE TABLE IF NOT EXISTS admin("
            + "username VARCHAR PRIMARY KEY, salt VARBINARY NOT NULL, hash VARBINARY NOT NULL)";

    private final Path folder;
    private boolean ready;
    private Path recoveredFrom;

    /** @param folder the folder of the file; it is created if missing */
    public SharksDatabase(Path folder) {
        this.folder = folder.toAbsolutePath();
    }

    /**
     * NFR-22: in the shared {@link DataFolder#data() data folder} next to the program, the same folder as the
     * game history, so starting the game from another folder still finds the same file.
     */
    public static SharksDatabase nextToTheProgram() {
        return new SharksDatabase(DataFolder.data());
    }

    /** @return whether the H2 driver is on the class path */
    public static boolean isDriverAvailable() {
        try {
            Class.forName("org.h2.Driver");
            return true;
        } catch (ClassNotFoundException e) {
            return false;
        }
    }

    /** @return the damaged file that was moved aside when this database was first opened, if there was one */
    public Optional<Path> recoveredFrom() {
        return Optional.ofNullable(recoveredFrom);
    }

    /**
     * Opens a new connection; the caller closes it. The first call creates the folder and the tables, and moves
     * a damaged file aside.
     */
    synchronized Connection connect() throws SQLException {
        if (ready) {
            return open();
        }
        try {
            Files.createDirectories(folder);
        } catch (IOException e) {
            throw new SQLException("Cannot create the data folder " + folder, e);
        }
        Connection c;
        try {
            c = open();
        } catch (SQLException e) {
            if (!DAMAGED.contains(e.getErrorCode())) {
                throw e;
            }
            moveAside();
            c = open();
        }
        try (Statement s = c.createStatement()) {
            s.execute(SCHEMA_QUESTIONS);
            s.execute(SCHEMA_ADMIN);
            for (String step : MIGRATION) {
                s.execute(step);
            }
        } catch (SQLException e) {
            c.close();
            throw e;
        }
        ready = true;
        return c;
    }

    private Connection open() throws SQLException {
        String url = "jdbc:h2:file:" + folder.resolve(FILE_NAME) + ";CIPHER=AES;TRACE_LEVEL_FILE=0";
        // With CIPHER the password is "<file key> <user password>".
        return DriverManager.getConnection(url, USER, FILE_KEY + " " + USER_PASSWORD);
    }

    private void moveAside() throws SQLException {
        Path file = folder.resolve(FILE_NAME + ".mv.db");
        String stamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss"));
        Path aside = folder.resolve(FILE_NAME + ".damaged-" + stamp + ".mv.db");
        try {
            Files.move(file, aside, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException e) {
            throw new SQLException("The database file is damaged and could not be moved aside: " + file, e);
        }
        recoveredFrom = aside;
    }
}
