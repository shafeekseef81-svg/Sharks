package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.PlayerColor;

/** Bonus B9 (Tabletop Reef): reduced motion, colour-blind shape marks and the focus ring. */
class AccessibilityTest {

    @AfterEach
    void reset() {
        Animations.reducedMotion = false;
        Animations.instant = false;
    }

    @Test
    @DisplayName("B9: in reduced motion an animation shows only its last frame, then goes on after a short pause")
    void reducedMotionShowsOnlyTheLastFrame() throws Exception {
        Animations.reducedMotion = true;
        List<Double> frames = new ArrayList<>();
        AtomicBoolean done = new AtomicBoolean();
        long start = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> Animations.animate(900, frames::add, () -> done.set(true)));
        assertFalse(done.get(), "the game waits a moment, so the result can be seen");
        while (!done.get()) {
            assertTrue(System.nanoTime() - start < 2_000_000_000L, "never finished");
            Thread.sleep(5);
        }
        long millis = (System.nanoTime() - start) / 1_000_000;
        SwingUtilities.invokeAndWait(() -> { });
        assertEquals(List.of(1.0), frames, "no in-between frames: nothing travels, bounces or spins");
        assertTrue(millis < 600, "much shorter than the 900 ms animation, took " + millis + " ms");
    }

    @Test
    @DisplayName("B9: in reduced motion a move leaves no dust rings (B7)")
    void reducedMotionLeavesNoDust() throws Exception {
        Animations.reducedMotion = true;
        SwingUtilities.invokeAndWait(() -> {
            Model.GameModel game = new Model.GameModel(new Model.GameSettings(Model.Difficulty.EASY, List.of(
                    new Model.GameSettings.PlayerSetup("Red", PlayerColor.RED),
                    new Model.GameSettings.PlayerSetup("Green", PlayerColor.GREEN))), new java.util.Random(2026));
            BoardComponent board = new BoardComponent();
            board.setGame(game);
            board.setSize(600, 600);
            board.animateAlong(game.players().get(0).pieces().get(0),
                    game.board().path(PlayerColor.RED).subList(0, 4), () -> { });
            assertEquals(0, board.rippleCount(), "no rings, the piece just arrives");
        });
    }

    @Test
    @DisplayName("B9: every player colour has its own shape (colour is never the only cue, WCAG 1.4.1)")
    void everyColourHasItsOwnShape() {
        PlayerColor[] colors = PlayerColor.values();
        boolean[][] masks = new boolean[colors.length][];
        for (int i = 0; i < colors.length; i++) {
            masks[i] = mask(colors[i]);
        }
        for (int i = 0; i < colors.length; i++) {
            for (int j = i + 1; j < colors.length; j++) {
                int differ = 0;
                int area = 0;
                for (int p = 0; p < masks[i].length; p++) {
                    differ += masks[i][p] != masks[j][p] ? 1 : 0;
                    area += masks[i][p] ? 1 : 0;
                }
                assertTrue(differ > area * 0.15, colors[i] + " and " + colors[j] + " look alike: " + differ
                        + " of " + area + " pixels differ");
            }
        }
    }

    @Test
    @DisplayName("B9: red and green pieces stay different in grey (as a red-green colour-blind player may see them)")
    void redAndGreenPiecesDifferInGrey() {
        int[] red = grey(BoardComponent.pawnIcon(PlayerColor.RED, 48));
        int[] green = grey(BoardComponent.pawnIcon(PlayerColor.GREEN, 48));
        int differ = 0;
        for (int p = 0; p < red.length; p++) {
            differ += Math.abs(red[p] - green[p]) > 60 ? 1 : 0;
        }
        assertTrue(differ > 40, "only " + differ + " pixels tell red from green without colour");
    }

    @Test
    @DisplayName("B9: the focus ring has at least 3:1 contrast against its halo and the dark background (WCAG 2.4.13)")
    void theFocusRingStandsOut() {
        assertTrue(contrast(Theme.FOCUS, Theme.FOCUS_HALO) >= 3, "ring vs halo");
        assertTrue(contrast(Theme.FOCUS, new Color(0x1B2350)) >= 3, "ring vs the dark background");
        assertTrue(contrast(Theme.FOCUS_HALO, Color.WHITE) >= 3, "halo vs a white card");
        assertTrue(contrast(View.GameSetupView.MOTION_SELECTED, Color.WHITE) >= 4.5,
                "white text on the chosen Motion chip (review of #176)");
        assertTrue(contrast(Theme.FOCUS_HALO, Theme.ACCENT) >= 3, "halo vs a blue button");
    }

    private static boolean[] mask(PlayerColor color) {
        BufferedImage image = new BufferedImage(40, 40, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.BLACK);
        g.fill(Theme.markShape(color, 20, 20, 36));
        g.dispose();
        boolean[] mask = new boolean[40 * 40];
        for (int p = 0; p < mask.length; p++) {
            mask[p] = (image.getRGB(p % 40, p / 40) >>> 24) > 128;
        }
        return mask;
    }

    private static int[] grey(javax.swing.Icon icon) {
        BufferedImage image = new BufferedImage(icon.getIconWidth(), icon.getIconHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        g.setColor(Color.WHITE);
        g.fillRect(0, 0, image.getWidth(), image.getHeight());
        icon.paintIcon(null, g, 0, 0);
        g.dispose();
        int[] grey = new int[image.getWidth() * image.getHeight()];
        for (int p = 0; p < grey.length; p++) {
            int rgb = image.getRGB(p % image.getWidth(), p / image.getWidth());
            grey[p] = (int) (0.299 * ((rgb >> 16) & 255) + 0.587 * ((rgb >> 8) & 255) + 0.114 * (rgb & 255));
        }
        return grey;
    }

    private static double contrast(Color a, Color b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(Color c) {
        double[] v = {c.getRed() / 255.0, c.getGreen() / 255.0, c.getBlue() / 255.0};
        for (int i = 0; i < 3; i++) {
            v[i] = v[i] <= 0.03928 ? v[i] / 12.92 : Math.pow((v[i] + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    @Test
    @DisplayName("B9 (review of #176): a colour swatch's focus ring, halo included, stays inside the swatch")
    void theSwatchFocusRingIsNotCut() {
        ColorSwatch swatch = new ColorSwatch(PlayerColor.RED);
        int w = swatch.getPreferredSize().width;
        int h = swatch.getPreferredSize().height;
        java.awt.geom.Rectangle2D ring = ColorSwatch.focusRing(w, h).getBounds2D();
        double out = Theme.FOCUS_RING_OUTSET;
        assertTrue(ring.getMinX() - out >= 0 && ring.getMinY() - out >= 0, "left and top: " + ring);
        assertTrue(ring.getMaxX() + out <= w && ring.getMaxY() + out <= h, "right and bottom: " + ring);
    }

    @Test
    @DisplayName("B9 (review of #176): a chosen colour shows its shape and is still marked as chosen")
    void aChosenSwatchShowsItsShapeAndItsCheck() throws Exception {
        for (PlayerColor color : PlayerColor.values()) {
            BufferedImage free = paintSwatch(color, false);
            BufferedImage chosen = paintSwatch(color, true);
            int c = free.getWidth() / 2;
            // The shape's centre is the mark's white, on a free and on a chosen swatch alike.
            assertTrue(isWhite(free.getRGB(c, c)), color + ": free swatch shows its shape");
            assertTrue(isWhite(chosen.getRGB(c, c)), color + ": chosen swatch shows its shape too");
            // The check badge in the lower right corner says the colour is chosen; a free swatch has none.
            java.awt.geom.Point2D badge = ColorSwatch.checkBadgeCentre(free.getWidth(), free.getHeight());
            int bx = (int) Math.round(badge.getX());
            int by = (int) Math.round(badge.getY());
            assertFalse(chosen.getRGB(bx, by) == free.getRGB(bx, by), color + ": the chosen one has its check badge");
        }
    }

    private static BufferedImage paintSwatch(PlayerColor color, boolean selected) throws Exception {
        BufferedImage img = new BufferedImage(38, 38, BufferedImage.TYPE_INT_ARGB);
        SwingUtilities.invokeAndWait(() -> {
            ColorSwatch swatch = new ColorSwatch(color);
            swatch.setSelected(selected);
            swatch.setSize(38, 38);
            Graphics2D g = img.createGraphics();
            swatch.paint(g);
            g.dispose();
        });
        return img;
    }

    private static boolean isWhite(int argb) {
        Color c = new Color(argb, true);
        return c.getRed() > 225 && c.getGreen() > 225 && c.getBlue() > 225;
    }
}
