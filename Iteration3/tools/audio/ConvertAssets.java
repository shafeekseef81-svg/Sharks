import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;

import View.audio.AudioData;
import View.audio.ImaAdpcm;
import View.audio.PcmData;
import View.audio.WavFile;

/**
 * Bonus B22: checks the 32 sound assets against the asset manifest (section 6: name, rate, bits, channels,
 * length, peak, loop join) and puts them into {@code resources/audio}: music and ambience as IMA ADPCM (a quarter
 * of the size, decoded by the game itself), effects as they are. The originals are only read, never changed.
 *
 * <p>It also writes {@code ASSETS.tsv} next to the sounds: for each file the SHA-256 of the original and of the
 * converted file, the exact length, the peak, the loop join of the original and the quality after compression.
 * The tests check the converted files against it, so quality and loops are tested without the originals in Git.
 *
 * <pre>
 *   ./build.sh
 *   java -cp build/classes tools/audio/ConvertAssets.java &lt;assets folder&gt; resources/audio [report file]
 * </pre>
 *
 * The originals stay outside Git (asset manifest, section 7). Exit code 1 if a file is missing or unreadable;
 * the other findings are reported and left to the team to decide.
 *
 * <p>Owner: Rakan Ziyan.
 */
public final class ConvertAssets {

    /** One row of the asset manifest, section 2. */
    record Spec(String folder, String name, int channels, double seconds, boolean loop, int bpm) {
    }

    static final List<Spec> SPECS = List.of(
            new Spec("music", "music-opening", 2, 8.0, false, 0),
            new Spec("music", "music-menu", 2, 60.0, true, 64),
            new Spec("music", "music-setup", 2, 60.0, true, 80),
            new Spec("music", "music-easy", 2, 60.0, true, 80),
            new Spec("music", "music-medium", 2, 60.0, true, 96),
            new Spec("music", "music-hard", 2, 60.0, true, 120),
            new Spec("music", "music-question", 2, 30.0, true, 64),
            new Spec("music", "music-final", 2, 60.0, true, 120),
            new Spec("music", "music-victory", 2, 24.0, false, 100),
            new Spec("ambience", "amb-underwater", 1, 30.0, true, 0),
            new Spec("ambience", "amb-easy", 1, 30.0, true, 0),
            new Spec("ambience", "amb-medium", 1, 30.0, true, 0),
            new Spec("ambience", "amb-hard", 1, 30.0, true, 0),
            new Spec("sfx", "sfx-button", 1, 0.08, false, 0),
            new Spec("sfx", "sfx-screen", 1, 0.40, false, 0),
            new Spec("sfx", "sfx-turn", 1, 0.40, false, 0),
            new Spec("sfx", "sfx-tail-slap", 1, 0.35, false, 0),
            new Spec("sfx", "sfx-roll", 1, 0.60, false, 0),
            new Spec("sfx", "sfx-dice-land", 1, 0.20, false, 0),
            new Spec("sfx", "sfx-six", 1, 0.80, false, 0),
            new Spec("sfx", "sfx-special-die", 1, 0.80, false, 0),
            new Spec("sfx", "sfx-step", 1, 0.08, false, 0),
            new Spec("sfx", "sfx-land", 1, 0.20, false, 0),
            new Spec("sfx", "sfx-capture", 1, 0.70, false, 0),
            new Spec("sfx", "sfx-double-block", 1, 0.50, false, 0),
            new Spec("sfx", "sfx-protection", 1, 0.60, false, 0),
            new Spec("sfx", "sfx-correct", 1, 0.70, false, 0),
            new Spec("sfx", "sfx-wrong", 1, 0.60, false, 0),
            new Spec("sfx", "sfx-surprise", 1, 1.20, false, 0),
            new Spec("sfx", "sfx-finish", 1, 1.20, false, 0),
            new Spec("sfx", "sfx-victory", 1, 1.50, false, 0),
            new Spec("sfx", "sfx-thunder", 1, 3.00, false, 0));

    /** -1 dBFS, the highest peak the manifest allows. */
    static final double PEAK_LIMIT = Math.pow(10, -1 / 20.0);

    private ConvertAssets() {
    }

    public static void main(String[] args) throws IOException {
        if (args.length < 2) {
            System.err.println("usage: java -cp build/classes tools/audio/ConvertAssets.java <assets> <out> [report]");
            System.exit(2);
        }
        Path assets = Path.of(args[0]);
        Path out = Path.of(args[1]);
        List<String> lines = new ArrayList<>();
        List<String> manifest = new ArrayList<>();
        manifest.add("# B22 sound assets: written by tools/audio/ConvertAssets.java; seam = loop join of the original "
                + "(jump / average step), snr_db = after IMA ADPCM, -1 for PCM");
        manifest.add("name\tfolder\tchannels\tframes\tpeak_db\tseam\tsnr_db\tsha256_original\tsha256_converted");
        int missing = 0;
        int findings = 0;
        long inBytes = 0;
        long outBytes = 0;
        lines.add(String.format("%-18s %-6s %8s %8s %8s %-7s %s", "file", "ch", "seconds", "peak dB", "SNR dB",
                "result", "notes"));
        for (Spec spec : SPECS) {
            Path source = assets.resolve(spec.folder()).resolve(spec.name() + ".wav");
            if (!Files.isRegularFile(source)) {
                lines.add(String.format("%-18s %-6s %8s %8s %8s %-7s %s", spec.name(), "-", "-", "-", "-", "MISSING",
                        source));
                missing++;
                continue;
            }
            AudioData data;
            try (InputStream in = Files.newInputStream(source)) {
                data = WavFile.read(spec.name(), in);
            } catch (IOException e) {
                lines.add(String.format("%-18s %-6s %8s %8s %8s %-7s %s", spec.name(), "-", "-", "-", "-", "FAIL",
                        e.getMessage()));
                missing++;
                continue;
            }
            if (!(data instanceof PcmData pcm)) {
                lines.add(String.format("%-18s %-6s %8s %8s %8s %-7s %s", spec.name(), "-", "-", "-", "-", "FAIL",
                        "not 16-bit PCM"));
                missing++;
                continue;
            }
            List<String> notes = new ArrayList<>();
            short[] samples = pcm.samples();
            if (pcm.channels() != spec.channels()) {
                notes.add((pcm.channels() == 1 ? "mono" : "stereo") + ", manifest says "
                        + (spec.channels() == 1 ? "mono" : "stereo"));
            }
            double seconds = pcm.seconds();
            if (spec.folder().equals("sfx")) {
                if (seconds > spec.seconds() + 0.0005) {
                    notes.add(String.format(Locale.ROOT, "longer than the %.2f s maximum", spec.seconds()));
                }
            } else if (Math.abs(seconds - spec.seconds()) > 0.0005) {
                String bars = "";
                if (spec.bpm() > 0) {
                    double count = seconds / (240.0 / spec.bpm());
                    bars = Math.abs(count - Math.round(count)) < 0.01
                            ? String.format(Locale.ROOT, " (= %d whole bars at %d BPM, loops cleanly)", Math.round(count),
                                    spec.bpm())
                            : String.format(Locale.ROOT, " (%.2f bars at %d BPM: NOT whole bars)", count, spec.bpm());
                }
                notes.add(String.format(Locale.ROOT, "%.2f s, manifest says %.1f s%s", seconds, spec.seconds(), bars));
            }
            double peak = 0;
            for (short s : samples) {
                peak = Math.max(peak, Math.abs(s / 32768.0));
            }
            if (peak > PEAK_LIMIT) {
                notes.add("peak above -1 dBFS");
            }
            if (spec.loop()) {
                double seam = seamRatio(samples, pcm.channels());
                if (seam > 6) {
                    notes.add(String.format(Locale.ROOT, "loop join jumps %.1fx the usual step: listen to it", seam));
                }
            }
            Path target = out.resolve(spec.folder()).resolve(spec.name() + ".wav");
            Files.createDirectories(target.getParent());
            double snr = Double.NaN;
            try (OutputStream o = Files.newOutputStream(target)) {
                if (spec.folder().equals("sfx")) {
                    WavFile.writePcm(pcm, o);
                } else {
                    ImaAdpcm.Data adpcm = ImaAdpcm.encode(spec.name(), samples, pcm.channels());
                    snr = snr(samples, ImaAdpcm.decodeAll(adpcm));
                    WavFile.writeAdpcm(adpcm, o);
                }
            }
            inBytes += Files.size(source);
            outBytes += Files.size(target);
            manifest.add(String.join("\t", spec.name(), spec.folder(), Integer.toString(pcm.channels()),
                    Integer.toString(pcm.frames()), String.format(Locale.ROOT, "%.2f", 20 * Math.log10(Math.max(peak, 1e-9))),
                    String.format(Locale.ROOT, "%.3f", seamRatio(samples, pcm.channels())),
                    Double.isNaN(snr) ? "-1" : String.format(Locale.ROOT, "%.2f", snr), sha256(source), sha256(target)));
            boolean ok = notes.isEmpty();
            findings += ok ? 0 : 1;
            lines.add(String.format(Locale.ROOT, "%-18s %-6s %8.3f %8.1f %8s %-7s %s", spec.name(),
                    pcm.channels() == 1 ? "mono" : "stereo", seconds, 20 * Math.log10(Math.max(peak, 1e-9)),
                    Double.isNaN(snr) ? "-" : String.format(Locale.ROOT, "%.1f", snr), ok ? "PASS" : "CHECK",
                    String.join("; ", notes)));
        }
        lines.add("");
        lines.add(String.format(Locale.ROOT, "%d files, %d missing or unreadable, %d with findings. %.1f MB in, %.1f MB "
                + "out.", SPECS.size(), missing, findings, inBytes / 1e6, outBytes / 1e6));
        lines.add("All files: 44.1 kHz, 16-bit (checked on reading). SNR = music/ambience after IMA ADPCM vs original.");
        PrintStream console = new PrintStream(System.out, true, StandardCharsets.UTF_8);
        lines.forEach(console::println);
        if (args.length > 2) {
            Files.write(Path.of(args[2]), lines, StandardCharsets.UTF_8);
        }
        if (missing == 0) {
            Files.write(out.resolve("ASSETS.tsv"), manifest, StandardCharsets.UTF_8);
        }
        System.exit(missing > 0 ? 1 : 0);
    }

    static String sha256(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
        } catch (NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** The jump from the last frame to the first, in units of the average step between neighbouring frames. */
    static double seamRatio(short[] s, int channels) {
        int frames = s.length / channels;
        double worst = 0;
        for (int c = 0; c < channels; c++) {
            double sum = 0;
            for (int i = 1; i < frames; i++) {
                sum += Math.abs(s[i * channels + c] - s[(i - 1) * channels + c]);
            }
            double average = Math.max(1, sum / (frames - 1));
            double jump = Math.abs(s[c] - s[(frames - 1) * channels + c]);
            worst = Math.max(worst, jump / average);
        }
        return worst;
    }

    static double snr(short[] original, short[] decoded) {
        double signal = 0;
        double noise = 0;
        for (int i = 0; i < original.length; i++) {
            signal += (double) original[i] * original[i];
            double d = original[i] - decoded[i];
            noise += d * d;
        }
        return noise == 0 ? 99 : 10 * Math.log10(signal / noise);
    }
}
