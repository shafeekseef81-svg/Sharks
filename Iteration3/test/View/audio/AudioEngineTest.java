package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B22: the mixer, checked by the numbers on an engine without a device: fades, crossfades, loops, channels,
 * mute, limiter, the dips of the music, and the tracks that wait or play to their end. Owner: Rakan Ziyan.
 */
class AudioEngineTest {

    static final int RATE = AudioData.RATE;

    /** A constant level: the output then shows the gain directly. */
    static PcmData level(String name, double value, double seconds) {
        float[] s = new float[(int) (RATE * seconds)];
        Arrays.fill(s, (float) value);
        return PcmData.ofMono(name, s);
    }

    /** Renders {@code ms} milliseconds and returns the left channel as -1..1. */
    static float[] render(AudioEngine e, int ms) {
        int frames = RATE * ms / 1000;
        short[] out = new short[frames * 2];
        e.render(out, frames);
        float[] left = new float[frames];
        for (int i = 0; i < frames; i++) {
            left[i] = out[2 * i] / 32767f;
        }
        return left;
    }

    static float last(float[] s) {
        return s[s.length - 1];
    }

    @Test
    @DisplayName("B22: a fade-in reaches full volume in the time asked for, along a sine curve")
    void fadeIn() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("a", level("a", 0.5, 2), 100));
        assertEquals(0.5 * Math.sin(Math.PI / 4), last(render(e, 50)), 0.01, "half way: sin(45 degrees)");
        assertEquals(0.5, last(render(e, 60)), 0.005, "full after 100 ms");
    }

    @Test
    @DisplayName("B22: a crossfade keeps the loudness: the squares of the two volumes always add up to one")
    void equalPowerCrossfade() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("a", level("a", 0.1, 3), 0));
        render(e, 20);
        e.music(AudioEngine.Track.loop("b", level("b", 0.1, 3), 400));
        for (int step = 0; step < 8; step++) {
            render(e, 50);
            double a = e.musicGains().getOrDefault("a", 0.0);
            double b = e.musicGains().getOrDefault("b", 0.0);
            assertEquals(1.0, a * a + b * b, 0.02, "at " + (step + 1) * 50 + " ms: a=" + a + " b=" + b);
        }
        render(e, 50);
        assertEquals(List.of("b"), e.musicPlaying());
        assertFalse(e.musicGains().containsKey("a"), "the old track ends after its fade");
    }

    @Test
    @DisplayName("B22: a loop joins sample-exactly: no gap, no click, no repeated frame")
    void seamlessLoop() {
        float[] ramp = new float[1000];
        for (int i = 0; i < ramp.length; i++) {
            ramp[i] = (i % 500) / 1000f - 0.25f;
        }
        PcmData data = PcmData.ofMono("ramp", ramp);
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("ramp", data, 0));
        float[] out = render(e, 100);                       // 4410 frames: more than four times round
        for (int i = 0; i < out.length; i++) {
            assertEquals(ramp[i % 1000], out[i], 0.0002, "frame " + i);
        }
    }

    @Test
    @DisplayName("B22: music, ambience and effects have their own volumes; the master scales all three")
    void channelsAreIndependent() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("m", level("m", 0.1, 2), 0));
        e.ambience(AudioEngine.Track.loop("a", level("a", 0.2, 2), 0));
        assertEquals(0.3, last(render(e, 100)), 0.002);
        e.volume(AudioEngine.Channel.MUSIC, 0);
        assertEquals(0.2, last(render(e, 300)), 0.002, "music off, ambience on");
        e.volume(AudioEngine.Channel.MUSIC, 1);
        e.volume(AudioEngine.Channel.AMBIENCE, 0.5);
        assertEquals(0.2, last(render(e, 300)), 0.002, "music 0.1 + ambience 0.2 x 0.5");
        e.master(0.5);
        assertEquals(0.1, last(render(e, 300)), 0.002, "the master halves everything");
        e.volume(AudioEngine.Channel.SFX, 0);
        render(e, 300);
        e.effect(level("fx", 0.4, 1), 0, false);
        assertEquals(0.1, last(render(e, 100)), 0.002, "effects at 0 are not heard");
    }

    @Test
    @DisplayName("B22: mute silences everything smoothly, and the music goes on underneath")
    void muteIsSmoothAndKeepsTheMusicGoing() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("m", level("m", 0.5, 5), 0));
        render(e, 100);
        e.muted(true);
        float[] out = render(e, 300);
        assertTrue(out[0] > 0.45, "no jump to zero: it fades");
        assertEquals(0, last(out), 0.0005);
        int before = e.musicPositions().get("m");
        render(e, 100);
        assertTrue(e.musicPositions().get("m") > before, "the music still advances while muted");
        e.muted(false);
        assertEquals(0.5, last(render(e, 300)), 0.005);
    }

    @Test
    @DisplayName("B22: loud moments are limited softly: never clipped, and quiet ones are left untouched")
    void limiter() {
        assertEquals(0.5f, AudioEngine.limit(0.5f));
        assertEquals(-0.8f, AudioEngine.limit(-0.8f));
        for (float x = 0.8f; x < 10; x += 0.05f) {
            assertTrue(AudioEngine.limit(x) < 1f, "below full scale at " + x);
            assertTrue(AudioEngine.limit(x + 0.05f) >= AudioEngine.limit(x), "rising at " + x);
        }
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("m", level("m", 0.9, 1), 0));
        e.ambience(AudioEngine.Track.loop("a", level("a", 0.9, 1), 0));
        e.effect(level("fx", 0.9, 1), 0, false);
        float[] out = render(e, 200);
        float peak = 0;
        for (float v : out) {
            peak = Math.max(peak, Math.abs(v));
        }
        assertTrue(peak <= 0.981f && peak > 0.95f, "2.7 is limited to just under full scale: " + peak);
    }

    @Test
    @DisplayName("B22: a big effect dips the music by 4 dB while it plays, then the music comes back")
    void duckingUnderBigEffects() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.loop("m", level("m", 0.2, 5), 0));
        render(e, 100);
        e.effect(level("capture", 0.001, 0.5), 0, true);
        render(e, 300);
        assertEquals(AudioEngine.DUCK_GAIN, e.musicDuck(), 0.01);
        render(e, 1700);
        assertEquals(1.0, e.musicDuck(), 0.01, "back after the effect");
        e.effect(level("step", 0.001, 0.5), 0, false);
        render(e, 300);
        assertEquals(1.0, e.musicDuck(), 0.01, "a small effect does not dip the music");
    }

    @Test
    @DisplayName("B22: the pause makes the music and the ambience 10 dB quieter, the effects stay as they are")
    void pauseDip() {
        AudioEngine e = AudioEngine.offline();
        e.ambience(AudioEngine.Track.loop("a", level("a", 0.3, 5), 0));
        render(e, 50);
        e.paused(true);
        assertEquals(0.3 * AudioEngine.PAUSE_GAIN, last(render(e, 1500)), 0.003);
        e.effect(level("fx", 0.2, 1), 0, false);
        assertEquals(0.3 * AudioEngine.PAUSE_GAIN + 0.2, last(render(e, 50)), 0.003);
        e.paused(false);
        render(e, 1500);
        assertEquals(1.0, e.musicDuck(), 0.01);
    }

    @Test
    @DisplayName("B22: a held track waits silently where it was and continues from there when it is asked for again")
    void heldTrackResumes() {
        AudioEngine e = AudioEngine.offline();
        PcmData level = level("level", 0.1, 30);
        e.music(AudioEngine.Track.loop("level", level, 0));
        render(e, 1000);
        e.music(AudioEngine.Track.loop("question", level("question", 0.1, 30), 200).holdingOthers());
        render(e, 400);
        int held = e.musicPositions().get("level");
        render(e, 1000);
        assertEquals(held, e.musicPositions().get("level"), "silent and standing still while held");
        assertEquals(List.of("question"), e.musicPlaying());
        e.music(AudioEngine.Track.loop("level", level, 200));
        render(e, 500);
        int now = e.musicPositions().get("level");
        assertTrue(now > held && now <= held + RATE / 2 + AudioEngine.BLOCK, "continues from " + held + ": " + now);
        render(e, 100);
        assertEquals(List.of("level"), e.musicPlaying());
        assertFalse(e.musicPositions().containsKey("question"), "the question music ends after its fade");
    }

    @Test
    @DisplayName("B22: the opening plays to its last note; the next track rises under its ending")
    void openingPlaysToTheEnd() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.once("opening", level("opening", 0.2, 1.0), 0).toTheEnd());
        render(e, 100);
        e.music(AudioEngine.Track.loop("menu", level("menu", 0.2, 10), 300));
        render(e, 10);
        assertEquals(List.of("opening", "menu (next)"), e.musicPlaying(), "the menu waits for the opening");
        render(e, 500);
        assertEquals(1.0, e.musicGains().get("opening"), 1e-9, "the opening is not cut");
        render(e, 300);                                     // 0.91 s: the menu has started 0.7 s in
        assertTrue(e.musicGains().getOrDefault("menu", 0.0) > 0, "the menu rises under the end");
        assertEquals(1.0, e.musicGains().get("opening"), 1e-9, "the opening keeps its own ending");
        render(e, 300);
        assertEquals(List.of("menu"), e.musicPlaying());
    }

    @Test
    @DisplayName("B22: a delayed track is silent first; silence fades everything out; old effects make room")
    void delaySilenceAndEffectLimit() {
        AudioEngine e = AudioEngine.offline();
        e.music(AudioEngine.Track.once("victory", level("victory", 0.2, 2), 0).delayed(300));
        assertEquals(0, last(render(e, 250)), 1e-6);
        assertEquals(0.2, last(render(e, 100)), 0.002);
        e.music(AudioEngine.Track.silence(200));
        assertEquals(0, last(render(e, 300)), 1e-6);
        for (int i = 0; i < AudioEngine.MAX_EFFECTS + 10; i++) {
            e.effect(level("fx" + i, 0.01, 1), 0, false);
        }
        render(e, 10);
        assertEquals(AudioEngine.MAX_EFFECTS, e.effectsPlaying());
    }
}
