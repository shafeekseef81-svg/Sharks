package Architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * The Windows scripts name every package, while the Unix scripts find the sources themselves. A package missing from
 * {@code build.bat} breaks only the Windows build, and one missing from {@code test.bat} is skipped without a word;
 * the CI runs the Unix scripts, so these tests are what notices it. Also: the pictures are inside the JAR.
 */
class BuildScriptsTest {

    private static final Path JAR = Path.of("EducationalLudo.jar");
    private static final Path PICTURES = Path.of("assets", "images");

    @Test
    @DisplayName("build.bat compiles every package of src, and test.bat every package of test")
    void theWindowsScriptsNameEveryPackage() throws IOException {
        assertEquals(List.of(), missingPackages("src", "build.bat"), "missing from build.bat");
        assertEquals(List.of(), missingPackages("test", "test.bat"), "missing from test.bat");
    }

    @Test
    @DisplayName("NFR-10: a JAR copied alone into another folder still has every picture, and each one can be read")
    void thePicturesAreInsideTheJar(@TempDir Path temp) throws Exception {
        assumeTrue(Files.isRegularFile(JAR), "EducationalLudo.jar is built by test.bat / test.sh first");
        Path copy = Files.copy(JAR, Files.createDirectories(temp.resolve("clean folder")).resolve("game.jar"));
        List<String> names;
        try (Stream<Path> files = Files.list(PICTURES)) {
            names = files.map(f -> f.getFileName().toString()).sorted().toList();
        }
        assertEquals(7, names.size(), "pictures in " + PICTURES + ": " + names);
        // The platform loader as parent: nothing from build/ or assets/ can stand in for the JAR.
        try (URLClassLoader onlyTheJar = new URLClassLoader(new URL[] {copy.toUri().toURL()},
                ClassLoader.getPlatformClassLoader())) {
            for (String name : names) {
                try (InputStream in = onlyTheJar.getResourceAsStream("assets/images/" + name)) {
                    assertNotNull(in, name + " is not in the JAR");
                    assertNotNull(ImageIO.read(in), name + " cannot be read");
                }
            }
            // The program's own loader asks for the same names.
            Class<?> art = onlyTheJar.loadClass("View.ocean.OceanArtwork$Art");
            var get = onlyTheJar.loadClass("View.ocean.OceanArtwork").getMethod("get", art);
            assertEquals(names.size(), art.getEnumConstants().length);
            for (Object picture : art.getEnumConstants()) {
                assertNotNull(get.invoke(null, picture), "the program does not find " + picture);
            }
        }
    }

    private static List<String> missingPackages(String root, String script) throws IOException {
        String text = Files.readString(Path.of(script));
        TreeSet<String> packages = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of(root))) {
            files.filter(f -> f.toString().endsWith(".java"))
                    .forEach(f -> packages.add(f.getParent().toString().replace('/', '\\') + "\\*.java"));
        }
        return packages.stream().filter(p -> !text.contains(p)).toList();
    }
}
