package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B22: the 32 sounds inside the program match the asset manifest, every effect of the game has its file,
 * and missing files fall back to sound made in code. Owner: Rakan Ziyan.
 */
class AudioAssetsTest {

    /** Music: name, whether it loops, tempo (loops must be whole 4/4 bars), length when it does not loop. */
    private static final Object[][] MUSIC = {
        {"music-opening", false, 0, 8.0},
        {"music-menu", true, 64, 0.0},
        {"music-setup", true, 80, 0.0},
        {"music-easy", true, 80, 0.0},
        {"music-medium", true, 96, 0.0},
        {"music-hard", true, 120, 0.0},
        {"music-question", true, 64, 0.0},
        {"music-final", true, 120, 0.0},
        {"music-victory", false, 0, 24.0},
    };
    private static final List<String> AMBIENCE = List.of("amb-underwater", "amb-easy", "amb-medium", "amb-hard");
    private static final Object[][] SFX = {
        {"sfx-button", 0.08}, {"sfx-screen", 0.40}, {"sfx-turn", 0.40}, {"sfx-tail-slap", 0.35}, {"sfx-roll", 0.60},
        {"sfx-dice-land", 0.20}, {"sfx-six", 0.80}, {"sfx-special-die", 0.80}, {"sfx-step", 0.08},
        {"sfx-land", 0.20}, {"sfx-capture", 0.70}, {"sfx-double-block", 0.50}, {"sfx-protection", 0.60},
        {"sfx-correct", 0.70}, {"sfx-wrong", 0.60}, {"sfx-surprise", 1.20}, {"sfx-finish", 1.20},
        {"sfx-victory", 1.50}, {"sfx-thunder", 3.00},
    };

    /** The sounds as they are in the repository (test.sh runs in Iteration3). */
    static final Path SOUNDS = Path.of("resources", "audio");

    private final AudioLibrary library = AudioLibrary.folder(SOUNDS);

    @Test
    @DisplayName("B22: the nine music tracks are stereo IMA ADPCM; the loops are whole bars, the others full length")
    void music() {
        for (Object[] m : MUSIC) {
            AudioData d = library.music((String) m[0]);
            assertInstanceOf(ImaAdpcm.Data.class, d, m[0] + " is compressed");
            assertEquals(2, d.channels(), m[0] + " stereo");
            if ((Boolean) m[1]) {
                double bars = d.seconds() / (240.0 / (Integer) m[2]);
                assertEquals(Math.round(bars), bars, 0.01, m[0] + ": " + bars + " bars, so the loop keeps the beat");
                assertTrue(d.seconds() >= 20, m[0] + " is long enough not to tire");
            } else {
                assertEquals((Double) m[3], d.seconds(), 0.001, m[0].toString());
            }
        }
        assertEquals(Set.of(), library.fallbacks());
    }

    @Test
    @DisplayName("B22: the four ambiences are 30 s mono IMA ADPCM loops")
    void ambience() {
        for (String name : AMBIENCE) {
            AudioData d = library.ambience(name);
            assertInstanceOf(ImaAdpcm.Data.class, d, name);
            assertEquals(1, d.channels(), name);
            assertEquals(30.0, d.seconds(), 0.001, name);
        }
        assertEquals(Set.of(), library.fallbacks());
    }

    @Test
    @DisplayName("B22: the 19 effects are mono PCM within the manifest's length, and each sound of the game has one")
    void effects() {
        for (Object[] s : SFX) {
            AudioData d = library.effect((String) s[0], () -> new float[] {1});
            assertInstanceOf(PcmData.class, d, s[0].toString());
            assertEquals(1, d.channels(), s[0].toString());
            assertTrue(d.seconds() <= (Double) s[1] + 0.001, s[0] + " is " + d.seconds() + " s");
        }
        assertEquals(SFX.length, SoundEffect.values().length, "one file per effect");
        for (SoundEffect sound : SoundEffect.values()) {
            library.effect(sound.file(), () -> new float[] {1});
        }
        assertEquals(Set.of(), library.fallbacks(), "every sound of the game finds its file");
    }

    @Test
    @DisplayName("B22: the sounds are recorded as AI-generated originals")
    void provenance() throws IOException {
        String text = Files.readString(SOUNDS.resolve("PROVENANCE.txt"), StandardCharsets.UTF_8);
        assertTrue(text.contains("AI-generated"));
        for (Object[] s : SFX) {
            assertTrue(text.contains((String) s[0]), s[0] + " has its prompt");
        }
    }

    @Test
    @DisplayName("B22: a missing file falls back to sound made in code, once, and the game is told which")
    void fallbacks() {
        AudioLibrary empty = new AudioLibrary(path -> null);
        AudioData pad = empty.music("music-menu");
        assertEquals(2, pad.channels());
        assertEquals(AudioLibrary.LOOP_FRAMES, pad.frames());
        assertSame(pad, empty.music("music-menu"), "made once, then kept");
        AudioData surf = empty.ambience("amb-hard");
        assertEquals(1, surf.channels());
        AudioData fx = empty.effect("sfx-roll", SoundEffect.ROLL::synthesise);
        assertEquals(SoundEffect.ROLL.synthesise().length, fx.frames());
        assertEquals(Set.of("music-menu", "amb-hard", "sfx-roll"), empty.fallbacks());
        AudioLibrary broken = new AudioLibrary(path -> new java.io.ByteArrayInputStream(new byte[] {1, 2, 3}));
        broken.music("music-hard");
        assertEquals(Set.of("music-hard"), broken.fallbacks(), "an unreadable file is a missing file");
    }

    @Test
    @DisplayName("B22: every effect has a fallback made in code: short, audible and not too loud")
    void effectFallbacks() {
        for (SoundEffect sound : SoundEffect.values()) {
            float[] s = sound.synthesise();
            assertTrue(s.length > 0 && s.length <= AudioData.RATE, sound + " lasts " + s.length + " frames");
            float peak = 0;
            for (float v : s) {
                peak = Math.max(peak, Math.abs(v));
            }
            assertTrue(peak > 0.05 && peak <= 1.0, sound + " peaks at " + peak);
        }
    }

    @Test
    @DisplayName("B22: the made-up music and surf loop without a jump at the join")
    void fallbacksLoopCleanly() {
        for (PcmData d : new PcmData[] {AudioLibrary.pad("music-easy"), AudioLibrary.surf("amb-easy")}) {
            short[] s = d.samples();
            int ch = d.channels();
            double step = 0;
            for (int i = ch; i < s.length; i++) {
                step = Math.max(step, Math.abs(s[i] - s[i - ch]));
            }
            for (int c = 0; c < ch; c++) {
                double jump = Math.abs(s[c] - s[s.length - ch + c]);
                assertTrue(jump <= step * 1.5, d.name() + ": join " + jump + " vs largest step " + step);
            }
        }
    }
}
