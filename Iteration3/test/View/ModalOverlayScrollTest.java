package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Question;
import View.components.Animations;
import View.components.CustomButton;
import View.components.ModalOverlay;

/**
 * T3-06 (#143, NFR-11, NFR-23): a card taller than the window scrolls instead of being cut off, so a question
 * with long administrator-entered text stays readable and every answer stays reachable at 1280x720.
 */
class ModalOverlayScrollTest {

    /** The content area of a 1280x720 window on Windows (the frame's insets taken off). */
    private static final Dimension WINDOW = new Dimension(1264, 681);

    @AfterEach
    void closeOverlays() throws Exception {
        onEdt(ModalOverlay::closeAll);
    }

    @Test
    @DisplayName("A card that fits is shown whole at its own size, centred, with no scroll bar")
    void aShortCardIsNotScrolled() throws Exception {
        onEdt(() -> {
            JPanel card = fixedCard(500, 300);
            ModalOverlay overlay = ModalOverlay.show(host(), card);
            layOut(overlay);
            JScrollPane scroller = scrollerOf(card);
            assertEquals(new Dimension(500, 300), card.getSize(), "the card keeps its preferred size");
            assertFalse(scroller.getVerticalScrollBar().isVisible(), "no scroll bar on a card that fits");
            Rectangle r = scroller.getBounds();
            assertEquals((WINDOW.width - r.width) / 2, r.x, "centred across");
            assertEquals((WINDOW.height - r.height) / 2, r.y, "centred down");
        });
    }

    @Test
    @DisplayName("A card taller than the window keeps its full height inside a scroll pane that fits the window")
    void aTallCardScrolls() throws Exception {
        onEdt(() -> {
            JPanel card = fixedCard(500, 1500);
            ModalOverlay overlay = ModalOverlay.show(host(), card);
            layOut(overlay);
            JScrollPane scroller = scrollerOf(card);
            assertEquals(1500, card.getHeight(), "the card is not squeezed: its bottom is scrolled to, not cut off");
            assertTrue(scroller.getVerticalScrollBar().isVisible(), "a scroll bar shows that there is more");
            Rectangle r = scroller.getBounds();
            assertTrue(r.y >= 0 && r.y + r.height <= WINDOW.height, "the scroll pane fits the window: " + r);
            assertTrue(scroller.getViewport().getWidth() >= 500, "the scroll bar does not cover the card's text");
        });
    }

    @Test
    @DisplayName("NFR-23: a 600-character question on the card at 1280x720 - every answer can be scrolled to and "
            + "shows in full; moving the keyboard focus to it scrolls it into view")
    void aLongQuestionKeepsEveryAnswerReachable() throws Exception {
        String text = ("When an administrator types a very long question about software maintenance, reviews and "
                + "testing, the whole question must still be readable. ").repeat(5);
        assertTrue(text.length() >= 600, "the text is at least 600 characters: " + text.length());
        Question q = new Question("Q-LONG", Difficulty.MEDIUM, text,
                List.of("Corrective", "Adaptive", "Perfective", "Preventive"), 0);
        onEdt(() -> {
            QuestionDialog card = new QuestionDialog(q, "Rakan", i -> null, r -> { });
            ModalOverlay overlay = ModalOverlay.show(host(), card);
            layOut(overlay);
            JScrollPane scroller = scrollerOf(card);
            for (int i = 0; i < Question.ANSWER_COUNT; i++) {
                CustomButton answer = card.answerButton(i);
                Rectangle inCard = SwingUtilities.convertRectangle(answer.getParent(), answer.getBounds(), card);
                card.scrollRectToVisible(inCard);
                layOut(scroller);
                Rectangle shown = scroller.getViewport().getViewRect();
                assertTrue(shown.contains(inCard), "answer " + (i + 1) + " " + inCard + " not fully in " + shown);
            }
            // The keyboard path: scrolled back to the top, focusing the last answer brings it into view.
            scroller.getViewport().setViewPosition(new java.awt.Point(0, 0));
            CustomButton last = card.answerButton(Question.ANSWER_COUNT - 1);
            ModalOverlay.revealFocused(last);
            layOut(scroller);
            Rectangle lastInCard = SwingUtilities.convertRectangle(last.getParent(), last.getBounds(), card);
            assertTrue(scroller.getViewport().getViewRect().contains(lastInCard),
                    "focusing the last answer scrolls it into view");
        });
    }

    /** A window of the minimum game size with an empty layered pane, laid out without being shown. */
    private static JLayeredPane host() {
        JFrame frame = new JFrame();
        JLayeredPane layers = frame.getLayeredPane();
        layers.setSize(WINDOW);
        return layers;
    }

    private static JPanel fixedCard(int w, int h) {
        JPanel card = new JPanel();
        card.setPreferredSize(new Dimension(w, h));
        return card;
    }

    private static JScrollPane scrollerOf(Component card) {
        return (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, card);
    }

    private static void layOut(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container sub) {
                layOut(sub);
            }
        }
    }

    private static void onEdt(Runnable r) throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(r);
    }
}
