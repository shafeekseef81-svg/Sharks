package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Player;
import Model.PlayerColor;
import View.components.Animations;

/** Bonus B10 (Tabletop Reef): the victory sequence on the results screen. */
class VictorySequenceTest {

    @AfterEach
    void reset() {
        Animations.instant = false;
    }

    @Test
    @DisplayName("B10: the podium rises from third place to first, and each pawn lands after its column")
    void thePodiumRisesFromThirdToFirst() {
        double t = 0.2;
        assertTrue(GameResultsView.Podium.rise(2, t) > GameResultsView.Podium.rise(1, t), "third before second");
        assertTrue(GameResultsView.Podium.rise(1, t) > GameResultsView.Podium.rise(0, t), "second before the winner");
        for (int rank = 0; rank < 3; rank++) {
            assertEquals(0.0, GameResultsView.Podium.rise(rank, 0.0), 1e-9);
            assertEquals(1.0, GameResultsView.Podium.rise(rank, 1.0), 1e-9, "every column ends at full height");
            assertEquals(1.0, GameResultsView.Podium.landing(rank, 1.0), 1e-9);
            for (double s = 0; s <= 1.0; s += 0.01) {
                if (GameResultsView.Podium.landing(rank, s) > 0) {
                    assertTrue(GameResultsView.Podium.rise(rank, s) > 0.9, "a pawn lands on a risen column");
                }
            }
        }
        assertEquals(0.0, GameResultsView.Podium.crown(GameResultsView.Podium.WINNER_LANDS - 0.05), 1e-9,
                "the crown comes after the winner has landed");
        assertEquals(1.0, GameResultsView.Podium.spotlight(1.0), 1e-9);
        assertEquals(1.0, GameResultsView.Podium.crown(1.0), 1e-9);
    }

    @Test
    @DisplayName("B10: in instant mode the results show the final podium at once")
    void instantModeShowsTheFinalPodium() throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(() -> {
            GameResultsView view = results();
            view.onShow();
            assertEquals(1.0, view.sequenceProgress(), 1e-9);
        });
    }

    @Test
    @DisplayName("B10: a real sequence ends on the full podium within two seconds and paints every frame")
    void aRealSequenceEndsOnTime() throws Exception {
        GameResultsView[] view = new GameResultsView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = results();
            view[0].setSize(1264, 681);
            view[0].doLayout();
            view[0].onShow();
        });
        long start = System.nanoTime();
        double[] progress = {0};
        while (progress[0] < 1.0) {
            assertTrue(System.nanoTime() - start < 2_500_000_000L, "the sequence must end within its time");
            SwingUtilities.invokeAndWait(() -> {
                progress[0] = view[0].sequenceProgress();
                paint(view[0]);
            });
            Thread.sleep(20);
        }
    }

    @Test
    @DisplayName("B10 (review of #177): the winner's moment (confetti, and B8's victory sound) happens exactly once "
            + "per showing, in instant mode and in a real window, also when the screen is shown again early")
    void theWinnersMomentHappensOncePerShowing() throws Exception {
        Animations.instant = true;
        GameResultsView[] view = new GameResultsView[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = results();
            view[0].onShow();
            assertEquals(1, view[0].winnerMoments(), "instant mode: at once, once");
        });
        Animations.instant = false;
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(), "needs a window");
        javax.swing.JFrame[] frame = new javax.swing.JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = results();
            frame[0] = new javax.swing.JFrame();
            frame[0].setContentPane(view[0]);
            frame[0].setSize(1024, 640);
            frame[0].setVisible(true);
            view[0].onShow();
            view[0].onShow();       // shown again before the winner landed: only this showing counts
        });
        try {
            // Wait for the moment (no fixed sleep: a slow CI runner may fire the timer late), then a little longer
            // so the superseded first showing would have had its chance to count too.
            long deadline = System.currentTimeMillis() + 10_000;
            int[] moments = {0};
            while (moments[0] == 0) {
                assertTrue(System.currentTimeMillis() < deadline, "the winner's moment must come");
                Thread.sleep(20);
                SwingUtilities.invokeAndWait(() -> moments[0] = view[0].winnerMoments());
            }
            Thread.sleep(300);
            SwingUtilities.invokeAndWait(() -> assertEquals(1, view[0].winnerMoments(), "real window: once"));
        } finally {
            SwingUtilities.invokeAndWait(() -> frame[0].dispose());
        }
    }

    /** Rows painted above the podium in the probe image; anything opaque there would be cut off on screen. */
    private static final int ABOVE = 160;

    @Test
    @DisplayName("B10 (review of #177): no frame paints the falling pawns or the crown above the podium, at the "
            + "standard size, at 1264x681 and at the minimum window")
    void noFrameIsCutAtTheTop() throws Exception {
        // 312 px: the podium's preferred height (1280x760); 291 px at 1264x681; 250 px at the minimum (1024x640).
        for (int height : new int[] {312, 291, 250}) {
            for (int step = 0; step <= 100; step++) {
                double t = step / 100.0;
                BufferedImage image = paintPodium(height, t);
                int top = topmostOpaqueRow(image, 0, image.getWidth());
                assertTrue(top >= ABOVE, "at t = " + t + " and " + height + " px, something is painted "
                        + (ABOVE - top) + " px above the podium");
            }
        }
    }

    @Test
    @DisplayName("B10 (review of #177): at the end the crown is on the winner, inside the podium, at every size")
    void theCrownIsSeenAtTheEnd() throws Exception {
        for (int height : new int[] {312, 291, 250}) {
            BufferedImage image = paintPodium(height, 1.0);
            // The winner stands in the middle column; the crown is the highest thing there, near the top edge.
            int top = topmostOpaqueRow(image, 660 / 2 - 40, 660 / 2 + 40) - ABOVE;
            assertTrue(top >= 0 && top <= height * 0.10, "the crown's top is " + top + " px down at " + height + " px");
        }
    }

    /** Paints one frame of the podium, {@code height} px tall, onto a canvas with {@link #ABOVE} spare rows on top. */
    private static BufferedImage paintPodium(int height, double t) throws Exception {
        BufferedImage image = new BufferedImage(660, height + ABOVE, BufferedImage.TYPE_INT_ARGB);
        SwingUtilities.invokeAndWait(() -> {
            GameResultsView.Podium podium = new GameResultsView.Podium();
            podium.setRanking(List.of(new Player("Dana", PlayerColor.YELLOW, 56),
                    new Player("Rakan", PlayerColor.BLUE, 56), new Player("Shafeek", PlayerColor.GREEN, 56)));
            podium.setSize(660, height);
            podium.showFrame(t);
            Graphics2D g = image.createGraphics();
            g.translate(0, ABOVE);              // no clip: the probe sees what Swing would cut off
            podium.paintComponent(g);
            g.dispose();
        });
        return image;
    }

    /** The first row with a clearly visible pixel (alpha over 64) between columns {@code from} and {@code to}. */
    private static int topmostOpaqueRow(BufferedImage image, int from, int to) {
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = from; x < to; x++) {
                if ((image.getRGB(x, y) >>> 24) > 64) {
                    return y;
                }
            }
        }
        return image.getHeight();
    }

    private static GameResultsView results() {
        GameResultsView view = new GameResultsView();
        view.showResults(List.of(new Player("Dana", PlayerColor.YELLOW, 56), new Player("Rakan", PlayerColor.BLUE, 56),
                new Player("Shafeek", PlayerColor.GREEN, 56), new Player("Mohamed", PlayerColor.RED, 56)),
                Difficulty.MEDIUM, "00:12:30");
        return view;
    }

    private static void paint(GameResultsView view) {
        BufferedImage image = new BufferedImage(1264, 681, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLACK);
        g.fillRect(0, 0, 1264, 681);
        view.paint(g);
        g.dispose();
    }
}
