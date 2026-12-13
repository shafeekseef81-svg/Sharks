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
