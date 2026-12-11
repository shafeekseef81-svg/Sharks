package Model;

/**
 * Review suggestions for questions whose answers do not fit their level (bonus B3, part 3). They are hints for
 * the administrator, never an automatic change: a hard topic can be missed for good reasons. Thresholds are
 * deliberately wide, and nothing is suggested before {@link #MIN_ANSWERS} answers. Owner: Mohamed Zereny.
 */
public final class Calibration {

    /** Fewer answers than this say too little about a question. */
    public static final int MIN_ANSWERS = 10;
    /** An Easy question answered correctly less often than this is suggested for review. */
    public static final double EASY_LOW = 0.40;
    /** A Medium question outside this range is suggested for review. */
    public static final double MEDIUM_LOW = 0.20;
    public static final double MEDIUM_HIGH = 0.95;
    /** A Hard question answered correctly more often than this is suggested for review. */
    public static final double HARD_HIGH = 0.90;

    private Calibration() {
    }

    /** @return a suggestion for the administrator, or null when there is none */
    public static String suggestion(Difficulty level, AnswerStat stat) {
        if (stat.answers() < MIN_ANSWERS) {
            return null;
        }
        double rate = stat.correctRate();
        return switch (level) {
            case EASY -> rate < EASY_LOW
                    ? "Suggestion: often missed for an Easy question - check its wording or its level." : null;
            case MEDIUM -> rate < MEDIUM_LOW
                    ? "Suggestion: rarely answered correctly - check its wording, or consider Hard."
                    : rate > MEDIUM_HIGH ? "Suggestion: almost always answered correctly - consider Easy." : null;
            case HARD -> rate > HARD_HIGH
                    ? "Suggestion: almost always answered correctly for a Hard question - consider a lower level."
                    : null;
        };
    }
}
