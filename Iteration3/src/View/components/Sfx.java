package View.components;

import java.awt.GraphicsEnvironment;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.LinkedBlockingQueue;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Game sounds (bonus B8, "Tabletop Reef"). Every sound is synthesised here in code: no sound files and no
 * library. Sounds are mixed on one background thread into one audio line, so they can overlap and the game
 * never waits for them.
 *
 * <p>Sound only adds to what the screen already shows; it never carries information of its own. It is
 * silent in instant mode (the tests), on a computer without a display or an audio device, when the player
 * mutes it, or with {@code -Dsharks.sound=off}. Any audio error turns sound off for the session, without a
 * message: the game goes on.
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
        VICTORY
    }

    private static final float RATE = 44_100f;
    private static final Map<Sound, float[]> SAMPLES = new EnumMap<>(Sound.class);
    private static final LinkedBlockingQueue<float[]> QUEUE = new LinkedBlockingQueue<>();
    private static volatile boolean muted;
    private static volatile boolean broken = "off".equalsIgnoreCase(System.getProperty("sharks.sound"));
    private static Thread mixer;
    /** For tests: the sounds asked for, in order (also when silent). */
    private static final List<Sound> requested = new ArrayList<>();

    private Sfx() {
    }

    /** Plays {@code sound} soon, mixed with any sound already playing; returns at once. */
    public static void play(Sound sound) {
        synchronized (requested) {
            requested.add(sound);
            if (requested.size() > 64) {
                requested.remove(0);
            }
        }
        if (!audible()) {
            return;
        }
        float[] samples;
        synchronized (SAMPLES) {
            samples = SAMPLES.computeIfAbsent(sound, Sfx::synthesise);
        }
        startMixer();
        QUEUE.offer(samples);
    }

    /** Whether sound would be heard now. */
    public static boolean audible() {
        return !muted && !broken && !Animations.instant && !GraphicsEnvironment.isHeadless();
    }

    public static boolean isMuted() {
        return muted;
    }

    public static void setMuted(boolean on) {
        muted = on;
    }

    /** For tests: the sounds asked for since the last call, oldest first. */
    public static List<Sound> takeRequested() {
        synchronized (requested) {
            List<Sound> copy = new ArrayList<>(requested);
            requested.clear();
            return copy;
        }
    }

    // ------------------------------------------------------------------ mixing

    private static synchronized void startMixer() {
        if (mixer != null) {
            return;
        }
        mixer = new Thread(Sfx::mixLoop, "sharks-sound");
        mixer.setDaemon(true);
        mixer.start();
    }

    private static void mixLoop() {
        AudioFormat format = new AudioFormat(RATE, 16, 1, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            int chunk = (int) (RATE / 100);                  // 10 ms
            line.open(format, chunk * 2 * 8);
            line.start();
            List<int[]> voices = new ArrayList<>();          // {index into samples} paired with the samples
            List<float[]> playing = new ArrayList<>();
            byte[] out = new byte[chunk * 2];
            while (true) {
                if (playing.isEmpty()) {
                    float[] next = QUEUE.take();               // sleeps while there is nothing to play
                    playing.add(next);
                    voices.add(new int[] {0});
                }
                for (float[] next; (next = QUEUE.poll()) != null; ) {
                    playing.add(next);
                    voices.add(new int[] {0});
                }
                for (int i = 0; i < chunk; i++) {
                    float sum = 0;
                    for (int v = 0; v < playing.size(); v++) {
                        int[] at = voices.get(v);
                        float[] s = playing.get(v);
                        if (at[0] < s.length) {
                            sum += s[at[0]++];
                        }
                    }
                    // Soft limiter: overlapping sounds never clip harshly.
                    float limited = (float) Math.tanh(sum * 1.2);
                    int pcm = (int) (limited * 32767 * 0.8);
                    out[2 * i] = (byte) pcm;
                    out[2 * i + 1] = (byte) (pcm >> 8);
                }
                for (int v = playing.size() - 1; v >= 0; v--) {
                    if (voices.get(v)[0] >= playing.get(v).length) {
                        playing.remove(v);
                        voices.remove(v);
                    }
                }
                line.write(out, 0, out.length);
            }
        } catch (Exception | LinkageError e) {
            broken = true;                                   // no device, or it failed: the game stays silent
            QUEUE.clear();
        }
    }

    // ------------------------------------------------------------------ synthesis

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
