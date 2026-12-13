package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Cell;
import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.Piece;
import Model.PlayerColor;

/** Bonus B6 (Tabletop Reef): squash and stretch, and dust rings where pieces touch down. */
class BoardMotionTest {

    @AfterEach
    void instantOff() {
        Animations.instant = false;
    }

    @Test
    @DisplayName("B6: a piece is flattened when it touches the board and a little longer at the top of a hop")
    void squashAndStretchOverAHop() {
        assertTrue(BoardComponent.deform(0) > 0.1, "flattened at take-off");
        assertTrue(BoardComponent.deform(1) > 0.1, "flattened at touch-down");
        assertTrue(BoardComponent.deform(0.5) < 0, "stretched in the air");
        assertTrue(Math.abs(BoardComponent.deform(0.5)) < 0.1, "the stretch stays subtle");
    }

    @Test
    @DisplayName("B6, NFR-04: a real move leaves dust rings that fade on their own, and keeps its time budget")
    void aMoveLeavesDustThatFades() throws Exception {
        Animations.instant = false;
        BoardComponent[] board = new BoardComponent[1];
        Piece[] piece = new Piece[1];
        List<Cell> route = new ArrayList<>();
        SwingUtilities.invokeAndWait(() -> {
            GameModel game = new GameModel(new GameSettings(Difficulty.EASY, List.of(
                    new GameSettings.PlayerSetup("Red", PlayerColor.RED),
                    new GameSettings.PlayerSetup("Green", PlayerColor.GREEN))), new Random(2026));
            board[0] = new BoardComponent();
            board[0].setGame(game);
            board[0].setSize(600, 600);
            piece[0] = game.players().get(0).pieces().get(0);
            for (int i = 0; i < 4; i++) {
                route.add(game.board().path(PlayerColor.RED).get(i));
            }
        });
        AtomicBoolean done = new AtomicBoolean();
        long start = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> board[0].animateAlong(piece[0], route, () -> done.set(true)));
        while (!done.get()) {
            assertTrue(System.nanoTime() - start < 2_000_000_000L, "NFR-04: the move must end within 2 s");
            SwingUtilities.invokeAndWait(() -> paint(board[0]));   // paints the squashed piece and the rings
            Thread.sleep(10);
        }
        int[] rings = new int[1];
        SwingUtilities.invokeAndWait(() -> rings[0] = board[0].rippleCount());
        assertTrue(rings[0] >= 1, "the landing leaves a dust ring");
        Thread.sleep(BoardComponent.RIPPLE_MILLIS + 200);
        SwingUtilities.invokeAndWait(() -> {
            paint(board[0]);
            assertEquals(0, board[0].rippleCount(), "the rings fade away");
        });
    }

    @Test
    @DisplayName("B6: in instant mode (tests, reduced motion) no rings are made")
    void instantModeMakesNoRings() throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(() -> {
            GameModel game = new GameModel(new GameSettings(Difficulty.EASY, List.of(
                    new GameSettings.PlayerSetup("Red", PlayerColor.RED),
                    new GameSettings.PlayerSetup("Green", PlayerColor.GREEN))), new Random(2026));
            BoardComponent board = new BoardComponent();
            board.setGame(game);
            board.setSize(600, 600);
            Piece piece = game.players().get(0).pieces().get(0);
            board.animateAlong(piece, game.board().path(PlayerColor.RED).subList(0, 3), () -> { });
            assertEquals(0, board.rippleCount());
        });
    }

    private static void paint(BoardComponent board) {
        BufferedImage image = new BufferedImage(600, 600, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, 600, 600);
        board.paint(g);
        g.dispose();
    }
}
