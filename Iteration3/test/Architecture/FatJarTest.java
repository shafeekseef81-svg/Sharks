package Architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Driver;
import java.sql.ResultSet;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Properties;
import java.util.ServiceLoader;
import java.util.Set;
import java.util.jar.Attributes;
import java.util.jar.JarEntry;
import java.util.jar.JarFile;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The game JAR built by {@code build.bat} / {@code build.sh} is a fat JAR (T3-07, NFR-10): one file that holds the
 * game and the H2 database engine, so {@code java -jar EducationalLudo.jar} needs no {@code lib/} folder.
 *
 * <p>{@code test.bat} / {@code test.sh} build the JAR before the tests run, in the program folder that is the working
 * directory. When the tests run without that JAR (for example from an IDE), these tests are skipped.
 *
 * <p>Owner: Rakan Ziyan.
 */
class FatJarTest {

    private static final Path JAR = Path.of("EducationalLudo.jar");

    @BeforeEach
    void needsTheBuiltJar() {
        assumeTrue(Files.isRegularFile(JAR), "EducationalLudo.jar is built by test.bat / test.sh first");
    }

    @Test
    @DisplayName("T3-07, NFR-10: the manifest starts the game and keeps H2's Multi-Release setting")
    void manifest() throws IOException {
        try (JarFile jar = new JarFile(JAR.toFile())) {
            Attributes main = jar.getManifest().getMainAttributes();
            assertEquals("Controller.Main", main.getValue(Attributes.Name.MAIN_CLASS));
            assertEquals("true", main.getValue(Attributes.Name.MULTI_RELEASE));
        }
    }

    @Test
    @DisplayName("T3-07, NFR-07: the game and H2 are both inside; the game's classes are Java 17, H2's are not newer")
    void contentsAndClassVersions() throws IOException {
        try (JarFile jar = new JarFile(JAR.toFile())) {
            assertTrue(jar.getEntry("Controller/Main.class") != null, "the game");
            assertTrue(jar.getEntry("org/h2/Driver.class") != null, "the H2 engine");
            assertTrue(jar.getEntry("META-INF/services/java.sql.Driver") != null,
                    "the JDBC service entry, so DriverManager finds H2 without Class.forName");
            Set<Integer> ours = new HashSet<>();
            int newest = 0;
            for (Enumeration<JarEntry> e = jar.entries(); e.hasMoreElements(); ) {
                JarEntry entry = e.nextElement();
                String name = entry.getName();
                assertFalse(name.matches("META-INF/[^/]+\\.(SF|RSA|DSA|EC)"), "no signature file: " + name);
                if (!name.endsWith(".class") || name.startsWith("META-INF/versions/")) {
                    continue;
                }
                int major = major(jar, entry);
                if (name.startsWith("org/h2/")) {
                    newest = Math.max(newest, major);
                } else {
                    ours.add(major);
                }
            }
            assertEquals(Set.of(61), ours, "the game is compiled with --release 17");
            assertTrue(newest <= 61, "H2 runs on Java 17: class version " + newest);
        }
    }

    @Test
    @DisplayName("T3-07: copied alone into a new folder with a space in its name, the JAR opens an H2 database")
    void runsFromAFolderWithOnlyTheJar(@TempDir Path temp) throws Exception {
        Path folder = Files.createDirectories(temp.resolve("clean folder"));
        Path copy = Files.copy(JAR, folder.resolve(JAR.getFileName()));
        // The platform loader as parent: java.sql is visible, but nothing from build/ or lib/.
        try (URLClassLoader onlyTheJar = new URLClassLoader(new URL[] {copy.toUri().toURL()},
                ClassLoader.getPlatformClassLoader())) {
            Driver h2 = null;
            for (Driver d : ServiceLoader.load(Driver.class, onlyTheJar)) {
                if (d.getClass().getName().equals("org.h2.Driver")) {
                    h2 = d;
                }
            }
            assertTrue(h2 != null, "the JAR's service entry provides the H2 driver");
            assertEquals(onlyTheJar, h2.getClass().getClassLoader(), "loaded from the copied JAR");
            try (Connection c = h2.connect("jdbc:h2:mem:t307", new Properties());
                 ResultSet r = c.createStatement().executeQuery("SELECT 6 * 7")) {
                assertTrue(r.next());
                assertEquals(42, r.getInt(1));
            }
        }
        assertFalse(Files.exists(folder.resolve("lib")));
    }

    private static int major(JarFile jar, JarEntry entry) throws IOException {
        try (InputStream in = jar.getInputStream(entry)) {
            byte[] head = in.readNBytes(8);
            return ((head[6] & 0xFF) << 8) | (head[7] & 0xFF);
        }
    }
}
