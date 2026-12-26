package View;

import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.PlayerColor;
import Model.Question;
import Model.QuestionResult;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.ModalOverlay;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import java.awt.Component;
import java.awt.Container;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Stabilization checks that need a real window. The window is off screen and cannot take the focus, and no key or
 * mouse input is sent, so they do not disturb whoever is using the computer.
 */
class LayoutFitTest {

    private final boolean instant = Animations.instant;
    private final boolean reduced = Animations.reducedMotion;
    private JFrame frame;

    @BeforeEach
    void open() throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(() -> {
            frame = new JFrame();
            frame.setFocusableWindowState(false);
            frame.setAutoRequestFocus(false);
            frame.setLocation(-4000, -4000);
        });
    }

    @AfterEach
    void close() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            ModalOverlay.closeAll();
            frame.dispose();
        });
        Animations.instant = instant;
        Animations.reducedMotion = reduced;
    }

    @Test
    void anAnsweredQuestionCardShowsAllOfItself() throws Exception {
        Question q = new Question("q", Difficulty.HARD, "Which layer of MVC keeps the game rules?", 2,
                "View", "Controller", "Model", "Database");
        QuestionDialog[] card = new QuestionDialog[1];
        SwingUtilities.invokeAndWait(() -> {
            frame.setSize(1024, 640);
            frame.setVisible(true);
            card[0] = new QuestionDialog(q, "Dana", i -> new QuestionResult(q, i, true, 3), r -> { });
            ModalOverlay.show(frame.getLayeredPane(), card[0]);
        });
        SwingUtilities.invokeAndWait(() -> card[0].submit(2));
        SwingUtilities.invokeAndWait(() -> { });
        SwingUtilities.invokeAndWait(() -> {
            JViewport view = (JViewport) SwingUtilities.getAncestorOfClass(JViewport.class, card[0]);
            assertEquals(card[0].getHeight(), view.getExtentSize().height, "part of the card is hidden");
        });
    }

    @Test
    void longNamesAreShownWholeInThePlayerListAtTheSmallestWindow() throws Exception {
        String[] names = {"WWWWWWWWWWWW", "אלכסנדרה כהן", "عبد الرحمن م", "Maximiliana"};
        GameModel game = game(names);
        GameBoardView[] view = new GameBoardView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = new GameBoardView();
            view[0].bind(game);
            frame.setContentPane(view[0]);
            view[0].setPreferredSize(new java.awt.Dimension(1006, 593));
            frame.pack();
            frame.setVisible(true);
        });
        SwingUtilities.invokeAndWait(() -> {
            List<JLabel> labels = new ArrayList<>();
            named(view[0], "game.playerName.", labels);
            assertEquals(4, labels.size());
            JLabel turn = (JLabel) find(view[0], "game.turnName");
            assertTrue(turn.getPreferredSize().width <= turn.getWidth(), "turn card cuts the name: needs "
                    + turn.getPreferredSize().width + ", has " + turn.getWidth() + " at " + turn.getFont().getSize() + " pt");
            // Nothing in the left column may run off the bottom of the smallest window.
            JLabel last = (JLabel) find(view[0], "Old start (no effect)");
            java.awt.Rectangle at = SwingUtilities.convertRectangle(last.getParent(), last.getBounds(), view[0]);
            java.awt.Container card = last.getParent().getParent().getParent();
            int bottom = SwingUtilities.convertRectangle(card.getParent(), card.getBounds(), view[0]).y
                    + card.getHeight();
            assertTrue(at.height > 0 && bottom <= view[0].getHeight() - 4,
                    "the legend runs off the screen: ends at " + bottom + " of " + view[0].getHeight());
            for (JLabel label : labels) {
                assertTrue(label.getPreferredSize().width <= label.getWidth(), "cut short: " + label.getText()
                        + " needs " + label.getPreferredSize().width + " px, has " + label.getWidth());
            }
        });
    }

    @Test
    void theBoardTimerStopsWhenTheBoardIsHiddenOrHasNothingToMove() throws Exception {
        Animations.instant = false;
        Animations.reducedMotion = false;
        BoardComponent board = new BoardComponent();
        SwingUtilities.invokeAndWait(() -> {
            board.setGame(game(new String[] {"Dana", "Noa"}));
            board.setInteractive(true);
            frame.setContentPane(board);
            frame.setSize(700, 700);
            frame.setVisible(true);
        });
        Field field = BoardComponent.class.getDeclaredField("pulse");
        field.setAccessible(true);
        Timer pulse = (Timer) field.get(board);
        SwingUtilities.invokeAndWait(() -> assertTrue(pulse.isRunning(), "the legal-move glow moves"));
        SwingUtilities.invokeAndWait(() -> board.setVisible(false));
        SwingUtilities.invokeAndWait(() -> assertFalse(pulse.isRunning(), "hidden"));
        SwingUtilities.invokeAndWait(() -> board.setVisible(true));
        SwingUtilities.invokeAndWait(() -> assertTrue(pulse.isRunning(), "shown again"));
        SwingUtilities.invokeAndWait(() -> {
            Animations.reducedMotion = true;
            board.setInteractive(true);
            assertFalse(pulse.isRunning(), "reduced motion: the glow stands still");
            board.showBanner("Captured!", java.awt.Color.RED);
            assertTrue(pulse.isRunning(), "a banner still has to be taken down");
        });
        Thread.sleep(2700);
        SwingUtilities.invokeAndWait(() -> assertFalse(pulse.isRunning(), "the banner has gone"));
    }

    @Test
    void everyPackedPictureLoads() throws Exception {
        java.nio.file.Path folder = java.nio.file.Path.of("res", "images");
        try (java.util.stream.Stream<java.nio.file.Path> files = java.nio.file.Files.list(folder)) {
            for (java.nio.file.Path file : files.toList()) {
                String name = file.getFileName().toString().replaceFirst("\\.[a-z]+$", "");
                org.junit.jupiter.api.Assertions.assertNotNull(View.components.Assets.image(name), name);
            }
        }
    }

    private static GameModel game(String[] names) {
        PlayerColor[] colors = {PlayerColor.RED, PlayerColor.GREEN, PlayerColor.YELLOW, PlayerColor.BLUE};
        List<GameSettings.PlayerSetup> players = new ArrayList<>();
        for (int i = 0; i < names.length; i++) {
            players.add(new GameSettings.PlayerSetup(names[i], colors[i]));
        }
        return new GameModel(new GameSettings(Difficulty.HARD, players), new Random(3));
    }

    /** The component with this name, or the label with this text. */
    private static Component find(Container parent, String wanted) {
        for (Component c : parent.getComponents()) {
            if (wanted.equals(c.getName()) || c instanceof JLabel l && wanted.equals(l.getText())) {
                return c;
            }
            if (c instanceof Container child) {
                Component found = find(child, wanted);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void named(Container parent, String prefix, List<JLabel> found) {
        for (Component c : parent.getComponents()) {
            if (c instanceof JLabel label && c.getName() != null && c.getName().startsWith(prefix)) {
                found.add(label);
            } else if (c instanceof JComponent child) {
                named(child, prefix, found);
            }
        }
    }
}
