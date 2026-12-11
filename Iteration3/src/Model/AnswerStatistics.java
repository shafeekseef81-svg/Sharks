package Model;

import java.util.List;
import java.util.Map;

/** Reads the answer statistics of questions (bonus B3, part 3). Owner: Mohamed Zereny. */
public interface AnswerStatistics {

    /**
     * @param questions the questions as they are now
     * @return the statistics of each question's current content, by id; a question never answered in its
     *         current form has {@link AnswerStat#NONE}
     * @throws DataStoreException if they cannot be read
     */
    Map<String, AnswerStat> forQuestions(List<Question> questions);
}
