package View.components;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import View.audio.AudioDirector;
import View.audio.AudioEngine;
import View.audio.AudioSettings;
import View.audio.SoundEffect;

/**
 * Game sounds (bonus B8, "Tabletop Reef"; recorded sounds since bonus B22). The game's screens call
 * {@link #play} at the moment a sound belongs to, exactly as in B8. Since B22, each call plays the recorded
 * sound of the Premium Ocean Edition ({@link SoundEffect} of the same name). The {@link AudioDirector} plays
 * it on the effects channel, mixed with the music and the ambience. B8's own mixing line is gone, so nothing is
 * heard twice. The sound B8 makes in code ({@link #synthesise}) is now the fallback, used when a recorded file
 * is missing.
 *
 * <p>Moments that had no sound in B8 (a button, a screen change, a new turn, the dice landing...) are not added
 * here. The screen announces them through {@link VisualEvents}, and the audio system gives them their sounds.
 *
 * <p>Sound only adds to what the screen already shows; it never carries information of its own. It is
 * silent in instant mode (the tests), on a computer without a display or an audio device, when the player
 * mutes it, or with {@code -Dsharks.sound=off}. Any audio error turns sound off for the session, without a
 * message: the game goes on. Mute is kept with the other sound settings ({@link AudioSettings}): it mutes the
 * music and the ambience too, and it is remembered between runs.
 */
public final class Sfx {

    /** The sounds of the game. */
    public enum Sound {
        /** The dice tumble on the table. */
        ROLL,
        /** A piece touches a square on its way. */
        STEP,
        /** A piece lands on its final square. */
        LAND,
        /** A captured piece is knocked back to its castle. */
        CAPTURE,
        /** A right answer. */
        CORRECT,
        /** A wrong answer, or no answer. */
        WRONG,
        /** A surprise square. */
        SURPRISE,
        /** A piece reaches the finish. */
        FINISH,
        /** The game is won. */
        VICTORY;

        /** @return the recorded effect this sound plays (B22) */
        public SoundEffect effect() {
            return SoundEffect.valueOf(name());
        }
    }

    private static final float RATE = 44_100f;
    private static final boolean OFF = "off".equalsIgnoreCase(System.getProperty("sharks.sound"));
    /** For tests: the sounds asked for, in order (also when silent). */
    private static final List<Sound> requested = new ArrayList<>();

    private Sfx() {
    }

    /**
     * Plays {@code sound} soon, mixed with any sound already playing; returns at once. The audio system decides
     * whether it is heard (sound on, not muted, not too soon after the same sound).
     */
    public static void play(Sound sound) {
        synchronized (requested) {
            requested.add(sound);
            if (requested.size() > 64) {
                requested.remove(0);
            }
        }
        AudioDirector.shared().effect(sound.effect(), () -> synthesise(sound));
    }

    /** Whether sound would be heard now. */
    public static boolean audible() {
        return !isMuted() && !OFF && !Animations.instant && !GraphicsEnvironment.isHeadless()
                && !AudioEngine.shared().failed();
    }

    public static boolean isMuted() {
        return AudioSettings.shared().muted();
    }

    /** Mutes or unmutes all the game's sound: effects, music and ambience (M key, the Sound switches). */
    public static void setMuted(boolean on) {
        AudioDirector.shared();                             // it follows the settings and tells the mixer
        AudioSettings.shared().setMuted(on);
    }

    /** For tests: the sounds asked for since the last call, oldest first. */
    public static List<Sound> takeRequested() {
        synchronized (requested) {
            List<Sound> copy = new ArrayList<>(requested);
            requested.clear();
            return copy;
        }
    }

    // ------------------------------------------------------------------ synthesis

    /** B8's sound made in code: the fallback when the recorded file of {@code sound} is missing. */
    static float[] synthesise(Sound sound) {
        Random noise = new Random(sound.ordinal() * 7919L);
        return switch (sound) {
            case ROLL -> {
                // Six clacks that come faster and softer, like a die tumbling to rest.
                float[] s = new float[(int) (RATE * 0.55)];
                double t = 0;
                double gap = 0.11;
                double loud = 0.55;
                for (int i = 0; i < 6; i++) {
                    addClack(s, t, loud, 1700 + noise.nextInt(900), noise);
                    t += gap;
                    gap *= 0.72;
                    loud *= 0.8;
                }
                yield s;
            }
            case STEP -> tok(0.05, 880, 0.18, noise);
            case LAND -> tok(0.11, 440, 0.42, noise);
            case CAPTURE -> {
                float[] s = new float[(int) (RATE * 0.38)];
                // A falling whoosh, then a thump.
                for (int i = 0; i < s.length; i++) {
                    double t = i / RATE;
                    double env = Math.sin(Math.PI * Math.min(1, t / 0.26)) * (t < 0.26 ? 1 : 0);
                    s[i] += (float) ((noise.nextFloat() * 2 - 1) * env * 0.25 * (1 - t / 0.3));
                }
                mix(s, tok(0.14, 160, 0.6, noise), 0.24);
                yield s;
            }
            case CORRECT -> notes(new double[] {784, 1175}, 0.09, 0.30, 0.35);
            case WRONG -> notes(new double[] {330, 247}, 0.13, 0.26, 0.30);
            case SURPRISE -> notes(new double[] {988, 1319, 1568, 2093}, 0.055, 0.22, 0.22);
            case FINISH -> notes(new double[] {659, 784, 988}, 0.08, 0.32, 0.30);
            case VICTORY -> notes(new double[] {523, 659, 784, 1047, 784, 1047}, 0.12, 0.55, 0.32);
        };
    }

    /** A short wooden knock: a damped tone with a click. */
    private static float[] tok(double seconds, double hz, double loud, Random noise) {
        float[] s = new float[(int) (RATE * seconds)];
        for (int i = 0; i < s.length; i++) {
            double t = i / RATE;
            double env = Math.exp(-t * 38);
            double click = i < 90 ? (noise.nextFloat() * 2 - 1) * (1 - i / 90.0) * 0.6 : 0;
            s[i] = (float) ((Math.sin(2 * Math.PI * hz * t) * 0.8 + Math.sin(2 * Math.PI * hz * 2.7 * t) * 0.2 + click)
                    * env * loud);
        }
        return s;
    }

    private static void addClack(float[] s, double at, double loud, int hz, Random noise) {
        int start = (int) (at * RATE);
        int len = (int) (RATE * 0.035);
        for (int i = 0; i < len && start + i < s.length; i++) {
            double t = i / RATE;
            double env = Math.exp(-t * 120);
            s[start + i] += (float) ((Math.sin(2 * Math.PI * hz * t) * 0.6 + (noise.nextFloat() * 2 - 1) * 0.4)
                    * env * loud);
        }
    }

    /** Bell-like notes one after another, each ringing out (a soft chime, not a beep). */
    private static float[] notes(double[] hz, double spacing, double ring, double loud) {
        float[] s = new float[(int) (RATE * (spacing * hz.length + ring))];
        for (int n = 0; n < hz.length; n++) {
            int start = (int) (RATE * spacing * n);
            for (int i = 0; start + i < s.length; i++) {
                double t = i / RATE;
                double env = Math.min(1, t / 0.004) * Math.exp(-t * (4.5 / ring));
                double tone = Math.sin(2 * Math.PI * hz[n] * t) * 0.75 + Math.sin(2 * Math.PI * hz[n] * 2 * t) * 0.18
                        + Math.sin(2 * Math.PI * hz[n] * 3.01 * t) * 0.07;
                s[start + i] += (float) (tone * env * loud);
            }
        }
        return s;
    }

    private static void mix(float[] into, float[] add, double atSeconds) {
        int start = (int) (atSeconds * RATE);
        for (int i = 0; i < add.length && start + i < into.length; i++) {
            into[start + i] += add[i];
        }
    }
}
