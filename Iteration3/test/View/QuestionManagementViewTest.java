package View;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Rectangle;

import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.CourseQuestions;
import Model.QuestionValidator;
import View.components.Animations;

/** T3-04 (#141): the question management screen and form fit the game's window sizes (NFR-23, NFR-24). */
class QuestionManagementViewTest {

    private static final Dimension[] WINDOWS = {new Dimension(1264, 681), new Dimension(1006, 593)};
    private static final String[] CONTROLS = {"questions.add", "questions.edit", "questions.delete",
        "questions.logout", "questions.changePassword", "questions.coverage", "questions.filter.all", "questions.filter.easy", "questions.filter.medium",
        "questions.filter.hard", "questions.table"};

    @Test
    @DisplayName("NFR-23: every control is on screen and none overlaps another, at the normal and the smallest size")
    void everythingFits() throws Exception {
        onEdt(() -> {
            QuestionManagementView view = new QuestionManagementView();
            view.showQuestions(CourseQuestions.all());
            for (Dimension size : WINDOWS) {
                view.setSize(size);
                layOut(view);
                Rectangle screen = new Rectangle(size);
                Rectangle[] boxes = new Rectangle[CONTROLS.length];
                for (int i = 0; i < CONTROLS.length; i++) {
                    Component c = find(view, CONTROLS[i]);
                    assertNotNull(c, CONTROLS[i]);
                    if (c instanceof javax.swing.JTable) {
                        c = SwingUtilities.getAncestorOfClass(JScrollPane.class, c); // the rows scroll inside it
                    }
                    boxes[i] = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), view);
                    assertTrue(boxes[i].width > 0 && screen.contains(boxes[i]), CONTROLS[i] + " " + boxes[i] + " at " + size);
                }
                for (int i = 0; i < boxes.length; i++) {
                    for (int j = i + 1; j < boxes.length; j++) {
                        assertFalse(boxes[i].intersects(boxes[j]), CONTROLS[i] + " overlaps " + CONTROLS[j] + " at " + size);
                    }
                }
            }
        });
    }

    @Test
    @DisplayName("NFR-23: the form fits the window even with a message under every field")
    void theFormWithEveryErrorFits() throws Exception {
        onEdt(() -> {
            QuestionFormDialog form = new QuestionFormDialog(null, d -> { }, () -> { });
            form.showValidation(QuestionValidator.validate("", new String[4], -1, null));
            form.showExplanationError(QuestionValidator.explanationError("x".repeat(301)));   // bonus B3
            int available = WINDOWS[0].height - 24;
            assertTrue(form.getPreferredSize().height <= available,
                    "form " + form.getPreferredSize().height + " px, window has " + available);
        });
    }

    @Test
    @DisplayName("The question box shows three lines without a scroll bar; only a longer text scrolls")
    void theEmptyQuestionBoxHasNoScrollBar() throws Exception {
        onEdt(() -> {
            QuestionFormDialog form = new QuestionFormDialog(null, d -> { }, () -> { });
            form.setSize(form.getPreferredSize());
            layOut(form);
            JTextArea area = (JTextArea) find(form, "form.text");
            JScrollPane scroller = (JScrollPane) SwingUtilities.getAncestorOfClass(JScrollPane.class, area);
            layOut(scroller);
            assertFalse(scroller.getVerticalScrollBar().isVisible(), "an empty box needs no scroll bar");
            form.setQuestionText("word ".repeat(QuestionValidator.MAX_TEXT / 5));
            layOut(scroller);
            assertTrue(scroller.getVerticalScrollBar().isVisible(), "600 characters scroll inside the box");
        });
    }

    private static void layOut(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container sub) {
                layOut(sub);
            }
        }
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container sub) {
                Component found = find(sub, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void onEdt(Runnable r) throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(r);
    }
}
