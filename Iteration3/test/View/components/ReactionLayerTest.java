package View.components;

import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.awt.Point;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.Random;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Emoji;
import Model.GameModel;
import Model.GameSettings;
import Model.Piece;

/** Bonus B11: a reaction rises above the sender's castle on the board and fades within two seconds. */
class ReactionLayerTest {

    private boolean instantBefore;
    private final long[] now = {50_000};
    private GameModel game;
    private BoardComponent board;
    private ReactionLayer layer;

    @BeforeEach
    void setUp() throws Exception {
        instantBefore = Animations.instant;
        Animations.instant = false;
        SwingUtilities.invokeAndWait(() -> {
            game = new GameModel(new GameSettings(Difficulty.EASY, List.of(
                    new GameSettings.PlayerSetup("Ann", RED), new GameSettings.PlayerSetup("Ben", GREEN))),
                    new Random(2026));
            board = new BoardComponent();
            board.setGame(game);
            board.setSize(600, 600);
            layer = new ReactionLayer(board, () -> now[0]);
            layer.setGame(game);
            layer.setSize(600, 600);
        });
    }

    @AfterEach
    void tearDown() {
        Animations.instant = instantBefore;
    }

    /** Where the board itself draws RED's pieces, all in their castle at the start: their middle, in pixels. */
    private Point2D.Double castleMiddle() {
        double x = 0;
        double y = 0;
        List<Piece> pieces = game.playerOf(RED).pieces();
        for (Piece p : pieces) {
            Point at = board.screenPosition(p);       // the board draws a piece 0.1 cell above its spot
            x += at.x;
            y += at.y + board.cellPixels() * 0.1;
        }
        return new Point2D.Double(x / pieces.size(), y / pieces.size());
    }

    @Test
    @DisplayName("B11: the emoji sits over the middle of the sender's castle")
    void theEmojiSitsOverTheSendersCastle() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Point2D.Double anchor = layer.anchor(RED);
            Point2D.Double middle = castleMiddle();
            assertEquals(middle.x, anchor.x, 1.0);
            assertEquals(middle.y, anchor.y, 1.0);
            assertFalse(anchor.distance(layer.anchor(GREEN)) < board.cellPixels(), "each player has their own place");
        });
    }

    @Test
    @DisplayName("B11: at most three emojis float at once; a fourth replaces the oldest")
    void atMostThreeFloat() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (int i = 0; i < 4; i++) {
                layer.show(RED, Emoji.HEART);
            }
            assertEquals(3, layer.floating());
        });
    }

    @Test
    @DisplayName("B11: an emoji is gone two seconds after it appeared")
    void goneAfterTwoSeconds() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            layer.show(GREEN, Emoji.PARTY);
            now[0] += 1999;
            assertEquals(1, layer.floating());
            now[0] += 1;
            assertEquals(0, layer.floating());
        });
    }

    @Test
    @DisplayName("B11 R10: in instant mode (tests) nothing floats")
    void nothingFloatsInInstantMode() throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(() -> {
            layer.show(RED, Emoji.GRIN);
            assertEquals(0, layer.floating());
        });
    }

    @Test
    @DisplayName("B11: when the board is resized, the emoji follows the castle")
    void itFollowsTheCastleWhenTheBoardIsResized() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            Point2D.Double before = layer.anchor(RED);
            board.setSize(900, 900);
            layer.setSize(900, 900);
            Point2D.Double after = layer.anchor(RED);
            Point2D.Double middle = castleMiddle();
            assertFalse(before.distance(after) < 5, "the castle moved with the bigger board");
            assertEquals(middle.x, after.x, 1.0);
            assertEquals(middle.y, after.y, 1.0);
        });
    }

    @Test
    @DisplayName("B11: the layer never takes the board's clicks")
    void clicksPassThroughToTheBoard() throws Exception {
        SwingUtilities.invokeAndWait(() -> assertFalse(layer.contains(300, 300)));
    }

    @Test
    @DisplayName("B9 + B11 (R9): with reduced motion the emoji fades in place over the castle and does not rise")
    void reducedMotionKeepsTheEmojiInPlace() {
        boolean before = Animations.reducedMotion;
        try {
            double cell = 40;
            Animations.reducedMotion = false;
            assertEquals(0, layer.rise(0, cell), 1e-9, "full motion starts at the castle");
            org.junit.jupiter.api.Assertions.assertTrue(layer.rise(0.5, cell) > 0, "and rises with full motion");
            Animations.reducedMotion = true;
            for (double age : new double[] {0, 0.25, 0.5, 0.75, 0.99}) {
                assertEquals(0, layer.rise(age, cell), 1e-9, "no rise with reduced motion at age " + age);
            }
        } finally {
            Animations.reducedMotion = before;
        }
    }
}
