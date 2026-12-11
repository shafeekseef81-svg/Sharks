package Model;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;

/**
 * How often one question was answered, and how often correctly (bonus B3, part 3). Owner: Mohamed Zereny.
 *
 * @param answers how many times it was answered
 * @param correct how many of those answers were correct
 */
public record AnswerStat(int answers, int correct) {

    /** A question that was never answered. */
    public static final AnswerStat NONE = new AnswerStat(0, 0);

    public AnswerStat {
        if (answers < 0 || correct < 0 || correct > answers) {
            throw new IllegalArgumentException(correct + " correct of " + answers + " answers");
        }
    }

    /** @return correct answers over answers, or 0 when there are none */
    public double correctRate() {
        return answers == 0 ? 0 : (double) correct / answers;
    }

    /** @return for example "75% of 8", or "-" when there are no answers */
    public String summary() {
        return answers == 0 ? "-" : Math.round(correctRate() * 100) + "% of " + answers;
    }

    /**
     * The statistics of a question belong to what the player answers: its level, text, answers and correct
     * answer, not its notes. An edited question, or a deleted id used again for a new question, gets a new
     * fingerprint, so unrelated answers are never counted together.
     *
     * @return a SHA-256 hex digest of the question's content
     */
    public static String fingerprint(Question q) {
        String content = String.join("\u0000", q.level().name(), q.text(), String.join("\u0000", q.answers()),
                String.valueOf(q.correctIndex()));
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 is part of every Java platform", e);
        }
    }
}
