package View;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.FontMetrics;
import java.awt.Insets;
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
import View.components.CustomButton;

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

    @Test
    @DisplayName("B3: after any answer, the explanation of every course question is shown in full")
    void everyExplanationFits() throws Exception {
        List<String> cut = new ArrayList<>();
        onEdt(() -> {
            for (Question q : bank.all()) {
                QuestionDialog card = new QuestionDialog(q, "Rakan", i -> factories.get(q.level()).judge(q, i),
                        r -> { });
                card.submit(QuestionResult.NO_ANSWER);
                layOutAsOverlay(card);
                if (!fits(find(card, "question.explanation"))) {
                    cut.add(q.id());
                }
            }
        });
        assertTrue(cut.isEmpty(), "explanation cut on the card: " + cut);
    }

    /**
     * The answer buttons paint their label by hand. On {@code fb6d66b} the correct answer of Q-036 was 671 px wide
     * on a button with 462 px for text, so it ran past the right edge (found 29/11, assessed 01/12).
     */
    @Test
    @DisplayName("FR-34: every answer of every course question is shown in full on its button")
    void everyAnswerFitsItsButton() throws Exception {
        List<String> cut = new ArrayList<>();
        onEdt(() -> {
            for (Question q : bank.all()) {
                QuestionDialog card = new QuestionDialog(q, "Rakan", i -> factories.get(q.level()).judge(q, i),
                        r -> { });
                layOutAsOverlay(card);
                for (int i = 0; i < Question.ANSWER_COUNT; i++) {
                    if (!fitsButton(card.answerButton(i))) {
                        cut.add(q.id() + " " + (char) ('A' + i));
                    }
                }
            }
        });
        assertTrue(cut.isEmpty(), "answer cut on its button: " + cut);
    }

    /** Every line of the label fits between the button's insets, and the button is tall enough for all lines. */
    private static boolean fitsButton(CustomButton button) {
        FontMetrics fm = button.getFontMetrics(button.getFont());
        Insets in = button.getInsets();
        List<String> lines = button.lines();
        for (String line : lines) {
            if (fm.stringWidth(line) > button.getWidth() - in.left - in.right) {
                return false;
            }
        }
        return lines.size() * fm.getHeight() <= button.getHeight() - in.top - in.bottom;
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
