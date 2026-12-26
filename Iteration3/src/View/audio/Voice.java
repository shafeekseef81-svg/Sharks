package View.audio;

/**
 * One sound being played, with its own volume curve. Used only on the mixing thread.
 *
 * <p>The fader moves in a straight line from 0 to 1 and the volume follows {@code sin(fader * pi / 2)}. Two
 * voices that fade in opposite directions at the same time therefore keep the same loudness (an equal-power
 * crossfade), and a fade never starts or stops with a click. The level (for example the quieter music of a
 * replay) changes smoothly in about 60 ms.
 *
 * <p>Part of bonus B22 (audio system). Owner: Rakan Ziyan.
 */
final class Voice {

    private static final double HALF_PI = Math.PI / 2;
    private static final double LEVEL_COEF = 1 - Math.exp(-1.0 / (0.06 * AudioData.RATE));

    final String name;
    final AudioData data;
    private final AudioData.Reader reader;
    /** The next frame to play. */
    int position;
    boolean loop;
    /** While fully faded out, keep the position (paused) instead of ending. */
    boolean hold;
    /** A big effect: the music is a little quieter while it plays. */
    boolean ducks;
    /** Frames of silence before the sound starts. */
    int delay;
    double fader;
    double faderTarget;
    private double faderStep = 1;
    double level = 1;
    double levelTarget = 1;
    boolean finished;

    Voice(String name, AudioData data, boolean loop) {
        this.name = name;
        this.data = data;
        this.reader = data.reader();
        this.loop = loop;
    }

    /** Moves the fader to {@code target} (0..1) at a speed of one full fade in {@code frames}. */
    void fadeTo(double target, int frames) {
        faderTarget = target;
        if (frames <= 0) {
            fader = target;
        } else {
            faderStep = 1.0 / frames;
        }
    }

    /** True while the voice is heading for silence or is silent. */
    boolean fadingOut() {
        return faderTarget <= 0;
    }

    /**
     * Adds {@code n} frames of this voice to {@code left} and {@code right}.
     *
     * @param tl scratch space of at least {@code n} frames
     * @param tr scratch space of at least {@code n} frames
     */
    void mix(float[] left, float[] right, int n, float[] tl, float[] tr) {
        if (finished) {
            return;
        }
        int from = 0;
        if (delay > 0) {
            from = Math.min(delay, n);
            delay -= from;
            if (from == n) {
                return;
            }
        }
        if (fader <= 0 && faderTarget <= 0) {
            finished = !hold;                               // a held voice waits, silent, where it was
            return;
        }
        int frames = data.frames();
        int end = from;
        while (end < n) {
            int available = frames - position;
            if (available <= 0) {
                if (loop && frames > 0) {
                    position = 0;                           // sample-exact: the files are made to join
                    continue;
                }
                finished = true;
                break;
            }
            int take = Math.min(available, n - end);
            reader.read(position, take, tl, tr, end);
            position += take;
            end += take;
        }
        for (int i = from; i < end; i++) {
            if (fader < faderTarget) {
                fader = Math.min(faderTarget, fader + faderStep);
            } else if (fader > faderTarget) {
                fader = Math.max(faderTarget, fader - faderStep);
            }
            level += (levelTarget - level) * LEVEL_COEF;
            float gain = (float) (Math.sin(fader * HALF_PI) * level);
            left[i] += tl[i] * gain;
            right[i] += tr[i] * gain;
        }
        if (!loop && position >= frames) {
            finished = true;
        }
        if (fader <= 0 && faderTarget <= 0 && !hold) {
            finished = true;
        }
    }
}
