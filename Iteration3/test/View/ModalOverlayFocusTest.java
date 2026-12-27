package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.awt.Component;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.lang.reflect.InvocationTargetException;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

import javax.swing.JButton;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.components.ModalOverlay;

/**
 * A card that closes over another card gives the keyboard focus back (WCAG 2.4.3). The focus only exists in a
 * window the system has focused, so these tests show one and are skipped where that is not possible.
 *
 * <p>Owner: Mohamed Zereny.
 */
class ModalOverlayFocusTest {

    private JFrame frame;
    private final JButton first = new JButton("first");
    private final JButton second = new JButton("second");
    private ModalOverlay below;

    @BeforeEach
    void openACard() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: a JFrame");
        onEdt(() -> {
            frame = new JFrame();
            frame.setSize(600, 400);
            frame.setVisible(true);
            frame.toFront();
            JPanel card = new JPanel();
            card.add(first);
            card.add(second);
            below = ModalOverlay.show(frame.getLayeredPane(), card);
        });
        assumeTrue(focusReaches(first), "the system did not give the window the keyboard focus");
    }

    @AfterEach
    void close() throws Exception {
        if (frame != null) {
            onEdt(() -> {
                ModalOverlay.closeAll();
                frame.dispose();
            });
        }
    }

    private ModalOverlay stack(JButton button) throws Exception {
        AtomicReference<ModalOverlay> top = new AtomicReference<>();
        onEdt(() -> {
            JPanel card = new JPanel();
            card.add(button);
            top.set(ModalOverlay.show(frame.getLayeredPane(), card));
        });
        assertTrue(focusReaches(button), "the new card takes the focus");
        return top.get();
    }

    @Test
    @DisplayName("closing the top card returns the focus to the control that opened it")
    void focusReturnsToTheOpener() throws Exception {
        onEdt(() -> second.requestFocusInWindow());
        assertTrue(focusReaches(second));
        ModalOverlay top = stack(new JButton("top"));
        onEdt(top::close);
        assertTrue(focusReaches(second), "focus is on " + owner());
    }

    @Test
    @DisplayName("if that control can no longer take the focus, the card's first control gets it")
    void fallsBackToTheCardsDefault() throws Exception {
        onEdt(() -> second.requestFocusInWindow());
        assertTrue(focusReaches(second));
        ModalOverlay top = stack(new JButton("top"));
        onEdt(() -> {
            second.setEnabled(false);
            top.close();
        });
        assertTrue(focusReaches(first), "focus is on " + owner());
    }

    @Test
    @DisplayName("closing a card that is not on top leaves the focus where it is")
    void closingALowerCardKeepsTheFocus() throws Exception {
        JButton button = new JButton("top");
        stack(button);
        onEdt(below::close);
        assertTrue(focusReaches(button));
        assertEquals(1, ModalOverlay.openCount());
    }

    @Test
    @DisplayName("RC2: after No Answer the keyboard focus is on Continue, not lost with the hidden button")
    void noAnswerLeavesTheFocusOnContinue() throws Exception {
        AtomicReference<QuestionDialog> card = new AtomicReference<>();
        onEdt(() -> {
            Model.Question question = new Model.Question("Q-T", Model.Difficulty.EASY, "Which one?", 0,
                    "a", "b", "c", "d");
            card.set(new QuestionDialog(question, "Ann",
                    index -> new Model.QuestionResult(question, index, false, -1), result -> { }));
            ModalOverlay.closeAll();                        // as in the game: the card lies over the board
            frame.getContentPane().add(new JButton("behind"));
            frame.validate();
            ModalOverlay.show(frame.getLayeredPane(), card.get());
        });
        onEdt(() -> { });                                   // the card takes its default focus first
        Thread.sleep(300);
        onEdt(() -> card.get().noAnswerButton().requestFocusInWindow());
        assertTrue(focusReaches(card.get().noAnswerButton()));
        onEdt(() -> card.get().noAnswerButton().doClick());
        assertTrue(focusReaches(card.get().continueButton()), "focus is on " + owner());
    }

    private static Component owner() {
        return KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
    }

    /** Waits for the focus to arrive: it moves through the system's event queue. */
    private static boolean focusReaches(Component wanted) throws Exception {
        long end = System.currentTimeMillis() + 2000;
        while (System.currentTimeMillis() < end) {
            if (call(ModalOverlayFocusTest::owner) == wanted) {
                return true;
            }
            Thread.sleep(20);
        }
        return false;
    }

    private static <T> T call(Supplier<T> body) throws Exception {
        AtomicReference<T> out = new AtomicReference<>();
        onEdt(() -> out.set(body.get()));
        return out.get();
    }

    private static void onEdt(Runnable body) throws Exception {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }
}
