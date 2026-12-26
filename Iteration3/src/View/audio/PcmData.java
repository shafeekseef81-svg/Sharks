package View.audio;

import java.util.Objects;

/**
 * Plain 16-bit sound kept in memory: the sound effects, and sounds made in code.
 *
 * <p>Part of bonus B22 (audio system). Owner: Rakan Ziyan.
 */
public final class PcmData extends AudioData {

    private static final float SCALE = 1f / 32768f;

    /** Interleaved samples: left, right, left, right... for stereo. */
    private final short[] samples;

    /**
     * @param samples interleaved 16-bit samples; the array is used as it is, not copied
     */
    public PcmData(String name, int channels, short[] samples) {
        super(name, channels, Objects.requireNonNull(samples, "samples").length / channels);
        if (samples.length % channels != 0) {
            throw new IllegalArgumentException("an incomplete frame at the end of " + name);
        }
        this.samples = samples;
    }

    /** Mono sound made in code; values outside -1..1 are clipped. */
    public static PcmData ofMono(String name, float[] mono) {
        return new PcmData(name, 1, toShorts(mono));
    }

    /** Stereo sound made in code, from two equally long sides; values outside -1..1 are clipped. */
    public static PcmData ofStereo(String name, float[] left, float[] right) {
        if (left.length != right.length) {
            throw new IllegalArgumentException("the two sides differ in length");
        }
        short[] s = new short[left.length * 2];
        for (int i = 0; i < left.length; i++) {
            s[2 * i] = toShort(left[i]);
            s[2 * i + 1] = toShort(right[i]);
        }
        return new PcmData(name, 2, s);
    }

    static short[] toShorts(float[] values) {
        short[] s = new short[values.length];
        for (int i = 0; i < values.length; i++) {
            s[i] = toShort(values[i]);
        }
        return s;
    }

    static short toShort(float v) {
        return (short) Math.round(Math.max(-1f, Math.min(1f, v)) * 32767f);
    }

    /** @return a copy of the interleaved samples */
    public short[] samples() {
        return samples.clone();
    }

    @Override
    public Reader reader() {
        int channels = channels();
        int frames = frames();
        return (from, count, left, right, offset) -> {
            if (from < 0 || count < 0 || from + count > frames) {
                throw new IndexOutOfBoundsException(from + "+" + count + " of " + frames);
            }
            if (channels == 1) {
                for (int i = 0; i < count; i++) {
                    float v = samples[from + i] * SCALE;
                    left[offset + i] = v;
                    right[offset + i] = v;
                }
            } else {
                for (int i = 0, s = 2 * from; i < count; i++, s += 2) {
                    left[offset + i] = samples[s] * SCALE;
                    right[offset + i] = samples[s + 1] * SCALE;
                }
            }
        };
    }
}
