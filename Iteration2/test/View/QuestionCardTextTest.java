package View;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Question;
import Model.QuestionBank;
import Model.QuestionFactory;
import Model.QuestionResult;

/**
 * The question card shows every course question and its correct answer in full (FR-34, FR-36).
 *
 * <p><b>Why this class exists.</b> The card is a fixed-width column ({@code BoxLayout}). The question text is a
 * left-aligned label that wraps at a fixed width, and the answer grid was a centred row. In a {@code BoxLayout}
 * a centred row next to a left-aligned one moves the left-aligned one right by half the grid's preferred width,
 * so the text label got less width than it wraps at and the end of its lines was not painted. On
 * {@code iteration-2} {@code eb649c0}, 25 of the 36 course questions lost text, and 8 of the "The correct answer
 * is" lines did. Example: Q-036 showed "Which statement about verification an".
 *
 * <p>The existing card tests lay out every component at its own preferred size, which hides this. Here only
 * the card gets its size, as the overlay gives it, and the card lays out its children itself.
 */
class QuestionCardTextTest {

    private final QuestionBank bank = QuestionBank.ofCourseQuestions();
    private final Map<Difficulty, QuestionFactory> factories = QuestionFactory.forBank(bank, new Random(7));

    @Test
    @DisplayName("FR-34: every course question is shown in full on the card (no line is cut at the right edge)")
    void everyQuestionTextFits() throws Exception {
        List<String> cut = new ArrayList<>();
        onEdt(() -> {
            for (Question q : bank.all()) {
                QuestionDialog card = new QuestionDialog(q, "Rakan", i -> factories.get(q.level()).judge(q, i),
                        r -> { });
                layOutAsOverlay(card);
                if (!fits(find(card, "question.text"))) {
                    cut.add(q.id());
                }
            }
        });
        assertTrue(cut.isEmpty(), "question text cut on the card: " + cut);
    }

    @Test
    @DisplayName("FR-36: after a wrong answer, the correct answer is shown in full for every course question")
    void everyCorrectAnswerLineFits() throws Exception {
        List<String> cut = new ArrayList<>();
        onEdt(() -> {
            for (Question q : bank.all()) {
                QuestionDialog card = new QuestionDialog(q, "Rakan", i -> factories.get(q.level()).judge(q, i),
                        r -> { });
                card.submit(QuestionResult.NO_ANSWER);
                layOutAsOverlay(card);
                if (!fits(find(card, "question.correctAnswer"))) {
                    cut.add(q.id());
                }
            }
        });
        assertTrue(cut.isEmpty(), "correct-answer line cut on the card: " + cut);
    }

    /** A wrapped label is shown in full when its parent gives it at least the width its text wraps at. */
    private static boolean fits(Component label) {
        assertTrue(label instanceof JLabel, "no such label on the card");
        return label.getWidth() >= label.getPreferredSize().width;
    }

    /** Like {@code ModalOverlay}: the card gets its preferred size, and every container lays out its children. */
    private static void layOutAsOverlay(Container card) {
        card.setSize(card.getPreferredSize());
        layOutChildren(card);
    }

    private static void layOutChildren(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container inner) {
                layOutChildren(inner);
            }
        }
    }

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

    private static void onEdt(Runnable action) throws Exception {
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }
}
