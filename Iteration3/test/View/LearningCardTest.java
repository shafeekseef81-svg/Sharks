package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.CourseNotes;
import Model.CourseQuestions;
import Model.Difficulty;
import Model.Question;
import Model.QuestionResult;

import View.components.CustomButton;
import View.components.Icons;

/**
 * B18: the question card teaches. After answering it shows which answer was right and which was chosen, why
 * the right one is right, and whether the shark caught the bug; the orange buttons are readable. Owner:
 * Mohamed Zereny.
 *
 * <p>The buttons are painted into an image and the pixels are read, because the defect this fixes could not be
 * seen from the component's properties: the card set an accent colour that a disabled white button never
 * painted.
 */
class LearningCardTest {

    private static final Color RIGHT = new Color(0x0F7A41);
    private static final Color WRONG = new Color(0xC42B34);
    private static final Color INK = new Color(0x1B2240);
    /** A disabled answer on the ocean card that was neither chosen nor right. */
    private static final Color UNMARKED = new Color(0x0D2142);

    private static final Question QUESTION =
            new Question("T-1", Difficulty.MEDIUM, "Which one?", 2, "first", "second", "third", "fourth");

    static BufferedImage paint(CustomButton button, int width) throws Exception {
        BufferedImage[] image = new BufferedImage[1];
        SwingUtilities.invokeAndWait(() -> {
            button.setSize(width, button.getPreferredSize().height);
            image[0] = new BufferedImage(button.getWidth(), button.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image[0].createGraphics();
            button.paint(g);
            g.dispose();
        });
        return image[0];
    }

    /** The fill: a pixel inside the button that no label or mark covers. */
    private static Color fill(CustomButton button) throws Exception {
        BufferedImage image = paint(button, 480);
        return new Color(image.getRGB(9, image.getHeight() / 2), true);
    }

    private static long count(BufferedImage image, Color color) {
        long n = 0;
        for (int x = 0; x < image.getWidth(); x++) {
            for (int y = 0; y < image.getHeight(); y++) {
                if (image.getRGB(x, y) == color.getRGB()) {
                    n++;
                }
            }
        }
        return n;
    }

    private static QuestionDialog card(Question question) throws Exception {
        QuestionDialog[] holder = new QuestionDialog[1];
        SwingUtilities.invokeAndWait(() -> holder[0] = new QuestionDialog(question, "Dana",
                chosen -> new QuestionResult(question, chosen, chosen == question.correctIndex(),
                        chosen == question.correctIndex() ? question.steps() : -question.steps()),
                result -> { }, new int[] {0, 1, 2, 3}));
        return holder[0];
    }

    private static void submit(QuestionDialog card, int choice) throws Exception {
        SwingUtilities.invokeAndWait(() -> card.submit(choice));
    }

    @Test
    @DisplayName("A wrong choice is painted red and the right answer green, although both buttons are disabled")
    void wrongAndRightAreColoured() throws Exception {
        QuestionDialog card = card(QUESTION);
        submit(card, 0);

        assertFalse(card.answerButton(0).isEnabled());
        assertEquals(WRONG, fill(card.answerButton(0)), "the chosen wrong answer");
        assertEquals(RIGHT, fill(card.answerButton(2)), "the correct answer");
        assertEquals(UNMARKED, fill(card.answerButton(1)), "an answer nobody chose stays neutral");
    }

    @Test
    @DisplayName("A screen reader hears which answer was right and which was chosen")
    void marksAreAnnounced() throws Exception {
        QuestionDialog card = card(QUESTION);
        submit(card, 0);

        assertEquals("Answer A: first - your answer, not correct",
                card.answerButton(0).getAccessibleContext().getAccessibleName());
        assertEquals("Answer C: third - the correct answer",
                card.answerButton(2).getAccessibleContext().getAccessibleName());
        assertEquals("Answer B: second", card.answerButton(1).getAccessibleContext().getAccessibleName());
    }

    @Test
    @DisplayName("A right choice is green; with no answer only the right one is marked")
    void rightChoiceAndNoAnswer() throws Exception {
        QuestionDialog right = card(QUESTION);
        submit(right, 2);
        assertEquals(RIGHT, fill(right.answerButton(2)));
        assertEquals("Answer C: third - your answer, correct",
                right.answerButton(2).getAccessibleContext().getAccessibleName());

        QuestionDialog none = card(QUESTION);
        submit(none, QuestionResult.NO_ANSWER);
        assertEquals(RIGHT, fill(none.answerButton(2)));
        for (int i : new int[] {0, 1, 3}) {
            assertEquals(UNMARKED, fill(none.answerButton(i)), "answer " + i);
        }
    }

    @Test
    @DisplayName("The orange main button has dark ink text and icon; a player-coloured one keeps white")
    void orangeButtonsAreReadable() throws Exception {
        CustomButton[] buttons = new CustomButton[2];
        SwingUtilities.invokeAndWait(() -> {
            buttons[0] = new CustomButton("Play Again", Icons.get(Icons.Type.REFRESH, 18, Color.WHITE),
                    CustomButton.Variant.PRIMARY);
            buttons[1] = new CustomButton("Roll Dice", CustomButton.Variant.PRIMARY);
            buttons[1].setAccent(new Color(0x2266CC));
        });
        BufferedImage orange = paint(buttons[0], 220);
        assertTrue(count(orange, INK) > 40, "dark ink on orange: " + count(orange, INK));
        assertEquals(0, count(orange, Color.WHITE), "no white text or icon is left on the orange button");
        assertTrue(count(paint(buttons[1], 220), Color.WHITE) > 40, "white stays on a dark player colour");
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

    private static String text(Component root, String name) {
        Component label = find(root, name);
        assertNotNull(label, "no component named " + name);
        return ((JLabel) label).getText().replaceAll("<[^>]*>", "").replace("&quot;", "\"").strip();
    }

    @Test
    @DisplayName("A course question says why its answer is right; a question the team wrote itself does not")
    void theCardExplainsWhy() throws Exception {
        Question course = CourseQuestions.all().get(2);
        QuestionDialog card = card(course);
        assertNull(find(card, "question.why"), "nothing is given away before answering");
        submit(card, QuestionResult.NO_ANSWER);
        assertTrue(text(card, "question.why").startsWith("Why: In MVC"), text(card, "question.why"));

        QuestionDialog own = card(QUESTION);
        submit(own, 2);
        assertNull(find(own, "question.why"));
    }

    @Test
    @DisplayName("The shark eats the bug on a right answer; the bug gets away on a wrong one")
    void sharksEatBugs() throws Exception {
        QuestionDialog right = card(QUESTION);
        assertNull(find(right, "question.bugHunt"));
        submit(right, 2);
        assertEquals("The shark ate the bug! Your piece moves 2 squares forward.", text(right, "question.movement"));
        assertEquals("The shark ate the bug",
                find(right, "question.bugHunt").getAccessibleContext().getAccessibleName());

        QuestionDialog wrong = card(QUESTION);
        submit(wrong, 1);
        assertEquals("The bug got away. Your piece moves 2 squares backward.", text(wrong, "question.movement"));
        assertEquals("The bug got away",
                find(wrong, "question.bugHunt").getAccessibleContext().getAccessibleName());
    }

    @Test
    @DisplayName("One step is one step, and the No Answer tooltip carries no requirement number")
    void wording() throws Exception {
        QuestionDialog card = card(new Question("T-2", Difficulty.EASY, "Easy one?", 0, "a", "b", "c", "d"));
        assertEquals("1 step at stake", text(card, "question.steps"));
        assertEquals("Answer nothing. This counts as a wrong answer.", card.noAnswerButton().getToolTipText());
    }

    private static void layOut(Component component) {
        component.doLayout();
        if (component instanceof Container container) {
            for (Component child : container.getComponents()) {
                layOut(child);
            }
        }
    }

    @Test
    @DisplayName("The level and the player line up under the card's title")
    void theHeaderIsLeftAligned() throws Exception {
        QuestionDialog card = card(QUESTION);
        int[] x = new int[2];
        SwingUtilities.invokeAndWait(() -> {
            card.setSize(card.getPreferredSize());
            layOut(card);
            x[0] = SwingUtilities.convertPoint(find(card, "question.level"), 0, 0, card).x;
            x[1] = SwingUtilities.convertPoint(find(card, "question.player"), 0, 0, card).x;
        });
        assertEquals(x[1], x[0]);
    }

    @Test
    @DisplayName("The longest course question, answered, still fits the smallest window without scrolling")
    void theAnsweredCardFitsTheSmallestWindow() throws Exception {
        int tallest = 0;
        String which = "";
        for (Question question : CourseQuestions.all()) {
            QuestionDialog card = card(question);
            submit(card, (question.correctIndex() + 1) % 4);
            int height = card.getPreferredSize().height;
            if (height > tallest) {
                tallest = height;
                which = question.id();
            }
            assertTrue(CourseNotes.of(question).isPresent());
        }
        // The smallest window is 1024 x 640; less its title bar and the overlay's margin, about 576 px remain.
        assertTrue(tallest <= 576, which + " needs " + tallest + " px");
    }
}
