package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Bonus B22: the sound settings and their file. Only temporary folders are used. Owner: Rakan Ziyan. */
class AudioSettingsTest {

    @TempDir
    Path temp;

    private Path file() {
        return temp.resolve("data").resolve("audio.properties");
    }

    @Test
    @DisplayName("B22: the volumes and mute are kept in data/audio.properties and read at the next start")
    void savedAndReadAgain() {
        AudioSettings first = new AudioSettings(file(), () -> true);
        assertEquals(AudioSettings.Volume.MUSIC.byDefault(), first.get(AudioSettings.Volume.MUSIC));
        first.set(AudioSettings.Volume.MUSIC, 33);
        first.set(AudioSettings.Volume.SFX, 100);
        assertTrue(first.save());
        first.setMuted(true);
        AudioSettings next = new AudioSettings(file(), () -> true);
        assertEquals(33, next.get(AudioSettings.Volume.MUSIC));
        assertEquals(100, next.get(AudioSettings.Volume.SFX));
        assertEquals(AudioSettings.Volume.MASTER.byDefault(), next.get(AudioSettings.Volume.MASTER));
        assertTrue(next.muted(), "mute is saved at once");
    }

    @Test
    @DisplayName("B22: values are kept between 0 and 100; a damaged file keeps the defaults of what it cannot give")
    void clampedAndRobust() throws IOException {
        AudioSettings s = new AudioSettings(file(), () -> true);
        s.set(AudioSettings.Volume.AMBIENCE, 250);
        assertEquals(100, s.get(AudioSettings.Volume.AMBIENCE));
        s.set(AudioSettings.Volume.AMBIENCE, -5);
        assertEquals(0, s.get(AudioSettings.Volume.AMBIENCE));
        Files.createDirectories(file().getParent());
        Files.writeString(file(), "music=loud\nsfx= 12 \nmaster=999\n\\u00zz broken", StandardCharsets.UTF_8);
        AudioSettings read = new AudioSettings(file(), () -> true);
        assertEquals(AudioSettings.Volume.MUSIC.byDefault(), read.get(AudioSettings.Volume.MUSIC));
        Files.writeString(file(), "music=loud\nsfx= 12 \nmaster=999\n", StandardCharsets.UTF_8);
        read = new AudioSettings(file(), () -> true);
        assertEquals(AudioSettings.Volume.MUSIC.byDefault(), read.get(AudioSettings.Volume.MUSIC), "not a number");
        assertEquals(12, read.get(AudioSettings.Volume.SFX));
        assertEquals(100, read.get(AudioSettings.Volume.MASTER), "clamped");
        assertFalse(read.muted());
    }

    @Test
    @DisplayName("B22: when the file must not be touched (tests), nothing is read or written")
    void notPersistentWritesNothing() {
        AudioSettings s = new AudioSettings(file(), () -> false);
        s.set(AudioSettings.Volume.MUSIC, 10);
        s.setMuted(true);
        assertFalse(s.save());
        assertFalse(Files.exists(file()));
        assertFalse(Files.exists(file().getParent()));
    }

    @Test
    @DisplayName("B22: a slider position is squared into a gain, so 50 sounds about half as loud")
    void gainCurve() {
        assertEquals(0.0, AudioSettings.gain(0));
        assertEquals(0.25, AudioSettings.gain(50), 1e-9);
        assertEquals(1.0, AudioSettings.gain(100));
        assertEquals(1.0, AudioSettings.gain(150), "clamped");
    }

    @Test
    @DisplayName("B22: listeners hear every real change, and only real changes")
    void listeners() {
        AudioSettings s = new AudioSettings(null, () -> false);
        AtomicInteger calls = new AtomicInteger();
        s.addListener(calls::incrementAndGet);
        s.set(AudioSettings.Volume.MUSIC, 40);
        s.set(AudioSettings.Volume.MUSIC, 40);
        s.setMuted(true);
        s.setMuted(true);
        assertEquals(2, calls.get());
    }
}
