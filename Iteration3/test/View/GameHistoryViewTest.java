package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Model.Difficulty;
import Model.GameClock;
import Model.GameRecord;
import Model.HistoryStore;
import View.components.Theme;

/**
 * Tests of the Game History screen (T3-05): newest first (FR-49), the level filter (FR-50), the columns of
 * the CSV template (SRS 3.6, FR-63), what it shows when there is nothing to show or the history cannot be
 * read (NFR-11), and how fast it opens with 1,000 games (NFR-06). One test looks at the painted screen.
 *
 * <p>No window is created, so the tests also run headless. Swing is used only on the event thread.
 *
 * <p>Owner: Shafeek Saif (Iteration 3, task T3-05).
 */
class GameHistoryViewTest {

    /** A comfortable window and the smallest supported one (content areas, as in MainMenuViewTest). */
    private static final int[] NORMAL = {1264, 721};
    private static final int[] MINIMUM = {1006, 593};
    /** NFR-06: Game History shall open within 2 seconds for up to 1,000 games. */
    private static final long NFR06_MILLIS = 2000;

    /** A game that ended on the given day of December 2026, took 1000 + id seconds, with 2 to 4 players. */
    private static GameRecord game(int id, Difficulty level, int day, String... names) {
        List<String> places = new ArrayList<>(Arrays.asList(names));
        while (places.size() < GameRecord.PLACES) {
            places.add("");
        }
        return new GameRecord(id, level, LocalDateTime.of(2026, 12, day, 20, 15, 0), places,
                GameClock.format((1000 + id) * 1000L));
    }

    /** What the history store reads: the games, and no damaged rows. */
    private static HistoryStore.Contents file(List<GameRecord> games) {
        return new HistoryStore.Contents(games, List.of());
    }

    /** Five games of three levels, oldest first, as a history file would hold them. */
    private static List<GameRecord> fiveGames() {
        return List.of(
                game(1001, Difficulty.EASY, 1, "Shafeek", "Rakan"),
                game(1002, Difficulty.MEDIUM, 2, "Rakan", "Mohamed", "Shafeek"),
                game(1003, Difficulty.HARD, 3, "Mohamed", "Shafeek", "Rakan", "Noa"),
                game(1004, Difficulty.MEDIUM, 4, "Noa", "Shafeek"),
                game(1005, Difficulty.EASY, 5, "Rakan", "Noa", "Mohamed"));
    }

    private static GameHistoryView shown(List<GameRecord> games) {
        GameHistoryView view = new GameHistoryView();
        view.setSource(() -> file(games));
        view.onShow();
        layoutAt(view, NORMAL[0], NORMAL[1]);
        return view;
    }

    private static List<Integer> tableIds(GameHistoryView view) {
        JTable t = view.table();
        List<Integer> ids = new ArrayList<>();
        for (int row = 0; row < t.getRowCount(); row++) {
            ids.add(Integer.parseInt((String) t.getValueAt(row, 0)));
        }
        return ids;
    }

    @Test
    @DisplayName("FR-49, FR-63: the table lists the games newest first, in the columns of the CSV template")
    void newestFirstInTheTemplateColumns() {
        onEdt(() -> {
            GameHistoryView view = shown(fiveGames());
            JTable t = view.table();
            List<String> headers = new ArrayList<>();
            for (int c = 0; c < t.getColumnCount(); c++) {
                headers.add(t.getColumnName(c));
            }
            assertEquals(List.of("Game ID", "Difficulty", "Date & Time", "1st Place", "2nd Place", "3rd Place",
                    "4th Place", "Duration"), headers);
            assertEquals(List.of(1005, 1004, 1003, 1002, 1001), tableIds(view));
            assertEquals(Difficulty.EASY, t.getValueAt(0, 1));
            assertEquals("05/12/2026; 20:15:00", t.getValueAt(0, 2));
            assertEquals("Rakan", t.getValueAt(0, 3));
            assertEquals("Mohamed", t.getValueAt(0, 5));
            assertEquals("", t.getValueAt(0, 6), "a three-player game leaves the 4th place blank (FR-63)");
            assertEquals("00:33:25", t.getValueAt(0, 7), "game 1005 took 1000 + 1005 = 2005 seconds");
            assertEquals("5 games", label(view, "history.count").getText());
        });
    }

    @Test
    @DisplayName("FR-50: the level chips show one level, newest first, and All shows every game again")
    void theChipsFilterByLevel() {
        onEdt(() -> {
            GameHistoryView view = shown(fiveGames());
            button(view, "history.filter.medium").doClick();
            assertEquals(Difficulty.MEDIUM, view.filter());
            assertEquals(List.of(1004, 1002), tableIds(view));
            assertEquals("2 of 5 games", label(view, "history.count").getText());

            button(view, "history.filter.hard").doClick();
            assertEquals(List.of(1003), tableIds(view));
            assertEquals("1 of 5 games", label(view, "history.count").getText());

            button(view, "history.filter.all").doClick();
            assertNull(view.filter());
            assertEquals(List.of(1005, 1004, 1003, 1002, 1001), tableIds(view));
        });
    }

    @Test
    @DisplayName("FR-49: the history is read again every time the screen opens, and the chosen level stays")
    void aGameThatJustEndedIsListed() {
        onEdt(() -> {
            List<GameRecord> file = new ArrayList<>(fiveGames());
            GameHistoryView view = new GameHistoryView();
            view.setSource(() -> file(file));
            view.onShow();
            view.setFilter(Difficulty.HARD);
            file.add(game(1006, Difficulty.HARD, 6, "Noa", "Rakan"));
            view.onShow();
            assertEquals(List.of(1006, 1003), tableIds(view), "the new Hard game is first");
            assertTrue(button(view, "history.filter.hard").isSelected(), "the Hard chip is still selected");
        });
    }

    @Test
    @DisplayName("An empty history, or a level without games, shows a message instead of an empty table")
    void emptyStates() {
        onEdt(() -> {
            GameHistoryView view = shown(List.of());
            assertTrue(isOnVisibleCard(view, "history.empty"), "the message card is shown, not the table");
            assertEquals("No completed games yet.", label(view, "history.empty").getText());
            assertEquals("0 games", label(view, "history.count").getText());
            view.setFilter(Difficulty.HARD);
            assertEquals("No completed games yet.", label(view, "history.empty").getText(),
                    "with no games at all, the message does not name the chosen level");
            view.setFilter(null);

            view.setSource(() -> file(List.of(game(1001, Difficulty.EASY, 1, "Shafeek", "Rakan"))));
            view.onShow();
            view.setFilter(Difficulty.HARD);
            assertEquals("No completed Hard games yet.", label(view, "history.empty").getText());
            assertTrue(isOnVisibleCard(view, "history.empty"));
            view.setFilter(Difficulty.EASY);
            assertFalse(isOnVisibleCard(view, "history.empty"), "Easy has a game, so the table is shown");
        });
    }

    @Test
    @DisplayName("NFR-11: a history that cannot be read does not stop the program; the screen says so")
    void anUnreadableHistory() {
        onEdt(() -> {
            GameHistoryView view = new GameHistoryView();
            view.setSource(() -> {
                throw new IOException("history file is locked");
            });
            view.onShow();
            assertEquals("The game history could not be read.", label(view, "history.empty").getText());
            assertEquals(0, view.table().getRowCount());

            view.setSource(() -> {
                throw new IllegalStateException("an unexpected failure in the store");
            });
            view.onShow();
            assertEquals("The game history could not be read.", label(view, "history.empty").getText());

            view.setSource(() -> file(fiveGames()));
            view.onShow();
            assertEquals(5, view.table().getRowCount(), "once it can be read again, the games are shown");
        });
    }

    @Test
    @DisplayName("NFR-12: the games are shown, and the screen says how many damaged rows were skipped and where")
    void damagedRowsAreReported() {
        onEdt(() -> {
            GameHistoryView view = new GameHistoryView();
            view.setSource(() -> new HistoryStore.Contents(fiveGames(), List.of(4, 9)));
            view.onShow();
            layoutAt(view, MINIMUM[0], MINIMUM[1]);
            assertEquals(5, view.table().getRowCount(), "the valid games are still listed");
            JLabel notice = label(view, "history.damaged");
            assertTrue(notice.isVisible());
            assertEquals("2 damaged rows in the history file were skipped (lines 4, 9).", notice.getText());
            assertTrue(notice.getWidth() > 0 && notice.getHeight() > 0, "the notice fits the smallest window");

            view.setSource(() -> file(fiveGames()));
            view.onShow();
            assertFalse(notice.isVisible(), "a clean file shows no notice");
        });
        assertEquals("1 damaged row in the history file was skipped (line 2).",
                GameHistoryView.damagedMessage(List.of(2)));
        assertEquals("7 damaged rows in the history file were skipped (lines 2, 3, 5, 8, 13, …).",
                GameHistoryView.damagedMessage(List.of(2, 3, 5, 8, 13, 21, 34)));
    }

    @Test
    @DisplayName("Main Menu runs the action the controller set")
    void backRunsTheAction() {
        onEdt(() -> {
            GameHistoryView view = shown(fiveGames());
            AtomicInteger backs = new AtomicInteger();
            view.setBackAction(backs::incrementAndGet);
            button(view, "history.back").doClick();
            assertEquals(1, backs.get());
        });
    }

    @Test
    @DisplayName("Painted: each row's level pill is drawn in its level's colour, and a blank place as a light dash")
    void thePaintedTable() {
        onEdt(() -> {
            GameHistoryView view = shown(fiveGames());
            BufferedImage img = paint(view);
            JTable t = view.table();
            for (int row = 0; row < t.getRowCount(); row++) {
                Difficulty level = (Difficulty) t.getValueAt(row, 1);
                Rectangle cell = onScreen(view, t, row, 1);
                assertTrue(countNear(img, cell, Theme.levelLight(level)) > 60,
                        "row " + row + " must show a " + level.label() + " pill");
                for (Difficulty other : Difficulty.values()) {
                    if (other != level) {
                        assertEquals(0, countNear(img, cell, Theme.levelLight(other)),
                                "row " + row + " must not show a " + other.label() + " pill");
                    }
                }
            }
            // The 4th place of the first row (a three-player game) is blank: the renderer shows a dash.
            Component c = t.prepareRenderer(t.getCellRenderer(0, 6), 0, 6);
            assertEquals("–", ((JLabel) c).getText());
        });
    }

    @Test
    @DisplayName("NFR-23: at the smallest window the chips, the count and the table are all on the screen")
    void fitsTheSmallestWindow() {
        onEdt(() -> {
            GameHistoryView view = shown(fiveGames());
            layoutAt(view, MINIMUM[0], MINIMUM[1]);
            Rectangle screen = new Rectangle(0, 0, MINIMUM[0], MINIMUM[1]);
            for (String name : new String[] {"history.back", "history.filter.all", "history.filter.easy",
                    "history.filter.medium", "history.filter.hard", "history.count", "history.table"}) {
                Component c = child(view, name);
                Rectangle r = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), view);
                assertTrue(r.width > 0 && r.height > 0, name + " has no size");
                assertTrue(screen.contains(r) || name.equals("history.table") && screen.intersects(r),
                        name + " is outside the screen: " + r);
            }
            Rectangle all = SwingUtilities.convertRectangle(child(view, "history.filter.hard").getParent(),
                    child(view, "history.filter.hard").getBounds(), view);
            Rectangle count = SwingUtilities.convertRectangle(child(view, "history.count").getParent(),
                    child(view, "history.count").getBounds(), view);
            assertFalse(all.intersects(count), "the count must not cover the Hard chip");
        });
    }

    @Test
    @DisplayName("NFR-06: with 1,000 games in the history file, the screen is read, sorted, laid out and painted within 2 s")
    void opensWithinTwoSecondsForAThousandGames(@TempDir Path temp) throws Exception {
        // The history file as the game writes it (T3-02): saved oldest first, a minute apart, the levels in
        // turn, two to four players.
        String[] levels = {"easy", "medium", "hard"};
        StringBuilder csv = new StringBuilder(HistoryStore.HEADER).append("\r\n");
        LocalDateTime first = LocalDateTime.of(2026, 1, 1, 0, 0);
        for (int i = 0; i < 1000; i++) {
            String third = i % 3 == 0 ? "" : "R" + i;
            String fourth = third.isEmpty() || i % 2 == 0 ? "" : "S" + i;
            csv.append(1001 + i).append(',').append(levels[i % 3]).append(',')
                    .append(HistoryStore.TIMESTAMP.format(first.plusMinutes(i))).append(',')
                    .append("P").append(i).append(",Q").append(i).append(',').append(third).append(',').append(fourth)
                    .append(',').append(String.format("00:%02d:00", 10 + i % 50)).append("\r\n");
        }
        Path file = temp.resolve("Game.csv");
        Files.writeString(file, csv, StandardCharsets.UTF_8);
        HistoryStore store = new HistoryStore(file);

        long[] took = new long[1];
        onEdt(() -> {
            GameHistoryView view = new GameHistoryView();
            view.setSource(store::load);
            long start = System.nanoTime();
            view.onShow();
            layoutAt(view, NORMAL[0], NORMAL[1]);
            paint(view);
            took[0] = (System.nanoTime() - start) / 1_000_000;
            assertEquals(1000, view.table().getRowCount(), "every game of the file is listed");
            assertEquals(2000, Integer.parseInt((String) view.table().getValueAt(0, 0)), "the newest game is first");
            assertFalse(label(view, "history.damaged").isVisible(), "no row of the file is damaged");
        });
        assertTrue(took[0] < NFR06_MILLIS, "NFR-06: opening the history of 1,000 games took " + took[0] + " ms");
    }

    // ------------------------------------------------------------------ helpers

    private static BufferedImage paint(Component c) {
        BufferedImage img = new BufferedImage(c.getWidth(), c.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = img.createGraphics();
        c.paint(g);
        g.dispose();
        return img;
    }

    /** The bounds of a table cell in the coordinates of the screen. */
    private static Rectangle onScreen(Component screen, JTable t, int row, int column) {
        Rectangle cell = t.getCellRect(row, column, true);
        Point p = SwingUtilities.convertPoint(t, cell.getLocation(), screen);
        return new Rectangle(p.x, p.y, cell.width, cell.height);
    }

    /** Pixels in {@code area} within a small distance of {@code colour}. */
    private static int countNear(BufferedImage img, Rectangle area, Color colour) {
        int n = 0;
        for (int y = Math.max(0, area.y); y < Math.min(img.getHeight(), area.y + area.height); y++) {
            for (int x = Math.max(0, area.x); x < Math.min(img.getWidth(), area.x + area.width); x++) {
                Color p = new Color(img.getRGB(x, y));
                if (Math.abs(p.getRed() - colour.getRed()) + Math.abs(p.getGreen() - colour.getGreen())
                        + Math.abs(p.getBlue() - colour.getBlue()) <= 6) {
                    n++;
                }
            }
        }
        return n;
    }

    /** True if the component is inside the card that the card layout shows. */
    private static boolean isOnVisibleCard(Component root, String name) {
        for (Component c = child(root, name); c != null && c != root; c = c.getParent()) {
            if (!c.isVisible()) {
                return false;
            }
        }
        return true;
    }

    private static void layoutAt(Component root, int width, int height) {
        root.setSize(width, height);
        layoutTree(root);
    }

    private static void layoutTree(Component c) {
        if (c instanceof Container container) {
            container.doLayout();
            for (Component kid : container.getComponents()) {
                layoutTree(kid);
            }
        }
    }

    private static AbstractButton button(Component root, String name) {
        Component c = child(root, name);
        assertTrue(c instanceof AbstractButton, name + " is not a button");
        return (AbstractButton) c;
    }

    private static JLabel label(Component root, String name) {
        Component c = child(root, name);
        assertTrue(c instanceof JLabel, name + " is not a label");
        return (JLabel) c;
    }

    private static Component child(Component root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof Container container) {
            for (Component kid : container.getComponents()) {
                Component hit = child(kid, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    private static void onEdt(Runnable body) {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            Throwable cause = e.getCause();
            if (cause instanceof Error error) {
                throw error;
            }
            if (cause instanceof RuntimeException runtime) {
                throw runtime;
            }
            throw new AssertionError(cause);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
