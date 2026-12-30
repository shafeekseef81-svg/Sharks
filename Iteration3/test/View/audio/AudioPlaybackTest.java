package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.GraphicsEnvironment;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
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
 * display or an audio device (for example the Windows and Ubuntu CI servers).
 *
 * <p>Real time is measured in three windows and judged by their median. A real rate error shows in every window,
 * while a shared server that pauses the process for a moment spoils only one (macOS CI, run 52134224029: 0.89 in a
 * single window, with the same code passing in four other runs). Whether decoding and mixing keep up is checked
 * separately, without a device, so that check never depends on the server's timing. Owner: Rakan Ziyan.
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

    /** Real-time windows on the device, judged by their median. */
    private static final int WINDOWS = 3;
    private static final long WINDOW_MS = 2000;

    private static double median(double[] values) {
        double[] sorted = values.clone();
        Arrays.sort(sorted);
        return sorted[sorted.length / 2];
    }

    private static void waitFor(BooleanSupplier condition, long ms) throws InterruptedException {
        long end = System.currentTimeMillis() + ms;
        while (!condition.getAsBoolean() && System.currentTimeMillis() < end) {
            Thread.sleep(20);
        }
    }

    @Test
    @DisplayName("B22: decoding and mixing the music is at least 10 times faster than real time (no device needed)")
    void decodingKeepsUp() {
        AudioLibrary library = AudioLibrary.folder(AudioAssetsTest.SOUNDS);
        AudioEngine engine = AudioEngine.offline();
        engine.music(AudioEngine.Track.loop("music-easy", library.music("music-easy"), 0));
        engine.ambience(AudioEngine.Track.loop("amb-easy", library.ambience("amb-easy"), 0));
        short[] out = new short[AudioEngine.BLOCK * 2];
        double seconds = 10;                                // of sound
        int blocks = (int) (seconds * AudioData.RATE) / AudioEngine.BLOCK;
        double best = Double.MAX_VALUE;
        for (int run = 0; run < 3; run++) {                 // the best of three: the first warms up the JIT
            long start = System.nanoTime();
            for (int i = 0; i < blocks; i++) {
                engine.render(out, AudioEngine.BLOCK);
            }
            best = Math.min(best, (System.nanoTime() - start) / 1e9);
        }
        assertTrue(best < seconds / 10, seconds + " s of music and ambience took " + best + " s to render");
        assertEquals(Set.of(), library.fallbacks(), "the real files were decoded");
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
            double[] rates = new double[WINDOWS];
            StringBuilder seen = new StringBuilder();
            for (int w = 0; w < WINDOWS; w++) {
                long start = System.nanoTime();
                int from = engine.musicPositions().get("music-easy");
                Thread.sleep(WINDOW_MS);
                int played = engine.musicPositions().get("music-easy") - from;
                double seconds = (System.nanoTime() - start) / 1e9;
                rates[w] = played / (double) AudioData.RATE / seconds;
                seen.append(String.format(Locale.ROOT, " [%d frames in %.3f s = %.3f]", played, seconds, rates[w]));
                assertTrue(played > 0, "the music kept playing:" + seen);
            }
            assertEquals(1.0, median(rates), 0.08, "real time, median of" + seen);
            assertFalse(engine.failed(), "the device kept running");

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
