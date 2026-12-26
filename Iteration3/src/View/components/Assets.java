package View.components;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;

/**
 * The packed images of the game ({@code res/images}), each decoded once and then kept. A missing or unreadable
 * image is {@code null}, and every caller then paints without it, so a build without assets still plays.
 */
public final class Assets {

    private static final Map<String, Optional<BufferedImage>> IMAGES = new ConcurrentHashMap<>();

    private Assets() {
    }

    /** @return the image {@code name} (without folder or extension), or {@code null} if it is not packed */
    public static BufferedImage image(String name) {
        return IMAGES.computeIfAbsent(name, Assets::read).orElse(null);
    }

    /** Decodes images in the background, so the next screen does not wait for them (NFR-02). */
    public static void preload(String... names) {
        Thread loader = new Thread(() -> {
            for (String name : names) {
                image(name);
            }
        }, "sharks-assets");
        loader.setDaemon(true);
        loader.start();
    }

    private static Optional<BufferedImage> read(String name) {
        String folder = "/images/";
        String file = Assets.class.getResource(folder + name + ".png") != null ? name + ".png" : name + ".jpg";
        return Optional.ofNullable(packed(folder + file));
    }

    /**
     * The one decoder of packed pictures, used for every screen.
     *
     * @param path an absolute resource path, such as {@code /images/menu.jpg}
     * @return the picture, or {@code null} if it is missing or unreadable
     */
    public static BufferedImage packed(String path) {
        try (InputStream in = Assets.class.getResourceAsStream(path)) {
            if (in == null) {
                return null;
            }
            // Decoded through memory. ImageIO's default writes a temporary cache file, and naming the first one
            // seeds SecureRandom, which stalled the first paint for about 0.4 s on the Swing thread.
            // read(ImageInputStream) closes its stream itself; closing it again would throw.
            return ImageIO.read(new MemoryCacheImageInputStream(in));
        } catch (IOException e) {
            System.getLogger(Assets.class.getName()).log(System.Logger.Level.WARNING, "Cannot read " + path, e);
            return null;
        }
    }
}
