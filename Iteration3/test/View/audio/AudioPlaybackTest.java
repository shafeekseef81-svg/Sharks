package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.GraphicsEnvironment;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.DataLine;
import javax.sound.sampled.SourceDataLine;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B22: playback through the real Java Sound device, with the master volume at zero so nothing is heard. The
 * real (decoded) assets play in real time, loop, and effects start and end. Skipped on a computer without a
 * display or an audio device (for example the CI servers). Owner: Rakan Ziyan.
 */
class AudioPlaybackTest {

    private static boolean deviceAvailable() {
        AudioFormat format = new AudioFormat(AudioData.RATE, 16, 2, true, false);
        try {
            return AudioSystem.isLineSupported(new DataLine.Info(SourceDataLine.class, format));
        } catch (RuntimeException e) {
            return false;
        }
    }

    private static void waitFor(BooleanSupplier condition, long ms) throws InterruptedException {
        long end = System.currentTimeMillis() + ms;
        while (!condition.getAsBoolean() && System.currentTimeMillis() < end) {
            Thread.sleep(20);
        }
    }

    @Test
    @DisplayName("B22: on the real device the decoded music plays in real time, loops, and effects come and go")
    void realDevice() throws InterruptedException {
        assumeFalse(GraphicsEnvironment.isHeadless(), "no display");
        assumeTrue(deviceAvailable(), "no audio device");
        AudioLibrary library = AudioLibrary.folder(AudioAssetsTest.SOUNDS);
        AudioEngine engine = AudioEngine.withDevice(() -> true);
        engine.master(0);                                   // the line runs; nothing is heard
        try {
            AudioData music = library.music("music-easy");
            engine.music(AudioEngine.Track.loop("music-easy", music, 0));
            waitFor(() -> engine.musicPositions().getOrDefault("music-easy", 0) > 0, 3000);
            assumeFalse(engine.failed(), "the device could not be opened (busy or missing)");
            assertTrue(engine.musicPositions().getOrDefault("music-easy", 0) > 0, "the music started");
            // A Windows (DirectSound) line takes about a second to start draining after it opens: measure after it.
            Thread.sleep(1500);
            long start = System.nanoTime();
            int from = engine.musicPositions().get("music-easy");
            Thread.sleep(2000);
            int played = engine.musicPositions().get("music-easy") - from;
            double seconds = (System.nanoTime() - start) / 1e9;
            assertEquals(1.0, played / (double) AudioData.RATE / seconds, 0.08,
                    "real time: " + played + " frames in " + seconds + " s");
            assertFalse(engine.failed(), "decoding kept up with the device");

            // A short loop goes round several times on the device and keeps playing.
            float[] tone = new float[AudioData.RATE / 5];
            for (int i = 0; i < tone.length; i++) {
                tone[i] = (float) (0.3 * Math.sin(2 * Math.PI * 440 * i / AudioData.RATE));
            }
            engine.music(AudioEngine.Track.loop("tone", PcmData.ofMono("tone", tone), 0));
            Thread.sleep(800);
            assertEquals(List.of("tone"), engine.musicPlaying(), "a sound that did not loop would have ended");
            int at = engine.musicPositions().get("tone");
            assertTrue(at >= 0 && at <= tone.length, "it went round and is inside the loop again: " + at);

            engine.effect(library.effect("sfx-capture", SoundEffect.CAPTURE::synthesise), 0, true);
            waitFor(() -> engine.effectsPlaying() == 1, 1000);
            assertEquals(1, engine.effectsPlaying(), "the effect started");
            waitFor(() -> engine.effectsPlaying() == 0, 2000);
            assertEquals(0, engine.effectsPlaying(), "and ended after its 0.7 s");
            assertEquals(Set.of(), library.fallbacks(), "the real files were played");
        } finally {
            engine.stopAll(0);
        }
    }
}
