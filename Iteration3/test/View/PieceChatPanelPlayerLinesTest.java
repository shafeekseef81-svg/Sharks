package View;

import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.Emoji;
import Model.GameModel;
import Model.GameSettings;
import View.PieceChatPanel.Line;
import View.components.Animations;
import View.components.Theme;

/** Bonus B11: the piece chat also shows the players' own messages and reactions (hook in Mohamed's panel). */
class PieceChatPanelPlayerLinesTest {

    private boolean instantBefore;
    private PieceChatPanel chat;

    @BeforeEach
    void setUp() {
        instantBefore = Animations.instant;
        Animations.instant = true;          // a new bubble is drawn at once, without its fade-in
        chat = new PieceChatPanel(new Random(1));
        chat.bind(new GameModel(new GameSettings(Difficulty.EASY, List.of(
                new GameSettings.PlayerSetup("Ann", RED), new GameSettings.PlayerSetup("Ben", GREEN))),
                new Random(2026)));
    }

    @AfterEach
    void tearDown() {
        Animations.instant = instantBefore;
    }

    private Line last() {
        return chat.lines().get(chat.lines().size() - 1);
    }

    @Test
    @DisplayName("B11: a player's message is its own kind of line, read back as \"Name: text\"")
    void aPlayerMessageIsItsOwnKindOfLine() {
        chat.addPlayerMessage(RED, "Ann", "nice");
        assertEquals(Line.Kind.PLAYER, last().kind());
        assertEquals("Ann: nice", last().toString());
    }

    @Test
    @DisplayName("B11: a reaction line carries its emoji, and reads back as its name")
    void aReactionLineCarriesItsEmoji() {
        chat.addReaction(GREEN, "Ben", Emoji.PARTY);
        assertEquals(Line.Kind.REACTION, last().kind());
        assertEquals(Emoji.PARTY, last().emoji());
        assertEquals("Ben: Party", last().toString());
    }

    @Test
    @DisplayName("B11: the pieces' own lines are unchanged")
    void thePiecesLinesAreUnchanged() {
        Line first = chat.lines().get(0);
        assertEquals(Line.Kind.PIECE, first.kind());
        assertEquals("Ann: Good luck, everyone! I'll roll first.", first.toString());
    }

    @Test
    @DisplayName("B11 R3: Hebrew and mixed text is kept exactly, with no direction mark added, and is painted")
    void hebrewTextIsKeptExactly() {
        String text = "שלום world 123";
        chat.addPlayerMessage(RED, "Ann", text);
        assertEquals(text, last().text());
        assertFalse(last().text().contains("‎"));
        paint(304, 111);
    }

    @Test
    @DisplayName("B11: a long word with no spaces is broken inside the bubble, and nothing is lost")
    void aLongWordBreaksInsideTheBubble() {
        BufferedImage img = new BufferedImage(10, 10, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        FontMetrics fm = g.getFontMetrics(Theme.font(Font.PLAIN, 13f));
        g.dispose();
        String word = "x".repeat(80);
        List<String> rows = PieceChatPanel.wrapHard(word, fm, 200);
        assertTrue(rows.size() > 1, "an 80-letter word does not fit in 200 px");
        for (String row : rows) {
            assertTrue(fm.stringWidth(row) <= 200, row + " is " + fm.stringWidth(row) + " px wide");
        }
        assertEquals(word, String.join("", rows));
        assertEquals(List.of("hello", "world"),
                PieceChatPanel.wrapHard("hello world", fm, fm.stringWidth("hello world") - 1), "words stay whole");
    }

    @Test
    @DisplayName("B11: a player's bubble is filled with the player's colour, unlike the pieces' white bubbles")
    void aPlayerBubbleIsFilledWithThePlayersColour() {
        chat.addPlayerMessage(GREEN, "Ben", "go");
        BufferedImage img = paint(304, 111);
        // Left part of the newest (bottom) bubble, clear of the text, which starts further right.
        Color pixel = new Color(img.getRGB(40, 111 - 14), true);
        Color green = Theme.player(GREEN);
        assertTrue(Math.abs(pixel.getRed() - green.getRed()) <= 40 && Math.abs(pixel.getGreen() - green.getGreen()) <= 40
                && Math.abs(pixel.getBlue() - green.getBlue()) <= 40, "bubble pixel " + pixel + ", player " + green);
    }

    @Test
    @DisplayName("B11: at 35 px the newest bubble is drawn whole, not faded out at the top")
    void theNewestBubbleNeverFadesAtTheTop() {
        chat.addPlayerMessage(RED, "Ann", "an older message");
        chat.addPlayerMessage(GREEN, "Ben", "the newest message");
        // 35 px: the piece chat at the smallest window when the status above it takes three lines (B11, R8).
        assertEquals(255, maxAlpha(paint(304, 35), 0, 35), "the newest bubble is fully opaque");
    }

    @Test
    @DisplayName("B11: an older bubble still fades out at the top of the panel")
    void anOlderBubbleStillFadesAtTheTop() {
        chat.addPlayerMessage(RED, "Ann", "an older message");
        chat.addPlayerMessage(GREEN, "Ben", "the newest message");
        BufferedImage img = paint(304, 110);
        int top = maxAlpha(img, 0, 20);
        assertTrue(top > 0, "the older bubble reaches the top of the panel");
        assertTrue(top < 230, "the older bubble fades there, alpha " + top);
        assertEquals(255, maxAlpha(img, 80, 100), "the newest bubble below it is whole");
    }

    /** The highest alpha in rows [fromY, toY), right of the avatar: only the bubbles (avatar 26 px + 8 px gap). */
    private static int maxAlpha(BufferedImage img, int fromY, int toY) {
        int max = 0;
        for (int y = fromY; y < toY; y++) {
            for (int x = 40; x < img.getWidth(); x++) {
                max = Math.max(max, img.getRGB(x, y) >>> 24);
            }
        }
        return max;
    }

    private BufferedImage paint(int w, int h) {
        chat.setSize(w, h);
        BufferedImage img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        chat.paintComponent(g);
        g.dispose();
        return img;
    }
}
