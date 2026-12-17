package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import Model.Difficulty;
import Model.Player;
import Model.PlayerColor;
import View.components.Animations;
import View.components.Sfx;

/**
 * B10 with B8: the victory sound plays exactly once each time the results screen is shown, with full motion and
 * with reduced motion (B9), also when the screen is shown again before the winner lands. The sound is muted, so
 * nothing is heard; {@link Sfx#takeRequested()} still records every request.
 */
class VictorySoundTest {

    private boolean wasMuted;

    @BeforeEach
    void mute() {
        wasMuted = Sfx.isMuted();
        Sfx.setMuted(true);
        Animations.instant = false;
        Sfx.takeRequested();
    }

    @AfterEach
    void reset() {
        Sfx.setMuted(wasMuted);
        Animations.instant = false;
        Animations.reducedMotion = false;
    }

    @ParameterizedTest(name = "reduced motion {0}, shown {1} time(s)")
    @CsvSource({"false, 1", "true, 1", "false, 2", "true, 2"})
    @DisplayName("B8, B9, B10: the victory sound plays once per showing of the results")
    void theVictorySoundPlaysOnce(boolean reduced, int shows) throws Exception {
        org.junit.jupiter.api.Assumptions.assumeFalse(java.awt.GraphicsEnvironment.isHeadless(), "needs a window");
        Animations.reducedMotion = reduced;
        GameResultsView[] view = new GameResultsView[1];
        JFrame[] frame = new JFrame[1];
        SwingUtilities.invokeAndWait(() -> {
            view[0] = new GameResultsView();
            view[0].showResults(List.of(new Player("Dana", PlayerColor.YELLOW, 56),
                    new Player("Rakan", PlayerColor.BLUE, 56)), Difficulty.EASY, "00:05:00");
            frame[0] = new JFrame();
            frame[0].setContentPane(view[0]);
            frame[0].setSize(1024, 640);
            frame[0].setVisible(true);
            for (int i = 0; i < shows; i++) {
                view[0].onShow();       // a second showing before the winner lands replaces the first
            }
        });
        try {
            // Wait for the winner's moment (no fixed sleep: a slow runner may fire the timer late), then a little
            // longer so a superseded showing would have had its chance to play too.
            long deadline = System.currentTimeMillis() + 10_000;
            int[] moments = {0};
            while (moments[0] == 0) {
                assertTrue(System.currentTimeMillis() < deadline, "the winner's moment must come");
                Thread.sleep(20);
                SwingUtilities.invokeAndWait(() -> moments[0] = view[0].winnerMoments());
            }
            Thread.sleep(300);
            long victories = Sfx.takeRequested().stream().filter(s -> s == Sfx.Sound.VICTORY).count();
            assertEquals(1, victories, "the victory sound, reduced motion " + reduced + ", shown " + shows);
        } finally {
            SwingUtilities.invokeAndWait(() -> frame[0].dispose());
        }
    }
}
