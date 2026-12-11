package Model;

import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * The one place that decides where the game keeps its files (NFR-22): {@code data/} in the program's folder.
 * Shared by the question database (T3-01) and the game history (T3-02), as proposed on #139.
 *
 * <p>The folder is found from the program itself (its CodeSource), not from the working directory, so starting
 * the game from another folder, a shortcut or a double-click still finds the same files. Classes that keep files
 * should also take a folder in a constructor, so tests can use a temporary one.
 */
public final class DataFolder {

    /** Name of the folder next to the program. */
    public static final String NAME = "data";

    private DataFolder() {
    }

    /** @return {@code data/} in the {@linkplain #programFolder() program folder}, as an absolute path */
    public static Path data() {
        return programFolder().resolve(NAME);
    }

    /**
     * @return the folder that holds the JAR; the class folder when the game runs from {@code build/classes};
     *         the working directory only if the location cannot be read. During development the files are
     *         therefore in {@code build/classes/data/}, which every {@code build.*} deletes; the JAR's
     *         {@code data/} is kept.
     */
    public static Path programFolder() {
        try {
            Path location = Path.of(DataFolder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
            return (Files.isRegularFile(location) ? location.getParent() : location).toAbsolutePath();
        } catch (URISyntaxException | IllegalArgumentException | java.nio.file.FileSystemNotFoundException
                 | SecurityException | NullPointerException e) {
            // A location that is not a file: URI (review of #156): fall back rather than stop the game.
            return Path.of("").toAbsolutePath();
        }
    }
}
