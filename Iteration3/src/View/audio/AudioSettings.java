package View.audio;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.BooleanSupplier;

import Model.DataFolder;

/**
 * The player's sound settings (bonus B22): master, music, ambience and effects volumes from 0 to 100, and mute.
 * They are kept in {@code data/audio.properties} next to the program (NFR-22), so they are the same at the next
 * start. A missing or damaged file gives the defaults; a file that cannot be written is ignored (NFR-11).
 *
 * <p>A slider at 50 is half as loud to the ear, not half the signal: the gain is the square of the position.
 *
 * <p>Owner: Rakan Ziyan.
 */
public final class AudioSettings {

    /** The four volumes. */
    public enum Volume {
        MASTER("master", 85), MUSIC("music", 70), AMBIENCE("ambience", 60), SFX("sfx", 80);

        private final String key;
        private final int byDefault;

        Volume(String key, int byDefault) {
            this.key = key;
            this.byDefault = byDefault;
        }

        public String key() {
            return key;
        }

        public int byDefault() {
            return byDefault;
        }
    }

    private static volatile AudioSettings shared;

    private final Path file;
    private final BooleanSupplier persistent;
    private final int[] values = new int[Volume.values().length];
    private volatile boolean muted;
    private final List<Runnable> listeners = new CopyOnWriteArrayList<>();

    /**
     * @param file       where the settings are kept
     * @param persistent whether the file may be read and written now
     */
    public AudioSettings(Path file, BooleanSupplier persistent) {
        this.file = file;
        this.persistent = persistent;
        for (Volume v : Volume.values()) {
            values[v.ordinal()] = v.byDefault();
        }
        if (persistent.getAsBoolean()) {
            load();
        }
    }

    /**
     * The game's settings in {@code data/audio.properties}. The file is not touched in instant mode (the tests) or
     * without a display, so a test run never leaves a settings file behind.
     */
    public static AudioSettings shared() {
        AudioSettings s = shared;
        if (s == null) {
            synchronized (AudioSettings.class) {
                if (shared == null) {
                    shared = new AudioSettings(DataFolder.data().resolve("audio.properties"),
                            () -> !View.components.Animations.instant && !java.awt.GraphicsEnvironment.isHeadless());
                }
                s = shared;
            }
        }
        return s;
    }

    /** @return the gain of a slider position: 0 at 0, 1 at 100, the square in between */
    public static double gain(int value) {
        double v = clamp(value) / 100.0;
        return v * v;
    }

    private static int clamp(int value) {
        return Math.max(0, Math.min(100, value));
    }

    public int get(Volume volume) {
        return values[volume.ordinal()];
    }

    /** Sets a volume (clamped to 0..100) and tells the listeners; call {@link #save} to keep it. */
    public void set(Volume volume, int value) {
        int v = clamp(value);
        if (values[volume.ordinal()] != v) {
            values[volume.ordinal()] = v;
            changed();
        }
    }

    public boolean muted() {
        return muted;
    }

    /** Mutes or unmutes, tells the listeners and saves at once (the M key has no "OK" button). */
    public void setMuted(boolean on) {
        if (muted != on) {
            muted = on;
            changed();
            save();
        }
    }

    /** @param listener called after every change, on the thread that made it */
    public void addListener(Runnable listener) {
        listeners.add(listener);
    }

    private void changed() {
        for (Runnable l : listeners) {
            l.run();
        }
    }

    /** Reads the file; missing keys and bad values keep their defaults. */
    void load() {
        if (file == null || !Files.isRegularFile(file)) {
            return;
        }
        Properties p = new Properties();
        try (Reader in = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            p.load(in);
        } catch (IOException | IllegalArgumentException e) {
            return;                                         // damaged: the defaults stay
        }
        for (Volume v : Volume.values()) {
            try {
                String text = p.getProperty(v.key());
                if (text != null) {
                    values[v.ordinal()] = clamp(Integer.parseInt(text.trim()));
                }
            } catch (NumberFormatException e) {
                // keeps the default of this one value
            }
        }
        muted = Boolean.parseBoolean(p.getProperty("muted", "false").trim());
    }

    /** @return true if the settings were written; false if not allowed now or the file could not be written */
    public boolean save() {
        if (file == null || !persistent.getAsBoolean()) {
            return false;
        }
        Properties p = new Properties();
        for (Volume v : Volume.values()) {
            p.setProperty(v.key(), Integer.toString(get(v)));
        }
        p.setProperty("muted", Boolean.toString(muted));
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            try (Writer out = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                p.store(out, "Educational Ludo - sound settings (0-100)");
            }
            return true;
        } catch (IOException | RuntimeException e) {
            return false;
        }
    }
}
