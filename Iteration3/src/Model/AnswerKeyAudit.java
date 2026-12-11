package Model;

import java.util.ArrayList;
import java.util.List;

/**
 * Checks the answer key of the question bank for patterns players can exploit without knowing the course
 * (bonus B5, a follow-up to the Learning Loop). It only reads questions and only gives review suggestions: a
 * long correct answer can be the most precise one, so it is never treated as a defect and nothing is changed.
 * Owner: Mohamed Zereny.
 */
public final class AnswerKeyAudit {

    /** The correct answer is suggested for review when it is at least this many times as long as any other. */
    public static final double LENGTH_RATIO = 1.25;

    private AnswerKeyAudit() {
    }

    /**
     * @param answers the four answers, as typed (spaces around them do not count)
     * @param correct the index of the correct answer, or a negative number when none is chosen yet
     * @return a review suggestion when the correct answer is clearly the longest, otherwise null
     */
    public static String lengthSuggestion(List<String> answers, int correct) {
        if (answers == null || answers.size() != Question.ANSWER_COUNT || correct < 0 || correct >= answers.size()) {
            return null;
        }
        int longestOther = 0;
        for (int i = 0; i < answers.size(); i++) {
            String a = answers.get(i) == null ? "" : answers.get(i).strip();
            if (a.isEmpty()) {
                return null;                                   // an unfinished question says nothing yet
            }
            if (i != correct) {
                longestOther = Math.max(longestOther, a.length());
            }
        }
        int length = answers.get(correct).strip().length();
        return length > longestOther && length >= LENGTH_RATIO * longestOther
                ? "Suggestion: the correct answer is much longer than the others, so players may guess it."
                : null;
    }

    /**
     * @param correctAt how many correct answers are stored at A, B, C and D
     * @param flagged   the ids of the questions with a length suggestion, in bank order
     */
    public record Report(int[] correctAt, List<String> flagged) {

        public Report {
            correctAt = correctAt.clone();
            flagged = List.copyOf(flagged);
        }

        @Override
        public int[] correctAt() {
            return correctAt.clone();
        }

        /** @return for example "A 14 · B 15 · C 8 · D 2" */
        public String positions() {
            return "A " + correctAt[0] + " · B " + correctAt[1] + " · C " + correctAt[2] + " · D " + correctAt[3];
        }
    }

    /** @return where the correct answers of {@code questions} are stored, and which have a length suggestion */
    public static Report of(List<Question> questions) {
        int[] at = new int[Question.ANSWER_COUNT];
        List<String> flagged = new ArrayList<>();
        for (Question q : questions) {
            at[q.correctIndex()]++;
            if (lengthSuggestion(q.answers(), q.correctIndex()) != null) {
                flagged.add(q.id());
            }
        }
        return new Report(at, flagged);
    }
}
