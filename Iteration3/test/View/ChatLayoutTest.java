package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;
import java.util.List;
import java.util.Random;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.PlayerColor;

/**
 * Bonus B11, rule R8: at the smallest window the chat row is wholly visible and the piece chat keeps room for
 * its bubbles (the lesson of the #176 review: a new control below the fold cannot be found).
 */
class ChatLayoutTest {

    /** The board screen's size inside the minimum window (1024 x 640). */
    private static final int MIN_W = 1010;
    private static final int MIN_H = 603;

    private static GameBoardView screen(Difficulty level) {
        GameModel game = new GameModel(new GameSettings(level, List.of(
                new GameSettings.PlayerSetup("Ann", PlayerColor.RED), new GameSettings.PlayerSetup("Ben", PlayerColor.GREEN),
                new GameSettings.PlayerSetup("Cat", PlayerColor.YELLOW), new GameSettings.PlayerSetup("Dan", PlayerColor.BLUE))),
                new Random(2026));
        GameBoardView view = new GameBoardView();
        view.bind(game);
        view.setSize(MIN_W, MIN_H);
        layoutAll(view);
        return view;
    }

    @Test
    @DisplayName("B11 R8: at the minimum window the whole chat row shows, and the piece chat keeps 60 px")
    void theRowIsWhollyVisibleAtTheMinimumWindow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (Difficulty level : new Difficulty[] {Difficulty.EASY, Difficulty.HARD}) {
                GameBoardView view = screen(level);
                JComponent bar = (JComponent) find(view, "chat.bar");
                assertNotNull(bar, "the chat row is on the board screen");
                Rectangle visible = bar.getVisibleRect();
                assertEquals(bar.getWidth(), visible.width, level + ": row cut at the side");
                assertEquals(bar.getHeight(), visible.height, level + ": row cut at the bottom");
                assertTrue(bar.getHeight() > 0, level + ": the row has no height");
                assertTrue(find(view, "chat.field").getWidth() >= 120, level + ": the field is too narrow");
                assertTrue(find(view, "game.chat").getHeight() >= 60,
                        level + ": the piece chat keeps only " + find(view, "game.chat").getHeight() + " px");
            }
        });
    }

    @Test
    @DisplayName("B11: at the minimum window the sender pawn, the emoji and the send buttons are full size and visible")
    void theRowsButtonsAreFullSizeAtTheMinimumWindow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameBoardView view = screen(Difficulty.HARD);
            for (String name : new String[] {"chat.sender", "chat.emoji", "chat.send"}) {
                JComponent button = (JComponent) find(view, name);
                assertNotNull(button, name);
                assertTrue(button.getWidth() >= 30 && button.getHeight() >= 30,
                        name + " is only " + button.getWidth() + " x " + button.getHeight() + " px");
                assertEquals(button.getWidth(), button.getVisibleRect().width, name + " is cut at the side");
                assertEquals(button.getHeight(), button.getVisibleRect().height, name + " is cut at the bottom");
            }
        });
    }

    @Test
    @DisplayName("B11 R8: in a real window at the minimum size, a three-line status never pushes the row off")
    void theRowStaysWholeWhenTheStatusWrapsToThreeLines() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: the HTML status grows only in a window");
        SwingUtilities.invokeAndWait(() -> {
            for (Difficulty level : new Difficulty[] {Difficulty.EASY, Difficulty.HARD}) {
                GameBoardView view = screen(level);
                JFrame frame = new JFrame();
                frame.setUndecorated(true);
                frame.setContentPane(view);
                frame.setSize(MIN_W, MIN_H);
                frame.setVisible(true);
                try {
                    // The longest status of a turn (GameController, a 6 with a piece at home): three lines here.
                    view.setStatus("Ann: you rolled a 6. Click a glowing piece: bring one out, or move one on the board.",
                            GameBoardView.StatusKind.INFO);
                    frame.validate();
                    JComponent bar = (JComponent) find(view, "chat.bar");
                    Rectangle visible = bar.getVisibleRect();
                    assertEquals(bar.getHeight(), visible.height, level + ": only " + visible.height + " of the row's "
                            + bar.getHeight() + " px show");
                    assertEquals(bar.getWidth(), visible.width, level + ": row cut at the side");
                } finally {
                    frame.dispose();
                }
            }
        });
    }

    @Test
    @DisplayName("RC2: a very wide 12-letter name and the longest status still leave the chat row whole")
    void theRowStaysWholeWithAWideName() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: the HTML status grows only in a window");
        SwingUtilities.invokeAndWait(() -> {
            for (Difficulty level : new Difficulty[] {Difficulty.EASY, Difficulty.HARD}) {
                GameBoardView view = screen(level);
                JFrame frame = new JFrame();
                frame.setUndecorated(true);
                frame.setContentPane(view);
                frame.setSize(MIN_W, MIN_H);
                frame.setVisible(true);
                try {
                    view.setStatus("WWWWWWWWWWWW: you rolled a 6. Click a glowing piece: bring one out, or move one "
                            + "on the board.", GameBoardView.StatusKind.INFO);
                    frame.validate();
                    JComponent bar = (JComponent) find(view, "chat.bar");
                    assertEquals(bar.getHeight(), bar.getVisibleRect().height, level + ": only "
                            + bar.getVisibleRect().height + " of the row's " + bar.getHeight() + " px show");
                } finally {
                    frame.dispose();
                }
            }
        });
    }

    @Test
    @DisplayName("B11: the reaction layer lies exactly over the board")
    void theLayerCoversTheBoard() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            GameBoardView view = screen(Difficulty.EASY);
            Component layer = find(view, "game.reactions");
            assertNotNull(layer);
            assertEquals(view.board().getBounds(), layer.getBounds());
            assertEquals(view.board().getParent(), layer.getParent());
            assertTrue(view.board().getWidth() > 300, "the board still takes the middle of the screen");
        });
    }

    private static void layoutAll(Container container) {
        container.doLayout();
        for (Component child : container.getComponents()) {
            if (child instanceof Container nested) {
                layoutAll(nested);
            }
        }
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container k) {
                Component hit = find(k, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }
}
