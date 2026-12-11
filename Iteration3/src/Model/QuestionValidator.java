package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Checks the question form of the administrator, field by field (T3-04, FR-58). Its rules are those of
 * {@link Question} and a little stricter (a repeated answer is found whatever its case), so a form that passes
 * always makes a valid question, and every message names the field to fix.
 */
public final class QuestionValidator {

    /** Longest question text, in characters. The card scrolls when the text is long (T3-06). */
    public static final int MAX_TEXT = 600;
    /** Longest answer, in characters. */
    public static final int MAX_ANSWER = 120;

    private QuestionValidator() {
    }

    /**
     * The messages of one check; a field without a problem has {@code null}.
     *
     * @param answerErrors one entry per answer, A to D
     */
    public record Result(String levelError, String textError, List<String> answerErrors, String correctError,
                         Difficulty level, String text, List<String> answers, int correctIndex) {

        public Result {
            answerErrors = Collections.unmodifiableList(new ArrayList<>(answerErrors));
        }

        /** @return whether no field has a message */
        public boolean isValid() {
            return levelError == null && textError == null && correctError == null
                    && answerErrors.stream().allMatch(e -> e == null);
        }

        /**
         * @param id the id of the new question, or of the question being edited
         * @return the question the form describes, with its fields trimmed
         * @throws IllegalStateException if the form is not valid
         */
        public Question toQuestion(String id) {
            if (!isValid()) {
                throw new IllegalStateException("The form has errors: " + this);
            }
            return new Question(id, level, text, answers, correctIndex);
        }
    }

    /**
     * @param text    the question as typed
     * @param answers the four answers as typed (null counts as empty)
     * @param correct the index of the answer marked correct, or -1 when none is marked
     * @param level   the chosen level, or null when none is chosen
     */
    public static Result validate(String text, String[] answers, int correct, Difficulty level) {
        String trimmedText = text == null ? "" : text.strip();
        List<String> trimmed = new ArrayList<>();
        List<String> answerErrors = new ArrayList<>();
        for (int i = 0; i < Question.ANSWER_COUNT; i++) {
            String a = answers != null && i < answers.length && answers[i] != null ? answers[i].strip() : "";
            trimmed.add(a);
            answerErrors.add(answerError(trimmed, i));
        }
        return new Result(level == null ? "Choose the level of the question." : null,
                textError(trimmedText), answerErrors,
                correct < 0 || correct >= Question.ANSWER_COUNT ? "Mark the correct answer." : null,
                level, trimmedText, trimmed, correct);
    }

    /**
     * The longest explanation (bonus B3). It is shown on the question card under the correct answer, so it
     * stays short enough to read in a few seconds.
     */
    public static final int MAX_EXPLANATION = 300;

    /**
     * @param explanation the explanation as typed; null or blank means none, which is allowed
     * @return null when it is acceptable, otherwise the message to show
     */
    public static String explanationError(String explanation) {
        int length = explanation == null ? 0 : explanation.strip().length();
        return length > MAX_EXPLANATION
                ? "The explanation is " + length + " characters long; at most " + MAX_EXPLANATION + " are allowed."
                : null;
    }

    private static String textError(String text) {
        if (text.isEmpty()) {
            return "Enter the question.";
        }
        if (text.length() > MAX_TEXT) {
            return "The question is " + text.length() + " characters long; at most " + MAX_TEXT + " are allowed.";
        }
        return null;
    }

    /** The message of answer {@code i}, given the answers before it. */
    private static String answerError(List<String> answers, int i) {
        String a = answers.get(i);
        String letter = String.valueOf((char) ('A' + i));
        if (a.isEmpty()) {
            return "Enter answer " + letter + ".";
        }
        if (a.length() > MAX_ANSWER) {
            return "Answer " + letter + " is too long: at most " + MAX_ANSWER + " characters.";
        }
        for (int j = 0; j < i; j++) {
            if (answers.get(j).toLowerCase(Locale.ROOT).equals(a.toLowerCase(Locale.ROOT))) {
                return "Same as answer " + (char) ('A' + j) + ".";
            }
        }
        return null;
    }

}
