package View.audio;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reads and writes the WAV files of the game: 16-bit PCM (the sound effects, and the original assets) and IMA
 * ADPCM (the music and the ambience in the JAR). Only 44.1 kHz, mono or stereo, is accepted, because the mixer
 * does not resample. Other chunks, such as {@code LIST}, are skipped.
 *
 * <p>Part of bonus B22 (audio system). Owner: Rakan Ziyan.
 */
public final class WavFile {

    private static final int PCM = 1;
    private static final int EXTENSIBLE = 0xFFFE;

    private WavFile() {
    }

    /**
     * Reads a whole WAV file.
     *
     * @param name a name for the sound and for messages
     * @throws IOException if it is not a WAV file the game can play
     */
    public static AudioData read(String name, InputStream in) throws IOException {
        ByteBuffer b = ByteBuffer.wrap(in.readAllBytes()).order(ByteOrder.LITTLE_ENDIAN);
        if (b.remaining() < 12 || b.getInt() != tag("RIFF")) {
            throw new IOException(name + " is not a RIFF file");
        }
        b.getInt();                                         // RIFF size, often wrong; the chunks are trusted
        if (b.getInt() != tag("WAVE")) {
            throw new IOException(name + " is not a WAVE file");
        }
        int format = -1;
        int channels = 0;
        int rate = 0;
        int blockAlign = 0;
        int bits = 0;
        int factFrames = -1;
        int dataStart = -1;
        int dataLength = 0;
        while (b.remaining() >= 8) {
            int id = b.getInt();
            int size = b.getInt();
            int start = b.position();
            if (size < 0 || size > b.remaining()) {
                size = b.remaining();                       // a truncated last chunk: use what is there
            }
            if (id == tag("fmt ")) {
                format = b.getShort() & 0xFFFF;
                channels = b.getShort() & 0xFFFF;
                rate = b.getInt();
                b.getInt();
                blockAlign = b.getShort() & 0xFFFF;
                bits = b.getShort() & 0xFFFF;
                if (format == EXTENSIBLE && size >= 40) {
                    format = b.getShort(start + 24) & 0xFFFF;  // the sub-format GUID starts with the real tag
                }
            } else if (id == tag("fact") && size >= 4) {
                factFrames = b.getInt();
            } else if (id == tag("data")) {
                dataStart = start;
                dataLength = size;
            }
            b.position(Math.min(b.limit(), start + size + (size & 1)));
        }
        if (format < 0 || dataStart < 0) {
            throw new IOException(name + " has no fmt or data chunk");
        }
        if (rate != AudioData.RATE) {
            throw new IOException(name + " is " + rate + " Hz; the game plays " + AudioData.RATE + " Hz only");
        }
        if (channels != 1 && channels != 2) {
            throw new IOException(name + " has " + channels + " channels; mono or stereo only");
        }
        byte[] data = new byte[dataLength];
        b.get(dataStart, data);
        if (format == PCM && bits == 16) {
            short[] samples = new short[dataLength / 2 / channels * channels];
            ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN).asShortBuffer().get(samples);
            return new PcmData(name, channels, samples);
        }
        if (format == ImaAdpcm.FORMAT_TAG && bits == 4) {
            int perBlock = ImaAdpcm.framesPerBlock(blockAlign, channels);
            int frames = factFrames >= 0 ? factFrames : dataLength / blockAlign * perBlock;
            return new ImaAdpcm.Data(name, channels, frames, blockAlign, data);
        }
        throw new IOException(name + ": format " + format + " with " + bits + " bits is not 16-bit PCM or IMA ADPCM");
    }

    /** Writes 16-bit PCM. */
    public static void writePcm(PcmData pcm, OutputStream out) throws IOException {
        short[] s = pcm.samples();
        ByteBuffer data = ByteBuffer.allocate(s.length * 2).order(ByteOrder.LITTLE_ENDIAN);
        data.asShortBuffer().put(s);
        ByteBuffer fmt = ByteBuffer.allocate(16).order(ByteOrder.LITTLE_ENDIAN);
        int channels = pcm.channels();
        fmt.putShort((short) PCM).putShort((short) channels).putInt(AudioData.RATE)
                .putInt(AudioData.RATE * 2 * channels).putShort((short) (2 * channels)).putShort((short) 16);
        write(out, fmt.array(), null, data.array());
    }

    /** Writes IMA ADPCM, with the exact length in a {@code fact} chunk. */
    public static void writeAdpcm(ImaAdpcm.Data adpcm, OutputStream out) throws IOException {
        int channels = adpcm.channels();
        ByteBuffer fmt = ByteBuffer.allocate(20).order(ByteOrder.LITTLE_ENDIAN);
        long perSecond = (long) AudioData.RATE * adpcm.blockAlign() / adpcm.framesPerBlock();
        fmt.putShort((short) ImaAdpcm.FORMAT_TAG).putShort((short) channels).putInt(AudioData.RATE)
                .putInt((int) perSecond).putShort((short) adpcm.blockAlign()).putShort((short) 4)
                .putShort((short) 2).putShort((short) adpcm.framesPerBlock());
        ByteBuffer fact = ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(adpcm.frames());
        write(out, fmt.array(), fact.array(), adpcm.bytes());
    }

    private static void write(OutputStream out, byte[] fmt, byte[] fact, byte[] data) throws IOException {
        ByteArrayOutputStream body = new ByteArrayOutputStream();
        body.write(le(tag("WAVE")));
        chunk(body, "fmt ", fmt);
        if (fact != null) {
            chunk(body, "fact", fact);
        }
        chunk(body, "data", data);
        out.write(le(tag("RIFF")));
        out.write(le(body.size()));
        body.writeTo(out);
    }

    private static void chunk(ByteArrayOutputStream body, String id, byte[] content) throws IOException {
        body.write(le(tag(id)));
        body.write(le(content.length));
        body.write(content);
        if ((content.length & 1) != 0) {
            body.write(0);
        }
    }

    private static byte[] le(int v) {
        return ByteBuffer.allocate(4).order(ByteOrder.LITTLE_ENDIAN).putInt(v).array();
    }

    private static int tag(String id) {
        return ByteBuffer.wrap(id.getBytes(java.nio.charset.StandardCharsets.US_ASCII))
                .order(ByteOrder.LITTLE_ENDIAN).getInt();
    }
}
