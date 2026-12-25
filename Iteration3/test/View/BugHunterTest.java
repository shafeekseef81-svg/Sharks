package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.LearningSummaryTest;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionBank;

/** B18: the results screen names the Bug Hunter of the match beside the race winner. */
class BugHunterTest {

    private static Component find(Component root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof Container container) {
            for (Component child : container.getComponents()) {
                Component hit = find(child, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static List<Player> ranking() {
        return List.of(new Player("Dana", PlayerColor.RED, 56), new Player("Noa", PlayerColor.BLUE, 56));
    }

    @Test
    @DisplayName("Shown for a match with questions, hidden for Easy and cleared by the next results")
    void bugHunterLine() throws Exception {
        LearningSummaryTest.Played medium = LearningSummaryTest.play(Difficulty.MEDIUM, 4,
                QuestionBank.ofCourseQuestions(), c -> c == PlayerColor.RED);
        LearningSummaryTest.Played easy = LearningSummaryTest.play(Difficulty.EASY, 3,
                QuestionBank.ofCourseQuestions(), c -> true);
        SwingUtilities.invokeAndWait(() -> {
            GameResultsView view = new GameResultsView();
            JLabel line = (JLabel) find(view, "results.bugHunter");
            view.showResults(ranking(), Difficulty.MEDIUM, "00:10:00");
            assertFalse(line.isVisible(), "nothing until the match is handed over");

            view.setMatch(medium.record());
            assertTrue(line.isVisible());
            int red = PlayerColor.RED.ordinal();
            assertTrue(line.getText().startsWith("Bug Hunter: Dana (" + medium.right()[red] + " of "
                    + medium.asked()[red] + " right)"), line.getText());
            JLabel review = (JLabel) find(view, "results.toReview");
            assertTrue(review.isVisible() && review.getText().startsWith("To review: "), review.getText());

            view.showResults(ranking(), Difficulty.EASY, "00:05:00");
            assertFalse(line.isVisible(), "the next match starts clean");
            view.setMatch(easy.record());
            assertFalse(line.isVisible());
            view.setMatch(null);
            assertFalse(line.isVisible());
        });
        assertEquals(medium.asked()[PlayerColor.RED.ordinal()], medium.right()[PlayerColor.RED.ordinal()]);
    }
}
