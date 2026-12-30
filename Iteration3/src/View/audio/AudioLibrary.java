package View.audio;

import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Finds the sounds of the game and keeps them once loaded. The files are inside the program (the JAR, or
 * {@code build/classes} during development) under {@code /audio/music}, {@code /audio/ambience} and
 * {@code /audio/sfx}.
 *
 * <p>A missing or unreadable file never stops the game: the music and the ambience fall back to a quiet sound
 * made here in code, and an effect falls back to {@link SoundEffect#synthesise} (asset manifest, section 4). The
 * fallbacks used are listed by {@link #fallbacks()}.
 *
 * <p>Part of bonus B22 (audio system). Owner: Rakan Ziyan.
 */
public final class AudioLibrary {

    private static final AudioLibrary SHARED = new AudioLibrary(path -> AudioLibrary.class.getResourceAsStream(path));

    private final Function<String, InputStream> opener;
    private final Map<String, AudioData> cache = new HashMap<>();
    private final Set<String> fallbacks = new LinkedHashSet<>();

    /** @param opener opens a resource path such as {@code /audio/music/music-menu.wav}; null if it is missing */
    public AudioLibrary(Function<String, InputStream> opener) {
        this.opener = opener;
    }

    /** The game's sounds, from the program's own files. */
    public static AudioLibrary shared() {
        return SHARED;
    }

    /**
     * The sounds of a folder laid out as {@code resources/audio} ({@code music/}, {@code ambience/}, {@code sfx/}).
     * Used by the tests and the tools, and by the game until the build scripts copy the sounds into the JAR.
     */
    public static AudioLibrary folder(java.nio.file.Path root) {
        return new AudioLibrary(path -> {
            java.nio.file.Path file = root.resolve(path.replaceFirst("^/audio/", ""));
            try {
                return java.nio.file.Files.isRegularFile(file) ? java.nio.file.Files.newInputStream(file) : null;
            } catch (IOException e) {
                return null;
            }
        });
    }

    /** @return the music track {@code name} (such as {@code music-menu}), or a made-up pad if it is missing */
    public AudioData music(String name) {
        return load("/audio/music/" + name + ".wav", name, () -> pad(name));
    }

    /** @return the ambience {@code name} (such as {@code amb-easy}), or soft made-up surf if it is missing */
    public AudioData ambience(String name) {
        return load("/audio/ambience/" + name + ".wav", name, () -> surf(name));
    }

    /** @return the effect {@code name} (such as {@code sfx-roll}), or {@code fallback} made into sound */
    public AudioData effect(String name, Supplier<float[]> fallback) {
        return load("/audio/sfx/" + name + ".wav", name, () -> PcmData.ofMono(name, fallback.get()));
    }

    /** @return the names of the sounds that were missing and replaced by sound made in code */
    public synchronized Set<String> fallbacks() {
        return Set.copyOf(fallbacks);
    }

    private synchronized AudioData load(String path, String name, Supplier<AudioData> fallback) {
        AudioData known = cache.get(path);
        if (known != null) {
            return known;
        }
        AudioData data;
        try (InputStream in = opener.apply(path)) {
            if (in == null) {
                throw new IOException(path + " is missing");
            }
            data = WavFile.read(name, in);
        } catch (IOException | RuntimeException e) {
            data = fallback.get();
            fallbacks.add(name);
        }
        cache.put(path, data);
        return data;
    }

    // ------------------------------------------------------------------ fallbacks made in code

    /** Loop length of the made-up sounds: 8 s, so that every partial below fits a whole number of cycles. */
    static final int LOOP_FRAMES = AudioData.RATE * 8;

    /**
     * A slow, quiet chord that loops without a seam: every frequency is a multiple of 1/8 Hz, so after 8 s each
     * wave is back where it started. The root depends on the name, so scenes still differ.
     */
    static PcmData pad(String name) {
        double[] roots = {55.0, 61.75, 65.375, 73.375};
        double root = roots[Math.floorMod(name.hashCode(), roots.length)];
        double[] ratios = {1, 1.5, 2, 2.5, 3};
        float[] left = new float[LOOP_FRAMES];
        float[] right = new float[LOOP_FRAMES];
        for (int p = 0; p < ratios.length; p++) {
            double f = Math.round(root * ratios[p] * 8) / 8.0;
            double amp = 0.05 / (p + 1);
            for (int i = 0; i < LOOP_FRAMES; i++) {
                double t = i / (double) AudioData.RATE;
                double swell = 0.75 + 0.25 * Math.sin(2 * Math.PI * t / 8 * (p % 2 + 1));
                left[i] += (float) (Math.sin(2 * Math.PI * f * t) * amp * swell);
                right[i] += (float) (Math.sin(2 * Math.PI * (f + 0.125) * t) * amp * swell);
            }
        }
        return PcmData.ofStereo(name, left, right);
    }

    /** Soft low noise that swells like distant surf; the end is crossfaded into the start, so it loops. */
    static PcmData surf(String name) {
        int fade = AudioData.RATE;
        float[] raw = new float[LOOP_FRAMES + fade];
        Random noise = new Random(name.hashCode());
        double low = 0;
        for (int i = 0; i < raw.length; i++) {
            low += (noise.nextGaussian() - low) * 0.02;    // a gentle low-pass: rumble, not hiss
            double t = i / (double) AudioData.RATE;
            raw[i] = (float) (low * 0.35 * (0.6 + 0.4 * Math.sin(2 * Math.PI * t / 4)));
        }
        float[] loop = new float[LOOP_FRAMES];
        System.arraycopy(raw, 0, loop, 0, LOOP_FRAMES);
        for (int i = 0; i < fade; i++) {
            double w = i / (double) fade;
            loop[i] = (float) (raw[LOOP_FRAMES + i] * Math.cos(w * Math.PI / 2) + raw[i] * Math.sin(w * Math.PI / 2));
        }
        return PcmData.ofMono(name, loop);
    }
}
