package View.audio;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.BooleanSupplier;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * The mixer of the game (bonus B22): music, ambience and sound effects on three channels, mixed on one
 * background thread into one Java Sound line (44.1 kHz, 16-bit, stereo).
 *
 * <p><b>Threads.</b> Every public method only queues a command and returns at once; the mixing thread carries
 * the commands out at the start of the next 10 ms block. The mixing state is therefore used by one thread only,
 * and the Swing thread never waits for sound.
 *
 * <p><b>Levels.</b> Each channel has its volume (from {@link AudioSettings}), and a master volume and mute sit
 * above them; every change is smoothed, so a slider or the mute key never clicks. While the game is paused the
 * music and the ambience are 10 dB quieter. While a big effect plays (a capture, a finish, the fanfare, thunder)
 * the music dips by 4 dB and comes back after it. A soft limiter above 80 % of full scale keeps loud moments
 * below 98 %, so they never clip.
 *
 * <p><b>Failures.</b> No device, a busy device or any audio error makes the engine silent for the rest of the
 * session; the game goes on without a message.
 *
 * <p><b>Tests.</b> {@link #offline()} makes an engine without a device: the test calls {@link #render} itself and
 * checks the numbers, so every rule above is tested without a sound card.
 *
 * <p>Owner: Rakan Ziyan.
 */
public final class AudioEngine {

    /** The three channels. */
    public enum Channel { MUSIC, AMBIENCE, SFX }

    /**
     * A music or ambience track to switch to.
     *
     * @param name       the track's name (the same name brings back the same voice)
     * @param data       the sound, or null for silence
     * @param loop       repeat without a gap
     * @param fadeInMs   the time to come in
     * @param fadeOutMs  the time for the others to go out
     * @param levelDb    0 for full volume, negative for quieter
     * @param holdOthers the others keep their place while silent, to come back later
     * @param delayMs    silence before it starts
     * @param untilEnd   plays to its end before any other request is carried out (the opening)
     */
    public record Track(String name, AudioData data, boolean loop, int fadeInMs, int fadeOutMs, double levelDb,
                        boolean holdOthers, int delayMs, boolean untilEnd) {

        /** A looping track with the same fade in and out. */
        public static Track loop(String name, AudioData data, int fadeMs) {
            return new Track(name, data, true, fadeMs, fadeMs, 0, false, 0, false);
        }

        /** A track that plays once. */
        public static Track once(String name, AudioData data, int fadeMs) {
            return new Track(name, data, false, fadeMs, fadeMs, 0, false, 0, false);
        }

        /** Everything fades out. */
        public static Track silence(int fadeMs) {
            return new Track("silence", null, false, fadeMs, fadeMs, 0, false, 0, false);
        }

        public Track level(double db) {
            return new Track(name, data, loop, fadeInMs, fadeOutMs, db, holdOthers, delayMs, untilEnd);
        }

        public Track holdingOthers() {
            return new Track(name, data, loop, fadeInMs, fadeOutMs, levelDb, true, delayMs, untilEnd);
        }

        public Track delayed(int ms) {
            return new Track(name, data, loop, fadeInMs, fadeOutMs, levelDb, holdOthers, ms, untilEnd);
        }

        public Track toTheEnd() {
            return new Track(name, data, loop, fadeInMs, fadeOutMs, levelDb, holdOthers, delayMs, true);
        }

        public Track fadeOut(int ms) {
            return new Track(name, data, loop, fadeInMs, ms, levelDb, holdOthers, delayMs, untilEnd);
        }
    }

    /** Frames mixed at a time: 10 ms. */
    static final int BLOCK = AudioData.RATE / 100;
    /** Effects at the same time; the oldest stops first. */
    static final int MAX_EFFECTS = 24;
    /** The pause lowers the music and the ambience by 10 dB. */
    static final double PAUSE_GAIN = db(-10);
    /** A big effect lowers the music by 4 dB. */
    static final double DUCK_GAIN = db(-4);

    private static final double SMOOTH = coef(0.02);
    private static final double DUCK_ATTACK = coef(0.03);
    private static final double DUCK_RELEASE = coef(0.30);
    private static final double PAUSE_COEF = coef(0.15);

    private static volatile AudioEngine shared;

    private final ConcurrentLinkedQueue<Runnable> commands = new ConcurrentLinkedQueue<>();
    /** Null for an offline engine; otherwise whether a device may be opened now. */
    private final BooleanSupplier deviceAllowed;
    private final Object wake = new Object();
    private Thread thread;
    private volatile boolean failed;

    // ---- levels: set from any thread, read by the mixing thread at every block (they never start the device)
    private final double[] volumeTarget = {1, 1, 1};
    private volatile double masterTarget = 1;
    private volatile double muteTarget = 1;
    private volatile boolean paused;

    // ---- mixing state: the mixing thread only
    private final Slot music = new Slot();
    private final Slot ambience = new Slot();
    private final List<Voice> effects = new ArrayList<>();
    private final double[] volume = {1, 1, 1};
    private double master = 1;
    private double mute = 1;
    private double pauseGain = 1;
    private double duckGain = 1;
    private final float[][] bus = new float[6][BLOCK];
    private final float[] tl = new float[BLOCK];
    private final float[] tr = new float[BLOCK];

    // ---- published after every block, for tests and the director
    private volatile List<String> musicNow = List.of();
    private volatile List<String> ambienceNow = List.of();
    private volatile int effectsNow;
    private volatile Map<String, Integer> musicPositions = Map.of();
    private volatile Map<String, Double> musicGains = Map.of();
    private volatile double musicDuck = 1;

    private AudioEngine(BooleanSupplier deviceAllowed) {
        this.deviceAllowed = deviceAllowed;
    }

    /** An engine that plays on the audio device whenever {@code allowed} says so. For the playback test. */
    static AudioEngine withDevice(BooleanSupplier allowed) {
        return new AudioEngine(Objects.requireNonNull(allowed, "allowed"));
    }

    /** An engine without a device: commands wait until the caller runs {@link #render}. For tests. */
    public static AudioEngine offline() {
        return new AudioEngine(null);
    }

    /**
     * The game's engine. It opens the audio device on the first sound, and never in instant mode (the tests), on
     * a computer without a display, or with {@code -Dsharks.sound=off}.
     */
    public static AudioEngine shared() {
        AudioEngine e = shared;
        if (e == null) {
            synchronized (AudioEngine.class) {
                if (shared == null) {
                    shared = new AudioEngine(AudioEngine::deviceAllowedNow);
                }
                e = shared;
            }
        }
        return e;
    }

    private static boolean deviceAllowedNow() {
        return !"off".equalsIgnoreCase(System.getProperty("sharks.sound"))
                && !View.components.Animations.instant
                && !java.awt.GraphicsEnvironment.isHeadless();
    }

    static double db(double decibels) {
        return Math.pow(10, decibels / 20);
    }

    private static double coef(double seconds) {
        return 1 - Math.exp(-1.0 / (seconds * AudioData.RATE));
    }

    // ------------------------------------------------------------------ commands (any thread)

    /** Switches the music to {@code track}. */
    public void music(Track track) {
        Slot.Request r = toRequest(track);
        post(() -> music.request(r));
    }

    /** Switches the ambience to {@code track}. */
    public void ambience(Track track) {
        Slot.Request r = toRequest(track);
        post(() -> ambience.request(r));
    }

    /**
     * Plays a sound effect once, mixed with everything else.
     *
     * @param levelDb 0 for full volume
     * @param ducks   whether the music dips while it plays
     */
    public void effect(AudioData data, double levelDb, boolean ducks) {
        Objects.requireNonNull(data, "data");
        post(() -> {
            if (effects.size() >= MAX_EFFECTS) {
                effects.remove(0);
            }
            Voice v = new Voice(data.name(), data, false);
            v.fadeTo(1, 0);
            v.level = v.levelTarget = db(levelDb);
            v.ducks = ducks;
            effects.add(v);
        });
    }

    /** The volume of a channel, 0..1 (linear gain). */
    public void volume(Channel channel, double gain) {
        synchronized (volumeTarget) {
            volumeTarget[channel.ordinal()] = clamp(gain);
        }
    }

    /** The master volume, 0..1 (linear gain). */
    public void master(double gain) {
        masterTarget = clamp(gain);
    }

    /** Mutes or unmutes everything, smoothly. The music goes on silently, so unmuting continues it. */
    public void muted(boolean on) {
        muteTarget = on ? 0 : 1;
    }

    /** Pause: the music and the ambience are 10 dB quieter until it ends. */
    public void paused(boolean on) {
        paused = on;
    }

    /** Fades everything out and forgets held tracks. */
    public void stopAll(int fadeMs) {
        int frames = ms(fadeMs);
        post(() -> {
            music.stopAll(frames);
            ambience.stopAll(frames);
        });
    }

    private static double clamp(double g) {
        return Double.isNaN(g) ? 0 : Math.max(0, Math.min(1, g));
    }

    private static int ms(int milliseconds) {
        return (int) Math.round(Math.max(0, milliseconds) * AudioData.RATE / 1000.0);
    }

    private static Slot.Request toRequest(Track t) {
        return new Slot.Request(t.name(), t.data(), t.loop(), ms(t.fadeInMs()), ms(t.fadeOutMs()), db(t.levelDb()),
                t.holdOthers(), ms(t.delayMs()), t.untilEnd());
    }

    private void post(Runnable command) {
        if (deviceAllowed == null) {
            commands.add(command);                          // offline: the test renders by hand
            return;
        }
        if (failed || !deviceAllowed.getAsBoolean()) {
            return;
        }
        commands.add(command);
        startDevice();
        synchronized (wake) {
            wake.notifyAll();
        }
    }

    // ------------------------------------------------------------------ the device

    private synchronized void startDevice() {
        if (thread != null) {
            return;
        }
        thread = new Thread(this::deviceLoop, "sharks-audio");
        thread.setDaemon(true);
        thread.setPriority(Thread.MAX_PRIORITY);           // a late block is heard as a crackle
        thread.start();
    }

    private void deviceLoop() {
        AudioFormat format = new AudioFormat(AudioData.RATE, 16, 2, true, false);
        try (SourceDataLine line = AudioSystem.getSourceDataLine(format)) {
            line.open(format, BLOCK * 4 * 8);              // 80 ms of buffer
            line.start();
            short[] pcm = new short[BLOCK * 2];
            byte[] bytes = new byte[BLOCK * 4];
            while (true) {
                synchronized (wake) {
                    while (idle()) {
                        wake.wait(1000);                    // nothing to play: sleep instead of mixing silence
                    }
                }
                render(pcm, BLOCK);
                for (int i = 0; i < pcm.length; i++) {
                    bytes[2 * i] = (byte) pcm[i];
                    bytes[2 * i + 1] = (byte) (pcm[i] >> 8);
                }
                line.write(bytes, 0, bytes.length);
            }
        } catch (Exception | LinkageError e) {
            failed = true;                                  // no device, or it failed: silent from now on
            commands.clear();
        }
    }

    private boolean idle() {
        return commands.isEmpty() && music.voices.isEmpty() && ambience.voices.isEmpty() && effects.isEmpty();
    }

    /** @return true once the device failed; the engine is silent from then on */
    public boolean failed() {
        return failed;
    }

    // ------------------------------------------------------------------ mixing

    /**
     * Carries out the waiting commands and mixes the next {@code frames} frames into {@code out} (interleaved
     * stereo). Called by the mixing thread, or by a test on an {@linkplain #offline() offline} engine.
     */
    public synchronized void render(short[] out, int frames) {
        for (int done = 0; done < frames; ) {
            int n = Math.min(BLOCK, frames - done);
            renderBlock(out, done, n);
            done += n;
        }
    }

    private void renderBlock(short[] out, int at, int n) {
        for (Runnable c; (c = commands.poll()) != null; ) {
            c.run();
        }
        for (float[] b : bus) {
            Arrays.fill(b, 0, n, 0f);
        }
        music.mix(bus[0], bus[1], n, tl, tr);
        ambience.mix(bus[2], bus[3], n, tl, tr);
        boolean ducking = false;
        for (Voice v : effects) {
            v.mix(bus[4], bus[5], n, tl, tr);
            ducking |= v.ducks && !v.finished;
        }
        effects.removeIf(v -> v.finished);
        double duckTarget = ducking ? DUCK_GAIN : 1;
        double pauseTarget = paused ? PAUSE_GAIN : 1;
        double[] wanted;
        synchronized (volumeTarget) {
            wanted = volumeTarget.clone();
        }
        double masterTarget = this.masterTarget;
        double muteTarget = this.muteTarget;
        for (int i = 0; i < n; i++) {
            for (int c = 0; c < 3; c++) {
                volume[c] += (wanted[c] - volume[c]) * SMOOTH;
            }
            duckGain += (duckTarget - duckGain) * (duckTarget < duckGain ? DUCK_ATTACK : DUCK_RELEASE);
            pauseGain += (pauseTarget - pauseGain) * PAUSE_COEF;
            master += (masterTarget - master) * SMOOTH;
            mute += (muteTarget - mute) * SMOOTH;
            double top = master * mute;
            double m = volume[0] * duckGain * pauseGain * top;
            double a = volume[1] * pauseGain * top;
            double s = volume[2] * top;
            float l = (float) (bus[0][i] * m + bus[2][i] * a + bus[4][i] * s);
            float r = (float) (bus[1][i] * m + bus[3][i] * a + bus[5][i] * s);
            out[2 * (at + i)] = PcmData.toShort(limit(l));
            out[2 * (at + i) + 1] = PcmData.toShort(limit(r));
        }
        musicNow = List.copyOf(music.audible());
        ambienceNow = List.copyOf(ambience.audible());
        effectsNow = effects.size();
        musicPositions = Map.copyOf(music.positions());
        musicGains = Map.copyOf(music.gains());
        musicDuck = duckGain * pauseGain;
    }

    /**
     * Soft limiter: unchanged up to 0.8, then bends smoothly towards 0.98 (-0.2 dBFS) and never reaches it, so even
     * after rounding to 16 bits nothing is clipped.
     */
    static float limit(float x) {
        float a = Math.abs(x);
        if (a <= 0.8f) {
            return x;
        }
        return Math.copySign(0.8f + 0.18f * (float) Math.tanh((a - 0.8f) / 0.18f), x);
    }

    // ------------------------------------------------------------------ state, as of the last block

    /** @return the music tracks heard or coming in */
    public List<String> musicPlaying() {
        return musicNow;
    }

    /** @return the ambience tracks heard or coming in */
    public List<String> ambiencePlaying() {
        return ambienceNow;
    }

    /** @return how many effects are playing */
    public int effectsPlaying() {
        return effectsNow;
    }

    /** @return the next frame of each music voice, held ones included */
    public Map<String, Integer> musicPositions() {
        return musicPositions;
    }

    /** @return the volume of each music voice (fade and level), before the channel volume */
    public Map<String, Double> musicGains() {
        return musicGains;
    }

    /** @return the pause and effect dips applied to the music now (1 = none) */
    public double musicDuck() {
        return musicDuck;
    }
}
