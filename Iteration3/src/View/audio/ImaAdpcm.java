package View.audio;

import java.util.Objects;

/**
 * IMA ADPCM, the 4-bit sound compression of the WAV format (format tag 0x11): a quarter of the size of 16-bit
 * sound. Java Sound cannot play it, so the music and the ambience are decoded here, in plain Java, while they
 * play (bonus B22). The coder follows the published IMA/DVI algorithm and the WAV block layout, so the files
 * also open in ordinary audio programs.
 *
 * <p>Every block starts again from an exact sample stored in its header. A loop therefore jumps back to block 0
 * without any error carried over from the end of the sound: the join is exactly as clean as in the original.
 *
 * <p>Owner: Rakan Ziyan.
 */
public final class ImaAdpcm {

    /** The WAV format tag of IMA ADPCM. */
    public static final int FORMAT_TAG = 0x11;
    /** Bytes per block for each channel, as most programs write it at 44.1 kHz. */
    public static final int BLOCK_BYTES_PER_CHANNEL = 1024;

    private static final int[] INDEX_TABLE = {-1, -1, -1, -1, 2, 4, 6, 8, -1, -1, -1, -1, 2, 4, 6, 8};
    private static final int[] STEP_TABLE = {
        7, 8, 9, 10, 11, 12, 13, 14, 16, 17, 19, 21, 23, 25, 28, 31, 34, 37, 41, 45, 50, 55, 60, 66, 73, 80, 88, 97,
        107, 118, 130, 143, 157, 173, 190, 209, 230, 253, 279, 307, 337, 371, 408, 449, 494, 544, 598, 658, 724, 796,
        876, 963, 1060, 1166, 1282, 1411, 1552, 1707, 1878, 2066, 2272, 2499, 2749, 3024, 3327, 3660, 4026, 4428,
        4871, 5358, 5894, 6484, 7132, 7845, 8630, 9493, 10442, 11487, 12635, 13899, 15289, 16818, 18500, 20350,
        22385, 24623, 27086, 29794, 32767};

    private ImaAdpcm() {
    }

    /** @return the frames in one block of {@code blockAlign} bytes with {@code channels} channels */
    public static int framesPerBlock(int blockAlign, int channels) {
        return (blockAlign - 4 * channels) * 2 / channels + 1;
    }

    /**
     * Compresses 16-bit sound. For each sample the nibble with the smallest error is chosen, out of all 16.
     *
     * @param samples  interleaved 16-bit samples
     * @param channels 1 or 2
     */
    public static Data encode(String name, short[] samples, int channels) {
        if (channels != 1 && channels != 2) {
            throw new IllegalArgumentException("mono or stereo only");
        }
        int frames = samples.length / channels;
        int blockAlign = BLOCK_BYTES_PER_CHANNEL * channels;
        int perBlock = framesPerBlock(blockAlign, channels);
        int blocks = (frames + perBlock - 1) / perBlock;
        byte[] out = new byte[blocks * blockAlign];
        int[] index = new int[channels];
        for (int b = 0; b < blocks; b++) {
            int base = b * blockAlign;
            int first = b * perBlock;
            int[] predictor = new int[channels];
            for (int c = 0; c < channels; c++) {
                predictor[c] = sample(samples, channels, frames, first, c);
                out[base + 4 * c] = (byte) predictor[c];
                out[base + 4 * c + 1] = (byte) (predictor[c] >> 8);
                out[base + 4 * c + 2] = (byte) index[c];
                out[base + 4 * c + 3] = 0;
            }
            int pos = base + 4 * channels;
            // Groups of 8 samples: 4 bytes for channel 0, then 4 bytes for channel 1; low nibble first.
            for (int group = 0; group < (perBlock - 1) / 8; group++) {
                for (int c = 0; c < channels; c++) {
                    for (int k = 0; k < 8; k += 2) {
                        int frame = first + 1 + group * 8 + k;
                        int lo = encodeSample(sample(samples, channels, frames, frame, c), predictor, index, c);
                        int hi = encodeSample(sample(samples, channels, frames, frame + 1, c), predictor, index, c);
                        out[pos++] = (byte) (lo | hi << 4);
                    }
                }
            }
        }
        return new Data(name, channels, frames, blockAlign, out);
    }

    /** The sample, or the last one past the end (the padding of the last block is never played). */
    private static int sample(short[] samples, int channels, int frames, int frame, int channel) {
        if (frames == 0) {
            return 0;
        }
        return samples[Math.min(frame, frames - 1) * channels + channel];
    }

    private static int encodeSample(int target, int[] predictor, int[] index, int c) {
        int best = 0;
        int bestError = Integer.MAX_VALUE;
        for (int nibble = 0; nibble < 16; nibble++) {
            int error = Math.abs(target - decodeValue(predictor[c], index[c], nibble));
            if (error < bestError) {
                bestError = error;
                best = nibble;
            }
        }
        predictor[c] = decodeValue(predictor[c], index[c], best);
        index[c] = nextIndex(index[c], best);
        return best;
    }

    private static int decodeValue(int predictor, int index, int nibble) {
        int step = STEP_TABLE[index];
        int diff = step >> 3;
        if ((nibble & 1) != 0) {
            diff += step >> 2;
        }
        if ((nibble & 2) != 0) {
            diff += step >> 1;
        }
        if ((nibble & 4) != 0) {
            diff += step;
        }
        int value = (nibble & 8) != 0 ? predictor - diff : predictor + diff;
        return Math.max(-32768, Math.min(32767, value));
    }

    private static int nextIndex(int index, int nibble) {
        return Math.max(0, Math.min(88, index + INDEX_TABLE[nibble]));
    }

    /** Decodes everything at once (for checks and tests; playing decodes block by block). */
    public static short[] decodeAll(Data data) {
        short[] out = new short[data.frames() * data.channels()];
        short[] block = new short[data.framesPerBlock * data.channels()];
        for (int b = 0; b * data.framesPerBlock < data.frames(); b++) {
            data.decodeBlock(b, block);
            int first = b * data.framesPerBlock;
            int count = Math.min(data.framesPerBlock, data.frames() - first);
            System.arraycopy(block, 0, out, first * data.channels(), count * data.channels());
        }
        return out;
    }

    /** IMA ADPCM sound: the compressed blocks, decoded while they are read. */
    public static final class Data extends AudioData {

        private static final float SCALE = 1f / 32768f;

        private final int blockAlign;
        private final int framesPerBlock;
        private final byte[] bytes;

        /**
         * @param frames     the exact length (the last block is usually only partly used)
         * @param blockAlign bytes per block
         * @param bytes      the blocks; used as they are, not copied
         */
        public Data(String name, int channels, int frames, int blockAlign, byte[] bytes) {
            super(name, channels, frames);
            this.blockAlign = blockAlign;
            this.framesPerBlock = ImaAdpcm.framesPerBlock(blockAlign, channels);
            this.bytes = Objects.requireNonNull(bytes, "bytes");
            if (blockAlign <= 4 * channels || (blockAlign - 4 * channels) % (4 * channels) != 0) {
                throw new IllegalArgumentException("unusual block size " + blockAlign);
            }
            long needed = (long) ((frames + framesPerBlock - 1) / framesPerBlock) * blockAlign;
            if (bytes.length < needed) {
                throw new IllegalArgumentException(name + " is cut short: " + bytes.length + " of " + needed + " bytes");
            }
        }

        public int blockAlign() {
            return blockAlign;
        }

        public int framesPerBlock() {
            return framesPerBlock;
        }

        /** @return the compressed blocks (a copy) */
        public byte[] bytes() {
            return bytes.clone();
        }

        /** Decodes block {@code b} into {@code out} (interleaved, {@link #framesPerBlock} frames). */
        void decodeBlock(int b, short[] out) {
            int channels = channels();
            int base = b * blockAlign;
            int[] predictor = new int[channels];
            int[] index = new int[channels];
            for (int c = 0; c < channels; c++) {
                predictor[c] = (short) ((bytes[base + 4 * c] & 0xFF) | bytes[base + 4 * c + 1] << 8);
                index[c] = Math.max(0, Math.min(88, bytes[base + 4 * c + 2] & 0xFF));
                out[c] = (short) predictor[c];
            }
            int pos = base + 4 * channels;
            for (int group = 0; group < (framesPerBlock - 1) / 8; group++) {
                for (int c = 0; c < channels; c++) {
                    int frame = 1 + group * 8;
                    for (int k = 0; k < 4; k++) {
                        int packed = bytes[pos++] & 0xFF;
                        int lo = packed & 0x0F;
                        predictor[c] = decodeValue(predictor[c], index[c], lo);
                        index[c] = nextIndex(index[c], lo);
                        out[frame++ * channels + c] = (short) predictor[c];
                        int hi = packed >> 4;
                        predictor[c] = decodeValue(predictor[c], index[c], hi);
                        index[c] = nextIndex(index[c], hi);
                        out[frame++ * channels + c] = (short) predictor[c];
                    }
                }
            }
        }

        @Override
        public Reader reader() {
            int channels = channels();
            int frames = frames();
            short[] block = new short[framesPerBlock * channels];
            int[] cached = {-1};
            return (from, count, left, right, offset) -> {
                if (from < 0 || count < 0 || from + count > frames) {
                    throw new IndexOutOfBoundsException(from + "+" + count + " of " + frames);
                }
                int done = 0;
                while (done < count) {
                    int frame = from + done;
                    int b = frame / framesPerBlock;
                    if (b != cached[0]) {
                        decodeBlock(b, block);
                        cached[0] = b;
                    }
                    int at = frame - b * framesPerBlock;
                    int take = Math.min(count - done, framesPerBlock - at);
                    for (int i = 0; i < take; i++) {
                        int s = (at + i) * channels;
                        float l = block[s] * SCALE;
                        left[offset + done + i] = l;
                        right[offset + done + i] = channels == 1 ? l : block[s + 1] * SCALE;
                    }
                    done += take;
                }
            };
        }
    }
}
