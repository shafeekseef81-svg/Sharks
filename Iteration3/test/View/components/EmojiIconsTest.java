package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Emoji;

/** Bonus B11: the game draws its eight emojis itself, so they look the same on every system. */
class EmojiIconsTest {

    private static final int SIZE = 40;
    private static final int AT = 20;

    @Test
    @DisplayName("B11: every emoji is drawn inside its box, and fills a good part of it")
    void everyEmojiFitsItsBox() {
        for (Emoji e : Emoji.values()) {
            BufferedImage img = new BufferedImage(80, 80, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            EmojiIcons.paint(g, e, AT, AT, SIZE);
            g.dispose();
            int inside = 0;
            for (int y = 0; y < 80; y++) {
                for (int x = 0; x < 80; x++) {
                    if ((img.getRGB(x, y) >>> 24) == 0) {
                        continue;
                    }
                    boolean in = x >= AT && x < AT + SIZE && y >= AT && y < AT + SIZE;
                    assertTrue(in, e + " paints outside its box at " + x + "," + y);
                    inside++;
                }
            }
            assertTrue(inside >= SIZE * SIZE * 0.30, e + " fills only " + inside + " of " + SIZE * SIZE + " pixels");
        }
    }

    @Test
    @DisplayName("B11: the eight drawings differ clearly from each other")
    void theEightDrawingsDifferFromEachOther() {
        Emoji[] all = Emoji.values();
        int[][] pixels = new int[all.length][];
        for (int i = 0; i < all.length; i++) {
            BufferedImage img = new BufferedImage(SIZE, SIZE, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = img.createGraphics();
            EmojiIcons.paint(g, all[i], 0, 0, SIZE);
            g.dispose();
            pixels[i] = img.getRGB(0, 0, SIZE, SIZE, null, 0, SIZE);
        }
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) {
                int differ = 0;
                for (int p = 0; p < SIZE * SIZE; p++) {
                    differ += far(pixels[i][p], pixels[j][p]) ? 1 : 0;
                }
                assertTrue(differ > SIZE * SIZE * 0.08, all[i] + " and " + all[j] + " differ in only " + differ
                        + " pixels");
            }
        }
    }

    @Test
    @DisplayName("B11: an emoji icon has the size it was asked for")
    void theIconHasItsSize() {
        assertEquals(24, EmojiIcons.icon(Emoji.HEART, 24).getIconWidth());
        assertEquals(24, EmojiIcons.icon(Emoji.HEART, 24).getIconHeight());
    }

    /** Two ARGB pixels differ by more than 60 in some channel (alpha included). */
    private static boolean far(int a, int b) {
        for (int shift = 0; shift <= 24; shift += 8) {
            if (Math.abs((a >>> shift & 255) - (b >>> shift & 255)) > 60) {
                return true;
            }
        }
        return false;
    }
}
