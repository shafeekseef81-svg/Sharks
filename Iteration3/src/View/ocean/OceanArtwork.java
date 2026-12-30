package View.ocean;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import javax.imageio.ImageIO;

import Model.DataFolder;
import View.components.Assets;

/**
 * The pictures of the secondary screens. Packed pictures are decoded by {@link Assets}, the loader of every
 * screen; when the program runs without them they are looked for in {@code assets/images/} next to it, then in
 * the source tree. The names are those of the team's asset manifest. A picture that is missing or damaged gives
 * null, and the screens then draw their own background: artwork never stops the game (NFR-11).
 */
public final class OceanArtwork {

    /** The pictures the secondary screens use, by their name in the asset manifest. */
    public enum Art {
        DEEP("setup"), SHARK("menu"), TROPHY("win-white"),
        SEA_EASY("sea-easy"), SEA_MEDIUM("sea-medium"), SEA_HARD("sea-hard"), COMPASS("compass");

        private final String file;

        Art(String file) {
            this.file = file;
        }
    }

    private static final String FOLDER = "assets/images/";
    private static final Map<Art, BufferedImage> LOADED = new EnumMap<>(Art.class);

    private OceanArtwork() {
    }

    /** @return the picture, or null if it is not available; each picture is read at most once */
    public static synchronized BufferedImage get(Art art) {
        if (!LOADED.containsKey(art)) {
            LOADED.put(art, load(art.file));
        }
        return LOADED.get(art);
    }

    private static BufferedImage load(String name) {
        for (String ending : new String[] {".jpg", ".png"}) {
            String path = FOLDER + name + ending;
            BufferedImage packed = Assets.packed("/" + path);   // the loader of every screen
            if (packed != null) {
                return packed;
            }
            for (Path folder : folders()) {
                Path file = folder.resolve(path);
                if (Files.isRegularFile(file)) {
                    try {
                        BufferedImage image = ImageIO.read(file.toFile());
                        if (image != null) {
                            return image;
                        }
                    } catch (IOException e) {
                        // try the next place
                    }
                }
            }
        }
        return null;
    }

    /** The program's folder, the project folder when it runs from {@code build/classes}, the working folder. */
    private static List<Path> folders() {
        List<Path> folders = new ArrayList<>();
        Path program = DataFolder.programFolder();
        folders.add(program);
        if (program.endsWith(Path.of("build", "classes"))) {
            folders.add(program.getParent().getParent());
        }
        folders.add(Path.of("").toAbsolutePath());
        return folders;
    }
}
