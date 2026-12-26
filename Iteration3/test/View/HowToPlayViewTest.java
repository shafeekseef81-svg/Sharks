package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.DieType;
import Model.LevelConfig;
import Model.PlayerColor;
import Model.SquareType;
import View.components.Theme;

/**
 * Bonus B12, the How to Play screen. The tests check that the legend and the level cards follow the model
 * (one line per square type, the numbers of {@link LevelConfig}), that the square pictures use the board's
 * colours, that the Back button works, and that the page fits the smallest window by scrolling down only.
 *
 * <p>No window is created, so the tests also run headless. Owner: Rakan Ziyan.
 */
class HowToPlayViewTest {

    /** Content area of the smallest supported window (see MainMenuViewTest). */
    private static final int[] MINIMUM = {1006, 593};

    @Test
    @DisplayName("B12: the legend has exactly one line per square type, each with a picture and its own text")
    void legendHasOneLinePerSquareType() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            Set<String> texts = new HashSet<>();
            for (SquareType type : SquareType.values()) {
                Component row = find(view, "howto.square." + type.name().toLowerCase());
                assertNotNull(row, "no legend line for " + type);
                List<HowToPlayView.SquareTile> tiles = tiles((Container) row);
                assertFalse(tiles.isEmpty(), type + " has no picture");
                for (HowToPlayView.SquareTile tile : tiles) {
                    assertEquals(type, tile.type(), "the picture on the line of " + type + " shows another type");
                }
                String text = HowToPlayView.describe(type);
                assertFalse(text.isBlank(), type + " has no text");
                assertTrue(texts.add(text), type + " repeats the text of another square");
            }
            assertEquals(SquareType.values().length, count(view, "howto.square."), "extra legend lines");
        });
    }

    @Test
    @DisplayName("B12: the question square shows one picture per question level, in the level colours")
    void questionSquareHasOnePicturePerLevel() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            List<HowToPlayView.SquareTile> tiles = tiles((Container) find(view, "howto.square.question"));
            assertEquals(Difficulty.values().length, tiles.size());
            for (int i = 0; i < tiles.size(); i++) {
                assertEquals(Theme.levelLight(Difficulty.values()[i]), tiles.get(i).fill());
            }
        });
    }

    @Test
    @DisplayName("B12: each square text names the square and says what it does")
    void textsSayWhatTheSquaresDo() {
        assertTrue(HowToPlayView.describe(SquareType.PROTECTION).contains("No piece is captured"));
        assertTrue(HowToPlayView.describe(SquareType.START).contains("after a 6"));
        assertTrue(HowToPlayView.describe(SquareType.ARROW).contains("home path"));
        assertTrue(HowToPlayView.describe(SquareType.HOME_PATH).contains("six squares"));
        assertTrue(HowToPlayView.describe(SquareType.TRACK).contains("old start"),
                "the board legend's \"Old start (no effect)\" square is explained too");
        String question = HowToPlayView.describe(SquareType.QUESTION);
        for (Difficulty d : Difficulty.values()) {
            assertTrue(question.contains(String.valueOf(d.questionSteps())),
                    "the question text must name the " + d.label() + " steps (FR-35)");
        }
        assertTrue(question.contains("No Answer"), "not answering counts as wrong (FR-35)");
        String surprise = HowToPlayView.describe(SquareType.SURPRISE);
        for (String outcome : new String[] {"finish", "opponent", "castle", "3 steps back", "skip", "extra roll"}) {
            assertTrue(surprise.contains(outcome), "the surprise text misses: " + outcome + " (FR-39)");
        }
    }

    @Test
    @DisplayName("B12: protected squares are the ones the text calls protected")
    void protectedTextsMatchTheModel() {
        for (SquareType type : SquareType.values()) {
            String text = HowToPlayView.describe(type).toLowerCase();
            boolean saysSafe = text.contains("protected") || text.contains("safe square");
            if (type.isProtected()) {
                assertTrue(saysSafe, type + " is protected in the model but the text does not say so");
            } else if (type != SquareType.HOME_PATH) {
                assertFalse(saysSafe, type + " is not protected in the model but the text says it is");
            }
        }
    }

    @Test
    @DisplayName("B12: each level card shows the numbers of LevelConfig, the board's own settings")
    void levelCardsFollowLevelConfig() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            for (Difficulty d : Difficulty.values()) {
                assertNotNull(find(view, "howto.level." + d.name().toLowerCase()), "no card for " + d);
                LevelConfig c = LevelConfig.of(d);
                String all = String.join(" ", HowToPlayView.levelLines(d));
                assertTrue(all.contains(c.trackFormula() + " squares"), d + ": " + all);
                assertTrue(all.contains(c.protectionSquares() + " stars"), d + ": " + all);
                DieType special = c.specialDie();
                if (special == DieType.NONE) {
                    assertTrue(all.contains("You move what it shows"), d + ": " + all);
                } else {
                    assertTrue(all.contains(special.label() + " die (1-" + special.faces() + ")"), d + ": " + all);
                }
                if (c.questionSquares() > 0) {
                    assertTrue(all.contains(c.questionSquares() + " question squares"), d + ": " + all);
                    assertTrue(all.contains(c.surpriseSquares() + " surprise squares"), d + ": " + all);
                } else {
                    assertTrue(all.contains("No question or surprise squares"), d + ": " + all);
                }
            }
        });
    }

    @Test
    @DisplayName("B12: the exact Medium and Hard dice are explained (FR-16, FR-17)")
    void mediumAndHardDiceTexts() {
        assertTrue(String.join(" ", HowToPlayView.levelLines(Difficulty.MEDIUM)).contains("Boost die (1-3)"));
        assertTrue(String.join(" ", HowToPlayView.levelLines(Difficulty.HARD)).contains("UltraBoost die (1-6)"));
        assertTrue(String.join(" ", HowToPlayView.levelLines(Difficulty.EASY)).contains("Track: 52 squares"));
    }

    @Test
    @DisplayName("B12: the keys section lists the keys the game really uses")
    void keysSectionListsTheGameKeys() {
        String keys = String.join(" ", HowToPlayView.keyLines());
        assertTrue(keys.contains("Space: roll"));
        assertTrue(keys.contains("M: sound"));
        assertTrue(keys.contains("A, B, C, D or 1, 2, 3, 4"));
        assertTrue(keys.contains("Esc: pause the game"), "B13");
        assertTrue(keys.contains("Enter: press the selected button on screens and dialogs"),
                "Mohamed's review on #191: a question card has no Enter of its own");
    }

    @Test
    @DisplayName("B12: the goal names the number of tracks of each level, as LevelConfig builds the board")
    void goalFollowsTheTracksOfEachLevel() {
        String goal = String.join(" ", HowToPlayView.goalLines());
        for (Difficulty d : Difficulty.values()) {
            String part = LevelConfig.of(d).trackSizes().length + " on " + d.label();
            assertTrue(goal.contains(part), "the goal must say \"" + part + "\": " + goal);
        }
        assertTrue(goal.contains("1 on Easy, 2 on Medium, 3 on Hard"), goal);
        assertTrue(goal.contains("from the outside in"));
        assertTrue(HowToPlayView.describe(SquareType.ARROW).contains("next inner track"));
        assertTrue(HowToPlayView.describe(SquareType.ARROW).contains("innermost track onto your home path"));
    }

    @Test
    @DisplayName("B12: the turn and dice texts mention stopping before a block and leaving the castle on a 6")
    void turnAndDiceDetails() {
        assertTrue(String.join(" ", HowToPlayView.turnLines()).contains("just before the block"));
        for (Difficulty d : new Difficulty[] {Difficulty.MEDIUM, Difficulty.HARD}) {
            assertTrue(String.join(" ", HowToPlayView.levelLines(d)).contains("Regular 6 still brings a piece out"));
        }
    }

    @Test
    @DisplayName("B12: the turn rules say that only opponent pieces are stopped by a Double Block (FR-28, FR-29)")
    void doubleBlockStopsOnlyOpponents() {
        String turn = String.join(" ", HowToPlayView.turnLines());
        assertTrue(turn.contains("opponent pieces cannot pass it"));
        assertTrue(turn.contains("Your own pieces can"));
        assertTrue(turn.contains("only on a 6"), "leaving the castle (FR-19)");
        assertTrue(turn.contains("third 6 in a row"), "rule of 6 (FR-22)");
    }

    @Test
    @DisplayName("B12: the square pictures use the board colours: player colour, level colour, white track")
    void tilesUseTheBoardColours() {
        assertEquals(Theme.player(PlayerColor.RED), new HowToPlayView.SquareTile(SquareType.START, null).fill());
        assertEquals(Theme.player(PlayerColor.RED), new HowToPlayView.SquareTile(SquareType.HOME_PATH, null).fill());
        assertEquals(Color.WHITE, new HowToPlayView.SquareTile(SquareType.TRACK, null).fill());
        assertEquals(Theme.player(PlayerColor.RED), new HowToPlayView.SquareTile(SquareType.TRACK, null, true).fill(),
                "the old start square of Medium and Hard is a track square in a player colour");
        assertEquals(Theme.levelLight(Difficulty.HARD),
                new HowToPlayView.SquareTile(SquareType.QUESTION, Difficulty.HARD).fill());
    }

    @Test
    @DisplayName("B12: every square picture paints something different from a plain track square")
    void tilesPaintTheirSymbol() {
        int[] plain = paint(new HowToPlayView.SquareTile(SquareType.TRACK, null));
        for (SquareType type : SquareType.values()) {
            if (type == SquareType.TRACK || type == SquareType.HOME_PATH) {
                continue;
            }
            int[] pixels = paint(new HowToPlayView.SquareTile(type, Difficulty.MEDIUM));
            assertFalse(java.util.Arrays.equals(plain, pixels), type + " looks like a plain track square");
        }
    }

    @Test
    @DisplayName("B12: the Main Menu button runs the back action and is the default button (Enter)")
    void backButtonRunsTheAction() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            AtomicInteger backs = new AtomicInteger();
            view.setBackAction(backs::incrementAndGet);
            JButton back = (JButton) find(view, "howto.back");
            assertSame(back, view.defaultButton());
            back.doClick();
            assertEquals(1, backs.get());
        });
    }

    @Test
    @DisplayName("NFR-23: at the smallest window the page scrolls down only, and no line is wider than the page")
    void fitsTheSmallestWindowByScrollingDown() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            layoutAt(view, MINIMUM[0], MINIMUM[1]);
            JScrollPane sp = (JScrollPane) find(view, "howto.scroll");
            Component content = find(view, "howto.content");
            int viewportWidth = sp.getViewport().getWidth();
            assertTrue(content.getWidth() <= viewportWidth,
                    "content " + content.getWidth() + "px is wider than the page " + viewportWidth + "px");
            assertTrue(content.getHeight() > sp.getViewport().getHeight(),
                    "the test expects a page taller than the window, so scrolling is really used");
            List<String> tooWide = new ArrayList<>();
            collectWideLabels((Container) content, viewportWidth, tooWide);
            assertTrue(tooWide.isEmpty(), "these lines are cut at the right edge: " + tooWide);
        });
    }

    @Test
    @DisplayName("B12: opening the screen again starts at the top of the page")
    void onShowScrollsToTheTop() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            layoutAt(view, MINIMUM[0], MINIMUM[1]);
            JScrollPane sp = (JScrollPane) find(view, "howto.scroll");
            sp.getVerticalScrollBar().setValue(sp.getVerticalScrollBar().getMaximum());
            assertNotEquals(0, sp.getVerticalScrollBar().getValue());
            view.onShow();
            assertEquals(0, sp.getVerticalScrollBar().getValue());
        });
    }

    @Test
    @DisplayName("B12: rulesContent() builds a new panel every time, so a card can show it over a game")
    void rulesContentIsANewPanelEachTime() {
        onEdt(() -> assertNotSame(HowToPlayView.rulesContent(), HowToPlayView.rulesContent()));
    }

    // ------------------------------------------------------------------ helpers

    private static void assertNotSame(Object a, Object b) {
        org.junit.jupiter.api.Assertions.assertNotSame(a, b);
    }

    private static int[] paint(HowToPlayView.SquareTile tile) {
        tile.setSize(HowToPlayView.TILE, HowToPlayView.TILE);
        BufferedImage img = new BufferedImage(HowToPlayView.TILE, HowToPlayView.TILE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        tile.paint(g);
        g.dispose();
        return img.getRGB(0, 0, img.getWidth(), img.getHeight(), null, 0, img.getWidth());
    }

    private static void layoutAt(Container c, int w, int h) {
        c.setSize(w, h);
        layoutAll(c);
        // A wrapped label knows its height only after a first pass at its width.
        layoutAll(c);
    }

    private static void layoutAll(Component c) {
        if (c instanceof Container k) {
            k.doLayout();
            for (Component child : k.getComponents()) {
                layoutAll(child);
            }
        }
    }

    private static void collectWideLabels(Container c, int width, List<String> out) {
        for (Component child : c.getComponents()) {
            if (child instanceof JLabel l && l.getPreferredSize().width > width) {
                out.add(l.getText() + " (" + l.getPreferredSize().width + "px)");
            }
            if (child instanceof JLabel l && l.getWidth() < l.getPreferredSize().width) {
                out.add(l.getText() + " (has " + l.getWidth() + "px, needs " + l.getPreferredSize().width + "px)");
            }
            if (child instanceof Container k) {
                collectWideLabels(k, width, out);
            }
        }
    }

    private static List<HowToPlayView.SquareTile> tiles(Container c) {
        List<HowToPlayView.SquareTile> out = new ArrayList<>();
        for (Component child : c.getComponents()) {
            if (child instanceof HowToPlayView.SquareTile t) {
                out.add(t);
            } else if (child instanceof Container k) {
                out.addAll(tiles(k));
            }
        }
        return out;
    }

    private static Component find(Component c, String name) {
        if (name.equals(c.getName())) {
            return c;
        }
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) {
                Component hit = find(child, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static int count(Component c, String prefix) {
        int n = c.getName() != null && c.getName().startsWith(prefix) ? 1 : 0;
        if (c instanceof Container k) {
            for (Component child : k.getComponents()) {
                n += count(child, prefix);
            }
        }
        return n;
    }

    private static void onEdt(Runnable r) {
        try {
            SwingUtilities.invokeAndWait(r);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof RuntimeException re) {
                throw re;
            }
            if (cause instanceof Error err) {
                throw err;
            }
            throw new IllegalStateException(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException(e);
        }
    }
}
