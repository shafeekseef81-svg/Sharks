package View.audio;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Bonus B22: the IMA ADPCM coder and the WAV files of the music and the ambience. Owner: Rakan Ziyan. */
class ImaAdpcmTest {

    /** A stereo test signal: two tones and a little noise, at half volume. */
    static short[] music(int frames) {
        Random noise = new Random(7);
        short[] s = new short[frames * 2];
        for (int i = 0; i < frames; i++) {
            double t = i / 44_100.0;
            s[2 * i] = (short) (12_000 * Math.sin(2 * Math.PI * 440 * t) + noise.nextGaussian() * 300);
            s[2 * i + 1] = (short) (9_000 * Math.sin(2 * Math.PI * 659 * t) + 4_000 * Math.sin(2 * Math.PI * 110 * t));
        }
        return s;
    }

    static double snr(short[] a, short[] b) {
        double signal = 0;
        double noise = 0;
        for (int i = 0; i < a.length; i++) {
            signal += (double) a[i] * a[i];
            noise += (double) (a[i] - b[i]) * (a[i] - b[i]);
        }
        return 10 * Math.log10(signal / noise);
    }

    @Test
    @DisplayName("B22: compressed to a quarter, the music comes back with more than 30 dB signal-to-noise")
    void roundTripQuality() {
        short[] original = music(44_100);
        ImaAdpcm.Data data = ImaAdpcm.encode("m", original, 2);
        short[] back = ImaAdpcm.decodeAll(data);
        assertEquals(original.length, back.length);
        assertTrue(snr(original, back) > 30, "SNR " + snr(original, back));
        double ratio = original.length * 2.0 / data.bytes().length;
        assertTrue(ratio > 3.9 && ratio < 4.1, "about 4:1, was " + ratio);
    }

    @Test
    @DisplayName("B22: the exact length is kept, also when the last block is only partly used")
    void exactLength() {
        int perBlock = ImaAdpcm.framesPerBlock(1024, 1);
        assertEquals(2041, perBlock, "the usual block of 1024 bytes holds 2041 frames");
        short[] mono = new short[perBlock * 3 + 17];
        for (int i = 0; i < mono.length; i++) {
            mono[i] = (short) (i * 7 % 20_000 - 10_000);
        }
        ImaAdpcm.Data data = ImaAdpcm.encode("m", mono, 1);
        assertEquals(mono.length, data.frames());
        assertEquals(4 * 1024, data.bytes().length, "four blocks, the last one padded");
        assertEquals(mono.length, ImaAdpcm.decodeAll(data).length);
    }

    @Test
    @DisplayName("B22: every block starts from the exact sample, so a loop's jump back to frame 0 adds no error")
    void blocksStartExactly() {
        short[] original = music(10_000);
        ImaAdpcm.Data data = ImaAdpcm.encode("m", original, 2);
        short[] back = ImaAdpcm.decodeAll(data);
        for (int f = 0; f < 10_000; f += data.framesPerBlock()) {
            assertEquals(original[2 * f], back[2 * f], "left, frame " + f);
            assertEquals(original[2 * f + 1], back[2 * f + 1], "right, frame " + f);
        }
    }

    @Test
    @DisplayName("B22: the reader returns the same frames as a full decode, across block borders and in any order")
    void readerMatchesFullDecode() {
        short[] original = music(9_000);
        ImaAdpcm.Data data = ImaAdpcm.encode("m", original, 2);
        short[] all = ImaAdpcm.decodeAll(data);
        AudioData.Reader reader = data.reader();
        float[] l = new float[3000];
        float[] r = new float[3000];
        for (int from : new int[] {2000, 0, 6500, 2040, 4081}) {
            int count = Math.min(3000, data.frames() - from);
            reader.read(from, count, l, r, 0);
            for (int i = 0; i < count; i++) {
                assertEquals(all[2 * (from + i)] / 32768f, l[i], 1e-6, "left " + (from + i));
                assertEquals(all[2 * (from + i) + 1] / 32768f, r[i], 1e-6, "right " + (from + i));
            }
        }
        assertThrows(IndexOutOfBoundsException.class, () -> reader.read(data.frames() - 1, 2, l, r, 0));
    }

    @Test
    @DisplayName("B22: an ADPCM WAV written by the game reads back as the same sound, with its exact length")
    void adpcmWavRoundTrip() throws IOException {
        short[] original = music(5_000);
        ImaAdpcm.Data data = ImaAdpcm.encode("m", original, 2);
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        WavFile.writeAdpcm(data, file);
        AudioData read = WavFile.read("m", new ByteArrayInputStream(file.toByteArray()));
        ImaAdpcm.Data again = assertInstanceOf(ImaAdpcm.Data.class, read);
        assertEquals(5_000, again.frames());
        assertEquals(2, again.channels());
        assertArrayEquals(ImaAdpcm.decodeAll(data), ImaAdpcm.decodeAll(again));
        ByteBuffer header = ByteBuffer.wrap(file.toByteArray()).order(ByteOrder.LITTLE_ENDIAN);
        assertEquals(ImaAdpcm.FORMAT_TAG, header.getShort(20), "standard IMA ADPCM, so audio programs open it too");
    }

    @Test
    @DisplayName("B22: 16-bit PCM WAV files round-trip; other rates and formats are refused with a reason")
    void pcmWavAndRefusals() throws IOException {
        PcmData pcm = new PcmData("p", 1, new short[] {0, 1000, -1000, 32767, -32768});
        ByteArrayOutputStream file = new ByteArrayOutputStream();
        WavFile.writePcm(pcm, file);
        PcmData read = assertInstanceOf(PcmData.class, WavFile.read("p", new ByteArrayInputStream(file.toByteArray())));
        assertArrayEquals(pcm.samples(), read.samples());

        byte[] bytes = file.toByteArray();
        ByteBuffer.wrap(bytes).order(ByteOrder.LITTLE_ENDIAN).putInt(24, 48_000);
        IOException rate = assertThrows(IOException.class, () -> WavFile.read("p", new ByteArrayInputStream(bytes)));
        assertTrue(rate.getMessage().contains("48000"), rate.getMessage());
        assertThrows(IOException.class, () -> WavFile.read("x", new ByteArrayInputStream(new byte[] {1, 2, 3})));
    }
}
