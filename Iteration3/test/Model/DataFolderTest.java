package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.jar.JarOutputStream;
import java.util.jar.JarEntry;
import java.io.OutputStream;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** NFR-22 (#138, #139): the shared {@code data/} folder is found from the program, not the working directory. */
class DataFolderTest {

    @Test
    @DisplayName("NFR-22: running from the class folder, data/ is inside it, whatever the working directory")
    void fromTheClassFolder() throws Exception {
        Path classes = Path.of(DataFolder.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertTrue(Files.isDirectory(classes), "the tests run from a class folder: " + classes);
        assertEquals(classes, DataFolder.programFolder());
        assertEquals(classes.resolve("data"), DataFolder.data());
        assertTrue(DataFolder.data().isAbsolute());
    }

    @Test
    @DisplayName("NFR-22: for a JAR, the program folder is the folder that holds the JAR - also with Hebrew "
            + "letters and a space in its name")
    void fromAJar(@TempDir Path temp) throws Exception {
        Path folder = Files.createDirectories(temp.resolve("משחק שרקים"));
        Path jar = folder.resolve("EducationalLudo.jar");
        Path classFile = Path.of(DataFolder.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                .resolve("Model/DataFolder.class");
        try (OutputStream out = Files.newOutputStream(jar); JarOutputStream j = new JarOutputStream(out)) {
            j.putNextEntry(new JarEntry("Model/DataFolder.class"));
            j.write(Files.readAllBytes(classFile));
            j.closeEntry();
        }
        try (URLClassLoader loader = new URLClassLoader(new URL[] {jar.toUri().toURL()}, null)) {
            Class<?> fromJar = loader.loadClass("Model.DataFolder");
            assertEquals(folder.resolve("data"), fromJar.getMethod("data").invoke(null));
        }
    }
}
