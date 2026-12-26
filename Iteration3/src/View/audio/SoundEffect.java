package View.audio;

import java.util.Random;

/**
 * The 19 sound effects of the Premium Ocean Edition (bonus B22), each with its file in {@code /audio/sfx/}, its
 * place in the mix, and a short sound made in code for when the file is missing (asset manifest, section 4).
 *
 * <p>The first nine are the sounds of B8 and have the same names ({@code View.components.Sfx.Sound}): the game's
 * existing {@code Sfx.play} calls play them. The other ten are moments that had no sound before; they are played
 * when the screen announces the moment ({@code View.components.VisualEvents}). See {@code docs/B22_Audio.md}.
 *
 * <p>Owner: Rakan Ziyan.
 */
public enum SoundEffect {
    /** The dice tumble on the table. */
    ROLL("sfx-roll", 0, false, 150),
    /** A piece passes a square (up to 30 times a second, so a little quieter). */
    STEP("sfx-step", -6, false, 20),
    /** A piece reaches its final square. */
    LAND("sfx-land", -2, false, 60),
    /** A piece is captured and sent home. */
    CAPTURE("sfx-capture", 0, true, 150),
    /** A correct answer. */
    CORRECT("sfx-correct", 0, false, 300),
    /** A wrong answer, or no answer. */
    WRONG("sfx-wrong", 0, false, 300),
    /** A surprise square opens. */
    SURPRISE("sfx-surprise", 0, false, 400),
    /** A piece reaches the finish. */
    FINISH("sfx-finish", 0, true, 300),
    /** The winner is revealed. */
    VICTORY("sfx-victory", 0, true, 1500),
    /** A button is pressed. */
    BUTTON("sfx-button", -6, false, 60),
    /** Another screen is shown. */
    SCREEN("sfx-screen", -5, false, 250),
    /** A new player's turn. */
    TURN("sfx-turn", -3, false, 300),
    /** The shark's tail strikes the dice. */
    TAIL_SLAP("sfx-tail-slap", -2, false, 150),
    /** The dice come to rest. */
    DICE_LAND("sfx-dice-land", -2, false, 120),
    /** A regular 6. */
    SIX("sfx-six", 0, false, 300),
    /** A Boost or UltraBoost result that multiplies the move. */
    SPECIAL_DIE("sfx-special-die", 0, false, 300),
    /** A Double Block forms. */
    DOUBLE_BLOCK("sfx-double-block", 0, false, 300),
    /** A piece lands on a protection square. */
    PROTECTION("sfx-protection", -2, false, 300),
    /** Rare distant thunder in a Hard game. */
    THUNDER("sfx-thunder", -3, true, 8000);

    private static final int RATE = AudioData.RATE;

    private final String file;
    private final double levelDb;
    private final boolean ducks;
    private final int minGapMs;

    SoundEffect(String file, double levelDb, boolean ducks, int minGapMs) {
        this.file = file;
        this.levelDb = levelDb;
        this.ducks = ducks;
        this.minGapMs = minGapMs;
    }

    /** @return the file name without {@code .wav} */
    public String file() {
        return file;
    }

    /** @return how much quieter than full volume it plays, in dB */
    public double levelDb() {
        return levelDb;
    }

    /** @return whether the music dips while it plays */
    public boolean ducks() {
        return ducks;
    }

    /**
     * @return the shortest time between two plays of this effect, in milliseconds; a repeat that comes sooner is
     *         the same moment reported twice and is not played again (a step may still sound 30 times a second)
     */
    public int minGapMs() {
        return minGapMs;
    }

    /** @return the fallback made in code: short (under 1 s), never louder than 0.7 */
    public float[] synthesise() {
        Random noise = new Random(ordinal() * 7919L + 1);
        return switch (this) {
            case ROLL -> {
                float[] s = new float[(int) (RATE * 0.55)];
                double at = 0;
                double gap = 0.11;
                double loud = 0.5;
                for (int i = 0; i < 6; i++) {
                    add(s, knock(0.035, 1700 + noise.nextInt(900), loud, noise), at);
                    at += gap;
                    gap *= 0.72;
                    loud *= 0.8;
                }
                yield s;
            }
            case STEP -> knock(0.05, 880, 0.2, noise);
            case LAND -> knock(0.11, 440, 0.4, noise);
            case CAPTURE -> {
                float[] s = swish(0.38, 0.3, noise);
                add(s, knock(0.14, 160, 0.55, noise), 0.24);
                yield s;
            }
            case CORRECT -> chime(new double[] {784, 1175}, 0.09, 0.30, 0.35);
            case WRONG -> chime(new double[] {330, 247}, 0.13, 0.26, 0.30);
            case SURPRISE -> chime(new double[] {988, 1319, 1568, 2093}, 0.055, 0.22, 0.22);
            case FINISH -> chime(new double[] {659, 784, 988}, 0.08, 0.32, 0.30);
            case VICTORY -> chime(new double[] {523, 659, 784, 1047}, 0.11, 0.45, 0.30);
            case BUTTON -> knock(0.04, 1400, 0.15, noise);
            case SCREEN -> swish(0.32, 0.18, noise);
            case TURN -> chime(new double[] {880, 1109}, 0.08, 0.18, 0.22);
            case TAIL_SLAP -> {
                float[] s = swish(0.30, 0.3, noise);
                add(s, knock(0.12, 120, 0.45, noise), 0.02);
                yield s;
            }
            case DICE_LAND -> knock(0.12, 300, 0.45, noise);
            case SIX -> chime(new double[] {784, 988, 1319}, 0.06, 0.30, 0.28);
            case SPECIAL_DIE -> chime(new double[] {523, 784, 1047, 1568}, 0.05, 0.35, 0.25);
            case DOUBLE_BLOCK -> {
                float[] s = knock(0.30, 620, 0.35, noise);
                add(s, knock(0.18, 620, 0.35, noise), 0.11);
                yield s;
            }
            case PROTECTION -> chime(new double[] {1319, 1760, 2349}, 0.07, 0.30, 0.16);
            case THUNDER -> rumble(0.95, noise);
        };
    }

    /** A short wooden knock: a damped tone with a click at the start. */
    private static float[] knock(double seconds, double hz, double loud, Random noise) {
        float[] s = new float[(int) (RATE * seconds)];
        for (int i = 0; i < s.length; i++) {
            double t = i / (double) RATE;
            double click = i < 90 ? (noise.nextFloat() * 2 - 1) * (1 - i / 90.0) * 0.5 : 0;
            s[i] = (float) ((Math.sin(2 * Math.PI * hz * t) * 0.8 + Math.sin(2 * Math.PI * hz * 2.7 * t) * 0.2 + click)
                    * Math.exp(-t * 38) * loud);
        }
        return s;
    }

    /** Bell-like notes one after another, each ringing out. */
    private static float[] chime(double[] hz, double spacing, double ring, double loud) {
        float[] s = new float[(int) (RATE * (spacing * hz.length + ring))];
        for (int n = 0; n < hz.length; n++) {
            int start = (int) (RATE * spacing * n);
            for (int i = 0; start + i < s.length; i++) {
                double t = i / (double) RATE;
                double env = Math.min(1, t / 0.004) * Math.exp(-t * (4.5 / ring));
                double tone = Math.sin(2 * Math.PI * hz[n] * t) * 0.8 + Math.sin(2 * Math.PI * hz[n] * 2 * t) * 0.2;
                s[start + i] += (float) (tone * env * loud);
            }
        }
        return s;
    }

    /** Soft noise that rises and falls: a swish of water. */
    private static float[] swish(double seconds, double loud, Random noise) {
        float[] s = new float[(int) (RATE * seconds)];
        double low = 0;
        for (int i = 0; i < s.length; i++) {
            low += ((noise.nextFloat() * 2 - 1) - low) * 0.15;
            s[i] = (float) (low * loud * 2.5 * Math.sin(Math.PI * i / s.length));
        }
        return s;
    }

    /** A low rumble that swells and fades, without a sharp crack. */
    private static float[] rumble(double seconds, Random noise) {
        float[] s = new float[(int) (RATE * seconds)];
        double low = 0;
        for (int i = 0; i < s.length; i++) {
            low += ((noise.nextFloat() * 2 - 1) - low) * 0.01;
            double w = Math.sin(Math.PI * i / s.length);
            s[i] = (float) (low * 6 * w * w);
        }
        return s;
    }

    private static void add(float[] into, float[] sound, double atSeconds) {
        int start = (int) (atSeconds * RATE);
        for (int i = 0; i < sound.length && start + i < into.length; i++) {
            into[start + i] += sound[i];
        }
    }
}
