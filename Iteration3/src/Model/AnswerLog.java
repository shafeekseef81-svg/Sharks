package Model;

/**
 * Receives every answer the game judges (bonus B3, Learning Loop, part 3). {@link QuestionFactory#judge} calls
 * it once per judged answer, and the question card judges each question once. An implementation must return
 * quickly and must not throw; whatever it throws is ignored, so the game is never stopped by statistics.
 * Owner: Mohamed Zereny.
 */
@FunctionalInterface
public interface AnswerLog {

    /** Records nothing: the log of a bank that has none. */
    AnswerLog NONE = (question, correct) -> { };

    /**
     * @param question the question that was answered
     * @param correct  whether the answer was correct; No Answer is not correct
     */
    void record(Question question, boolean correct);
}
