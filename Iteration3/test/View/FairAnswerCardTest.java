package View;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Question;
import Model.QuestionResult;
import View.components.CustomButton;

/**
 * Bonus B4, fair answer cards: the card shows the four answers in a random order, so the position of the correct
 * answer gives nothing away, and A-D or 1-4 answer from the keyboard. The stored question and the index the Model
 * judges never change. Owner: Mohamed Zereny.
 */
class FairAnswerCardTest {

    /** The correct answer is stored at C, as in the measured bank where D was almost never correct. */
    private final Question question = new Question("Q-T", Difficulty.MEDIUM, "Which one?", 2,
            "alpha", "beta", "gamma", "delta");

    /** The 24 orders of the four stored answers. */
    static List<int[]> permutations() {
        List<int[]> all = new ArrayList<>();
        for (int a = 0; a < 4; a++) {
            for (int b = 0; b < 4; b++) {
                for (int c = 0; c < 4; c++) {
                    int d = 6 - a - b - c;
                    if (a != b && a != c && b != c && d >= 0 && d < 4 && d != a && d != b && d != c) {
                        all.add(new int[] {a, b, c, d});
                    }
                }
            }
        }
        return all;
    }

    private record Card(QuestionDialog dialog, List<Integer> judged, List<QuestionResult> continued) {
    }

    private Card card(int[] order) throws Exception {
        List<Integer> judged = new ArrayList<>();
        List<QuestionResult> continued = new ArrayList<>();
        QuestionDialog[] holder = new QuestionDialog[1];
        onEdt(() -> holder[0] = new QuestionDialog(question, "Mohamed", i -> {
            judged.add(i);
            boolean ok = question.isCorrect(i);
            return new QuestionResult(question, i, ok, ok ? question.steps() : -question.steps());
        }, continued::add, order));
        return new Card(holder[0], judged, continued);
    }

    private static List<CustomButton> shown(QuestionDialog dialog) {
        Container grid = (Container) find(dialog, "question.answers");
        assertNotNull(grid, "the answers grid");
        List<CustomButton> buttons = new ArrayList<>();
        for (Component c : grid.getComponents()) {
            buttons.add((CustomButton) c);
        }
        return buttons;
    }

    private static Action keyAction(QuestionDialog dialog, int keyCode) {
        Object key = dialog.getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT)
                .get(KeyStroke.getKeyStroke(keyCode, 0));
        return key == null ? null : dialog.getActionMap().get(key);
    }

    @Test
    @DisplayName("B4: there are exactly 24 orders of four answers")
    void twentyFourOrders() {
        Set<String> distinct = new HashSet<>();
        permutations().forEach(p -> distinct.add(java.util.Arrays.toString(p)));
        assertEquals(24, distinct.size());
    }

    @Test
    @DisplayName("B4: for each of the 24 orders, position p shows letter p and stored answer order[p], and a click "
            + "judges the stored index")
    void everyOrderShowsAndJudgesTheStoredAnswer() throws Exception {
        for (int[] order : permutations()) {
            for (int p = 0; p < 4; p++) {
                Card c = card(order);
                int position = p;
                onEdt(() -> {
                    List<CustomButton> buttons = shown(c.dialog());
                    assertArrayEquals(order, c.dialog().displayOrder());
                    for (int i = 0; i < 4; i++) {
                        assertEquals((char) ('A' + i) + ".  " + question.answer(order[i]), buttons.get(i).getText());
                        assertEquals(QuestionDialog.ANSWER_NAME + order[i], buttons.get(i).getName(),
                                "the button keeps its stored-answer name");
                        assertTrue(c.dialog().answerButton(order[i]) == buttons.get(i));
                    }
                    buttons.get(position).doClick();
                });
                String at = java.util.Arrays.toString(order) + " position " + p;
                assertEquals(List.of(order[p]), c.judged(), at);
                assertEquals(order[p] == question.correctIndex(),
                        c.dialog().result().correct(), at);
            }
        }
    }

    @Test
    @DisplayName("B4: for each of the 24 orders, A-D and 1-4 answer the option shown at that position")
    void everyOrderAnswersFromTheKeyboard() throws Exception {
        int[][] keys = {{KeyEvent.VK_A, KeyEvent.VK_1}, {KeyEvent.VK_B, KeyEvent.VK_2},
                {KeyEvent.VK_C, KeyEvent.VK_3}, {KeyEvent.VK_D, KeyEvent.VK_4}};
        for (int[] order : permutations()) {
            for (int p = 0; p < 4; p++) {
                for (int key : keys[p]) {
                    Card c = card(order);
                    onEdt(() -> keyAction(c.dialog(), key).actionPerformed(
                            new ActionEvent(c.dialog(), ActionEvent.ACTION_PERFORMED, "")));
                    assertEquals(List.of(order[p]), c.judged(),
                            java.util.Arrays.toString(order) + " key " + KeyEvent.getKeyText(key));
                }
            }
        }
    }

    @Test
    @DisplayName("B4: keys after the answer are ignored, so a question is never judged twice")
    void keysCannotAnswerTwice() throws Exception {
        Card c = card(new int[] {3, 2, 1, 0});
        onEdt(() -> {
            ActionEvent e = new ActionEvent(c.dialog(), ActionEvent.ACTION_PERFORMED, "");
            keyAction(c.dialog(), KeyEvent.VK_B).actionPerformed(e);
            keyAction(c.dialog(), KeyEvent.VK_A).actionPerformed(e);
            keyAction(c.dialog(), KeyEvent.VK_4).actionPerformed(e);
            shown(c.dialog()).get(3).doClick();
        });
        assertEquals(List.of(2), c.judged(), "only the first answer counts");
        assertTrue(c.dialog().result().correct());
    }

    @Test
    @DisplayName("B4: the keys work only while focus is inside the card, never for the whole window or other dialogs")
    void keysAreScopedToTheCard() throws Exception {
        Card c = card(new int[] {0, 1, 2, 3});
        onEdt(() -> {
            for (int key : new int[] {KeyEvent.VK_A, KeyEvent.VK_D, KeyEvent.VK_1, KeyEvent.VK_4}) {
                KeyStroke stroke = KeyStroke.getKeyStroke(key, 0);
                assertNotNull(c.dialog().getInputMap(JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).get(stroke));
                assertNull(c.dialog().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(stroke),
                        "a window-wide key would reach other dialogs");
            }
            assertNull(keyAction(c.dialog(), KeyEvent.VK_E), "only A-D and 1-4");
            assertNull(keyAction(c.dialog(), KeyEvent.VK_ENTER), "Enter still answers nothing (D3)");
        });
    }

    @Test
    @DisplayName("B4: the correct-answer feedback names the stored correct answer, whatever its position")
    void feedbackNamesTheCorrectAnswer() throws Exception {
        Card c = card(new int[] {2, 0, 3, 1});
        onEdt(() -> shown(c.dialog()).get(1).doClick());       // "alpha": wrong
        assertEquals(List.of(0), c.judged());
        assertTrue(((javax.swing.JLabel) find(c.dialog(), "question.correctAnswer")).getText().contains("gamma"));
    }

    @Test
    @DisplayName("B4: the random order reaches all 24 orders, and the correct answer every position about equally")
    void theRandomOrderIsFair() {
        Set<String> seen = new HashSet<>();
        int[] correctAt = new int[4];
        Random random = new Random(20261211);
        int cards = 2400;
        for (int i = 0; i < cards; i++) {
            int[] order = QuestionDialog.randomOrder(random);
            seen.add(java.util.Arrays.toString(order));
            for (int p = 0; p < 4; p++) {
                if (order[p] == question.correctIndex()) {
                    correctAt[p]++;
                }
            }
        }
        assertEquals(24, seen.size(), "every order can come up");
        for (int p = 0; p < 4; p++) {
            assertTrue(correctAt[p] > 500 && correctAt[p] < 700,
                    "position " + (char) ('A' + p) + " held the correct answer " + correctAt[p] + " of " + cards);
        }
    }

    @Test
    @DisplayName("B4: an order that is not a permutation of 0-3 is refused")
    void badOrdersAreRefused() {
        for (int[] bad : new int[][] {{0, 1, 2}, {0, 1, 2, 2}, {0, 1, 2, 4}, null}) {
            assertThrows(RuntimeException.class, () -> {
                try {
                    card(bad);
                } catch (Exception e) {
                    throw e instanceof RuntimeException r ? r : new RuntimeException(e);
                }
            });
        }
    }

    private static void onEdt(Runnable action) throws Exception {
        try {
            SwingUtilities.invokeAndWait(action);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof RuntimeException r) {
                throw r;
            }
            if (e.getCause() instanceof Error err) {
                throw err;
            }
            throw e;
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
}
