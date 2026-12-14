package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.awt.Rectangle;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.components.CustomPanel;
import View.components.StyledTextField;

/**
 * The setup screen at the smallest and the standard window (Task 03 layout): the player rows keep their number
 * badge and a readable name hint, and the level cards stay inside their card.
 *
 * <p>The content sizes: 1006x593 is the minimum window (1024x640) on Windows 11, measured on screen; 1010x603 is
 * the same window measured on another computer (review of #176); 1266x723 is Main's default (1280x760).
 * No JFrame is created, so these tests run headless too.
 */
class GameSetupLayoutTest {

    private static final int[][] CONTENT_SIZES = {{1006, 593}, {1010, 603}, {1266, 723}};

    @Test
    @DisplayName("FR-04, FR-08: every shown player row keeps its number badge, whole, at every supported size")
    void everyRowKeepsItsNumberBadge() {
        forEachLayout((view, label) -> {
            for (int i = 0; i < view.playerCount(); i++) {
                Component name = find(view, "setup.name." + i);
                Component badge = rowChild(name, "Badge");
                assertEquals(badge.getPreferredSize().width, badge.getWidth(), "badge " + (i + 1) + " width, " + label);
                assertEquals(new Rectangle(0, 0, badge.getWidth(), badge.getHeight()), visiblePart(badge, view),
                        "badge " + (i + 1) + " fully visible, " + label);
            }
        });
    }

    @Test
    @DisplayName("FR-08: the name hint is never cut off, at every supported size")
    void theNameHintFitsItsField() {
        forEachLayout((view, label) -> {
            for (int i = 0; i < view.playerCount(); i++) {
                StyledTextField name = (StyledTextField) find(view, "setup.name." + i);
                Insets in = name.getInsets();
                FontMetrics fm = name.getFontMetrics(name.getFont());
                int needed = in.left + 1 + fm.stringWidth(GameSetupView.NAME_HINT) + in.right;
                assertTrue(name.getWidth() >= needed,
                        "name field " + (i + 1) + " is " + name.getWidth() + " px, the hint needs " + needed + ", " + label);
            }
        });
    }

    @Test
    @DisplayName("FR-05: the three level cards stay inside their card and are wide enough for their text, at every supported size")
    void theLevelCardsStayInsideTheirCard() {
        forEachLayout((view, label) -> {
            for (String level : new String[] {"easy", "medium", "hard"}) {
                Component card = find(view, "setup.level." + level);
                Container outer = card.getParent();
                while (!(outer instanceof CustomPanel)) {
                    outer = outer.getParent();
                }
                Rectangle r = SwingUtilities.convertRectangle(card.getParent(), card.getBounds(), outer);
                int innerBottom = outer.getHeight() - ((JComponent) outer).getInsets().bottom;
                assertTrue(r.y + r.height <= innerBottom, level + " card ends at " + (r.y + r.height)
                        + ", its card's content ends at " + innerBottom + ", " + label);
                // Its minimum width is where its longest line of text ends plus the selection check.
                assertTrue(card.getWidth() >= card.getMinimumSize().width, level + " card is " + card.getWidth()
                        + " px, its text and check need " + card.getMinimumSize().width + ", " + label);
            }
        });
    }

    // ------------------------------------------------------------------ helpers

    private interface LayoutCheck {
        void check(GameSetupView view, String label);
    }

    private static void forEachLayout(LayoutCheck check) {
        onEdt(() -> {
            for (int[] size : CONTENT_SIZES) {
                for (int players = 2; players <= 4; players++) {
                    GameSetupView view = new GameSetupView();
                    view.setPlayerCount(players);
                    view.setSize(size[0], size[1]);
                    layOutTree(view);
                    check.check(view, size[0] + "x" + size[1] + " with " + players + " players");
                }
            }
        });
    }

    private static void layOutTree(Container c) {
        c.doLayout();
        for (Component child : c.getComponents()) {
            if (child instanceof Container) {
                layOutTree((Container) child);
            }
        }
    }

    /** The sibling of {@code inRow} (in the same row) whose class is named {@code simpleName}. */
    private static Component rowChild(Component inRow, String simpleName) {
        for (Component c : inRow.getParent().getComponents()) {
            if (c.getClass().getSimpleName().equals(simpleName)) {
                return c;
            }
        }
        throw new AssertionError("no " + simpleName + " next to " + inRow.getName());
    }

    /** The part of {@code c} (in its own coordinates) that every parent up to {@code root} leaves on screen. */
    private static Rectangle visiblePart(Component c, Component root) {
        Rectangle seen = new Rectangle(0, 0, c.getWidth(), c.getHeight());
        int dx = 0;
        int dy = 0;
        for (Component p = c; p != root; p = p.getParent()) {
            dx += p.getX();
            dy += p.getY();
            Container parent = p.getParent();
            seen = seen.intersection(new Rectangle(-dx, -dy, parent.getWidth(), parent.getHeight()));
        }
        return seen.isEmpty() ? new Rectangle() : seen;
    }

    private static Component find(Container root, String name) {
        List<Component> all = new ArrayList<>();
        collect(root, all);
        for (Component c : all) {
            if (name.equals(c.getName())) {
                return c;
            }
        }
        throw new AssertionError("no component named " + name);
    }

    private static void collect(Container c, List<Component> out) {
        for (Component child : c.getComponents()) {
            out.add(child);
            if (child instanceof Container) {
                collect((Container) child, out);
            }
        }
    }

    private static void onEdt(Runnable body) {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException) {
                throw (RuntimeException) cause;
            }
            if (cause instanceof Error) {
                throw (Error) cause;
            }
            throw new RuntimeException(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }
}
