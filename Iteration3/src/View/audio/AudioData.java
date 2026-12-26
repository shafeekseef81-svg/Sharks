package View.audio;

import java.util.Objects;

/**
 * Sound that a voice can play: 44.1 kHz, mono or stereo, read in frames (one frame = one sample per channel).
 * The data never changes, so one piece of data can be played by several voices at once.
 *
 * <p>Part of bonus B22 (audio system). Owner: Rakan Ziyan.
 */
public abstract class AudioData {

    /** The only sample rate of the game: the assets, the mixer and the audio line all use it. */
    public static final int RATE = 44_100;

    private final String name;
    private final int channels;
    private final int frames;

    /**
     * @param name     a name for messages and tests, such as {@code music-menu}
     * @param channels 1 (mono) or 2 (stereo)
     * @param frames   the length in frames
     */
    protected AudioData(String name, int channels, int frames) {
        this.name = Objects.requireNonNull(name, "name");
        if (channels != 1 && channels != 2) {
            throw new IllegalArgumentException("mono or stereo only, not " + channels + " channels");
        }
        if (frames < 0) {
            throw new IllegalArgumentException("negative length: " + frames);
        }
        this.channels = channels;
        this.frames = frames;
    }

    public final String name() {
        return name;
    }

    public final int channels() {
        return channels;
    }

    public final int frames() {
        return frames;
    }

    public final double seconds() {
        return frames / (double) RATE;
    }

    /** @return a new reader; every voice has its own, because decoding keeps a little state */
    public abstract Reader reader();

    /** Reads frames as numbers from -1 to 1. */
    public interface Reader {
        /**
         * Reads the frames {@code [from, from + count)} into {@code left} and {@code right} from {@code offset} on,
         * replacing what was there. Mono data is copied to both sides.
         *
         * @throws IndexOutOfBoundsException if the frames are not all inside the data
         */
        void read(int from, int count, float[] left, float[] right, int offset);
    }

    @Override
    public String toString() {
        return name + " (" + (channels == 1 ? "mono" : "stereo") + ", " + String.format("%.2f s", seconds()) + ")";
    }
}
