package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.function.Predicate;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** B18: who caught the most bugs, and which course topics to review, counted from a finished match. */
public class LearningSummaryTest {

    /** A bank whose three questions are all about reviews, so the topic to review is known in advance. */
    private static QuestionBank reviewsOnly() {
        return new QuestionBank(CourseQuestions.all().stream()
                .filter(q -> List.of("Q-040", "Q-044", "Q-039").contains(q.id())).toList());
    }

    /** A match, and how many questions each player got and answered right while it was played. */
    public record Played(MatchRecord record, int[] asked, int[] right) {
    }

    /** Plays a whole match; {@code knows} says which players answer every question correctly. */
    public static Played play(Difficulty level, long seed, QuestionBank bank, Predicate<PlayerColor> knows) {
        MatchRecorder recorder = new MatchRecorder(new GameSettings(level, List.of(
                new GameSettings.PlayerSetup("Dana", PlayerColor.RED),
                new GameSettings.PlayerSetup("Noa", PlayerColor.BLUE))), seed, bank);
        GameModel game = recorder.model();
        Random choices = new Random(seed);
        int[] asked = new int[4];
        int[] right = new int[4];
        while (!game.isGameOver()) {
            PlayerColor active = game.currentPlayer().color();
            if (game.phase() == TurnPhase.RESOLVING && game.pendingEffect().type() == SquareType.QUESTION) {
                int correct = game.pendingQuestion().correctIndex();
                boolean answersRight = knows.test(active);
                asked[active.ordinal()]++;
                right[active.ordinal()] += answersRight ? 1 : 0;
                recorder.applyAnswer(game.judgeAnswer(answersRight ? correct : (correct + 1) % 4));
            } else if (game.phase() == TurnPhase.RESOLVING) {
                SurprisePrompt prompt = game.pendingSurprise();
                recorder.applySurprise(prompt.needsChoice()
                        ? game.resolveSurprise(prompt, prompt.targets().get(choices.nextInt(prompt.targets().size())))
                        : prompt.resolve());
            } else if (!game.legalMoves().isEmpty()) {
                List<Piece> movable = new ArrayList<>(game.legalMoves().keySet());
                recorder.move(movable.get(choices.nextInt(movable.size())));
            } else {
                recorder.roll();
            }
        }
        return new Played(recorder.record(), asked, right);
    }

    @Test
    @DisplayName("The player with the most right answers is the Bug Hunter; missed topics are listed for review")
    void theOneWhoKnowsHunts() {
        Played match = play(Difficulty.MEDIUM, 4, reviewsOnly(), c -> c == PlayerColor.RED);
        int red = PlayerColor.RED.ordinal();
        assertTrue(match.asked()[red] > 0 && match.asked()[PlayerColor.BLUE.ordinal()] > 0, "both were asked");

        LearningSummary summary = LearningSummary.of(match.record()).orElseThrow();

        assertEquals(List.of("Dana"), summary.hunters());
        assertEquals(match.right()[red], summary.right());
        assertEquals(match.asked()[red], summary.asked());
        assertEquals(List.of(CourseNotes.Topic.REVIEWS), summary.toReview());
    }

    @Test
    @DisplayName("Nobody is a hunter when every answer was wrong, and Easy has no questions to sum up")
    void nobodyAndNothing() {
        LearningSummary none = LearningSummary.of(play(Difficulty.HARD, 2, reviewsOnly(), c -> false).record())
                .orElseThrow();
        assertEquals(List.of(), none.hunters());
        assertEquals(List.of(CourseNotes.Topic.REVIEWS), none.toReview());

        assertTrue(LearningSummary.of(play(Difficulty.EASY, 3, QuestionBank.ofCourseQuestions(), c -> true)
                .record()).isEmpty());
    }

    @Test
    @DisplayName("Equal right answers go to the better rate; a full tie is shared; the two most missed topics win")
    void tiesAndTopics() {
        Map<String, int[]> rateDecides = new java.util.LinkedHashMap<>();
        rateDecides.put("Dana", new int[] {3, 6});
        rateDecides.put("Noa", new int[] {3, 4});
        assertEquals(List.of("Noa"), LearningSummary.from(rateDecides, Map.of()).hunters());

        Map<String, int[]> shared = new java.util.LinkedHashMap<>();
        shared.put("Dana", new int[] {2, 3});
        shared.put("Noa", new int[] {2, 3});
        shared.put("Omar", new int[] {1, 1});
        LearningSummary tie = LearningSummary.from(shared, Map.of(CourseNotes.Topic.TESTING, 1,
                CourseNotes.Topic.REVIEWS, 3, CourseNotes.Topic.MAINTENANCE, 2));
        assertEquals(List.of("Dana", "Noa"), tie.hunters());
        assertEquals(List.of(CourseNotes.Topic.REVIEWS, CourseNotes.Topic.MAINTENANCE), tie.toReview());
    }
}
