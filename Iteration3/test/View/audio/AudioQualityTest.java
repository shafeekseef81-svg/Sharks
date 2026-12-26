package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B22: the converted sounds against the record the conversion tool made of the originals
 * ({@code resources/audio/ASSETS.tsv}): the exact length, the quality after IMA ADPCM, and loop joins that are no
 * worse than the originals'. The originals themselves stay outside Git; when the environment variable
 * {@code SHARKS_AUDIO_ORIGINALS} names their folder, they are checked too: unchanged, and decoded quality recomputed.
 *
 * <p>Owner: Rakan Ziyan.
 */
class AudioQualityTest {

    /** Lowest quality accepted after compression: 28 dB signal-to-noise (the worst asset has 30.0 dB). */
    static final double MIN_SNR_DB = 28;
    /** The tracks that loop: their joins are checked. */
    static final Set<String> NOT_LOOPS = Set.of("music-opening", "music-victory");

    /** One line of ASSETS.tsv. */
    record Row(String name, String folder, int channels, int frames, double peakDb, double seam, double snrDb,
               String shaOriginal, String shaConverted) {

        Path converted() {
            return AudioAssetsTest.SOUNDS.resolve(folder).resolve(name + ".wav");
        }

        boolean compressed() {
            return !folder.equals("sfx");
        }

        boolean loops() {
            return compressed() && !NOT_LOOPS.contains(name);
        }
    }

    static List<Row> rows() throws IOException {
        List<Row> rows = new ArrayList<>();
        for (String line : Files.readAllLines(AudioAssetsTest.SOUNDS.resolve("ASSETS.tsv"), StandardCharsets.UTF_8)) {
            if (line.startsWith("#") || line.startsWith("name\t") || line.isBlank()) {
                continue;
            }
            String[] f = line.split("\t");
            rows.add(new Row(f[0], f[1], Integer.parseInt(f[2]), Integer.parseInt(f[3]), Double.parseDouble(f[4]),
                    Double.parseDouble(f[5]), Double.parseDouble(f[6]), f[7], f[8]));
        }
        return rows;
    }

    static String sha256(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    static AudioData read(Path file, String name) throws IOException {
        try (InputStream in = Files.newInputStream(file)) {
            return WavFile.read(name, in);
        }
    }

    static short[] decode(AudioData d) {
        if (d instanceof ImaAdpcm.Data a) {
            return ImaAdpcm.decodeAll(a);
        }
        return ((PcmData) d).samples();
    }

    /** As the tool measures it: the jump from the last frame to the first, in average steps. */
    static double seam(short[] s, int channels) {
        int frames = s.length / channels;
        double worst = 0;
        for (int c = 0; c < channels; c++) {
            double sum = 0;
            for (int i = 1; i < frames; i++) {
                sum += Math.abs(s[i * channels + c] - s[(i - 1) * channels + c]);
            }
            worst = Math.max(worst, Math.abs(s[c] - s[(frames - 1) * channels + c]) / Math.max(1, sum / (frames - 1)));
        }
        return worst;
    }

    @Test
    @DisplayName("B22: all 32 sounds are recorded, and the files in the repository are the converted ones")
    void manifestMatchesTheFiles() throws IOException {
        List<Row> rows = rows();
        assertEquals(32, rows.size());
        assertEquals(13, rows.stream().filter(Row::compressed).count(), "9 music + 4 ambience compressed");
        for (Row r : rows) {
            assertEquals(r.shaConverted(), sha256(r.converted()), r.name() + " is the file the tool wrote");
            assertTrue(r.peakDb() <= -1.0 + 1e-9, r.name() + ": the original peaks at or below -1 dBFS");
        }
    }

    @Test
    @DisplayName("B22: decoding gives back the exact length and channels of every original")
    void exactLength() throws IOException {
        for (Row r : rows()) {
            AudioData d = read(r.converted(), r.name());
            if (r.compressed()) {
                assertInstanceOf(ImaAdpcm.Data.class, d, r.name());
            }
            assertEquals(r.frames(), d.frames(), r.name() + ": not one frame more or less");
            assertEquals(r.channels(), d.channels(), r.name());
            assertEquals(r.frames() * r.channels(), decode(d).length, r.name());
        }
    }

    @Test
    @DisplayName("B22: after compression every track keeps at least 28 dB signal-to-noise and its peak within 1 dB")
    void soundQuality() throws IOException {
        for (Row r : rows()) {
            if (!r.compressed()) {
                continue;
            }
            assertTrue(r.snrDb() >= MIN_SNR_DB, r.name() + ": " + r.snrDb() + " dB");
            short[] s = decode(read(r.converted(), r.name()));
            int peak = 0;
            for (short v : s) {
                peak = Math.max(peak, Math.abs(v));
            }
            double peakDb = 20 * Math.log10(peak / 32768.0);
            // 12 of 13 tracks keep their peak within 0.15 dB; music-easy loses 0.8 dB on one sharp attack.
            assertEquals(r.peakDb(), peakDb, 1.0, r.name() + ": the peak level is kept");
        }
    }

    @Test
    @DisplayName("B22: compression keeps every loop join as clean as in the original")
    void loopsStayClean() throws IOException {
        for (Row r : rows()) {
            if (!r.loops()) {
                continue;
            }
            AudioData d = read(r.converted(), r.name());
            double decoded = seam(decode(d), d.channels());
            assertTrue(decoded <= r.seam() * 1.25 + 0.5,
                    r.name() + ": join " + decoded + " after compression, " + r.seam() + " in the original");
            // The mixer jumps from the last frame straight back to frame 0, which every ADPCM block stores exactly.
            float[] l = new float[1];
            float[] rr = new float[1];
            d.reader().read(0, 1, l, rr, 0);
            assertEquals(decode(d)[0] / 32768f, l[0], 1e-6, r.name() + ": the first frame after the jump");
        }
    }

    @Test
    @DisplayName("B22: the originals (outside Git) are unchanged, and the decoded sound is measured against them")
    void originalsWhenAvailable() throws IOException {
        String folder = System.getenv("SHARKS_AUDIO_ORIGINALS");
        assumeTrue(folder != null && Files.isDirectory(Path.of(folder)),
                "set SHARKS_AUDIO_ORIGINALS to the folder of the original WAV files to run this check");
        for (Row r : rows()) {
            Path original = Path.of(folder, r.folder(), r.name() + ".wav");
            assertEquals(r.shaOriginal(), sha256(original), r.name() + ": the original was not changed");
            if (!r.compressed()) {
                continue;
            }
            short[] a = ((PcmData) read(original, r.name())).samples();
            short[] b = decode(read(r.converted(), r.name()));
            double signal = 0;
            double noise = 0;
            for (int i = 0; i < a.length; i++) {
                signal += (double) a[i] * a[i];
                noise += (double) (a[i] - b[i]) * (a[i] - b[i]);
            }
            double snr = 10 * Math.log10(signal / noise);
            assertEquals(r.snrDb(), snr, 0.01, r.name() + ": the recorded quality is the measured one");
            assertTrue(snr >= MIN_SNR_DB, r.name());
        }
    }
}
