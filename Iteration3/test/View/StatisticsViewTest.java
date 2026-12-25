package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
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
import Model.GameRecord;
import Model.HistoryStore;

/**
 * Bonus B14, the Statistics screen: the Hall of Fame table, the level cards, the level filter, the empty and
 * failure states, and the Game History button. No window is created; everything runs on the event thread.
 *
 * <p>Owner: Rakan Ziyan.
 */
class StatisticsViewTest {

    private static GameRecord game(int id, Difficulty level, String duration, String... places) {
        List<String> p = new ArrayList<>(List.of(places));
        while (p.size() < GameRecord.PLACES) {
            p.add("");
        }
        return new GameRecord(id, level, LocalDateTime.of(2026, 12, 24, 10, id), p, duration);
    }

    private static final List<GameRecord> GAMES = List.of(
            game(1, Difficulty.EASY, "00:10:00", "Rakan", "Shafeek"),
            game(2, Difficulty.EASY, "00:14:00", "Shafeek", "Rakan", "Mohamed"),
            game(3, Difficulty.HARD, "00:40:00", "Rakan", "Mohamed", "Shafeek"));

    private static StatisticsView viewWith(List<GameRecord> games, List<Integer> damaged) {
        StatisticsView v = new StatisticsView();
        v.setSource(() -> new HistoryStore.Contents(games, damaged));
        v.onShow();
        return v;
    }

    @Test
    @DisplayName("B14: the Hall of Fame lists every player once, by wins, with games, podiums, win % and place")
    void hallOfFameRows() {
        onEdt(() -> {
            StatisticsView v = viewWith(GAMES, List.of());
            JTable t = v.table();
            assertEquals(3, t.getRowCount());
            assertEquals(List.of(StatisticsView.COLUMNS), columns(t));
            assertEquals(List.of("1", "Rakan", "3", "2", "3", "67%", "1.3"), row(t, 0));
            assertEquals(List.of("2", "Shafeek", "3", "1", "3", "33%", "2.0"), row(t, 1));
            assertEquals(List.of("3", "Mohamed", "2", "0", "2", "0%", "2.5"), row(t, 2));
            assertEquals("3 players, 3 games", label(v, "stats.count").getText());
        });
    }

    @Test
    @DisplayName("B14: each level card shows its games, average and shortest time and the most wins")
    void levelCards() {
        onEdt(() -> {
            StatisticsView v = viewWith(GAMES, List.of());
            assertEquals("2 games", label(v, "stats.level.easy.games").getText());
            assertEquals("Average time: 00:12:00", label(v, "stats.level.easy.average").getText());
            assertEquals("Shortest game: 00:10:00", label(v, "stats.level.easy.shortest").getText());
            // Rakan and Shafeek have 1 Easy win each: Rakan has the better average place (1.5 vs 1.5 -> name).
            assertEquals("Most wins: Rakan (1)", label(v, "stats.level.easy.top").getText());
            assertEquals("0 games", label(v, "stats.level.medium.games").getText());
            assertEquals("Average time: -", label(v, "stats.level.medium.average").getText());
            assertEquals("Most wins: -", label(v, "stats.level.medium.top").getText());
            assertEquals("1 game", label(v, "stats.level.hard.games").getText());
        });
    }

    @Test
    @DisplayName("B14: the level chips filter the Hall of Fame, and the choice stays after a refresh")
    void levelFilter() {
        onEdt(() -> {
            StatisticsView v = viewWith(GAMES, List.of());
            button(v, "stats.filter.hard").doClick();
            assertEquals(Difficulty.HARD, v.filter());
            assertEquals(3, v.table().getRowCount());
            assertEquals("Rakan", v.table().getValueAt(0, 1));
            assertEquals("1", v.table().getValueAt(0, 2), "Rakan played one Hard game");
            assertEquals("3 players, 1 game (Hard)", label(v, "stats.count").getText());
            v.refresh();
            assertEquals(Difficulty.HARD, v.filter());
            button(v, "stats.filter.medium").doClick();
            assertEquals(0, v.table().getRowCount());
            assertEquals("No completed Medium games yet.", label(v, "stats.empty").getText());
            button(v, "stats.filter.all").doClick();
            assertEquals(3, v.table().getRowCount());
        });
    }

    @Test
    @DisplayName("B14: with no games the screen says how to get statistics")
    void emptyHistory() {
        onEdt(() -> {
            StatisticsView v = viewWith(List.of(), List.of());
            assertEquals(0, v.table().getRowCount());
            assertEquals("No completed games yet. Finish a game to see the statistics.",
                    label(v, "stats.empty").getText());
            assertEquals("0 players, 0 games", label(v, "stats.count").getText());
        });
    }

    @Test
    @DisplayName("B14, NFR-11: a history that cannot be read is reported, the program goes on")
    void unreadableHistory() {
        onEdt(() -> {
            StatisticsView v = new StatisticsView();
            v.setSource(() -> {
                throw new IOException("locked");
            });
            v.onShow();
            assertEquals(0, v.table().getRowCount());
            assertEquals("The game history could not be read.", label(v, "stats.empty").getText());
        });
    }

    @Test
    @DisplayName("B14, NFR-11, NFR-12: a huge duration in Game.csv is a damaged row, not a crash (Shafeek, #193)")
    void hugeDurationInTheFile(@TempDir Path temp) throws IOException {
        Path file = temp.resolve("Game.csv");
        Files.writeString(file, HistoryStore.HEADER + "\r\n"
                + "1,easy,20/12/2026;10:15:00,Rakan,Shafeek,,,00:12:30\r\n"
                + "2,easy,21/12/2026;10:15:00,Rakan,Shafeek,,,9999999999999999:00:00\r\n"
                + "3,hard,22/12/2026;10:15:00,Shafeek,Rakan,,,99999999999999999999:00:00\r\n",
                StandardCharsets.UTF_8);
        HistoryStore store = new HistoryStore(file);
        onEdt(() -> {
            StatisticsView v = new StatisticsView();
            v.setSource(store::load);
            v.onShow();
            assertEquals(2, v.table().getRowCount(), "the good game still counts");
            assertEquals(GameHistoryView.damagedMessage(List.of(3, 4)), label(v, "stats.damaged").getText());
            assertEquals("1 game", label(v, "stats.level.easy.games").getText());
        });
    }

    @Test
    @DisplayName("B14, NFR-12: damaged rows are reported as on Game History")
    void damagedRowsAreReported() {
        onEdt(() -> {
            StatisticsView v = viewWith(GAMES, List.of(4, 9));
            JLabel damaged = label(v, "stats.damaged");
            assertTrue(damaged.isVisible());
            assertEquals(GameHistoryView.damagedMessage(List.of(4, 9)), damaged.getText());
            v.setSource(() -> new HistoryStore.Contents(GAMES, List.of()));
            v.refresh();
            assertFalse(damaged.isVisible());
        });
    }

    @Test
    @DisplayName("B14: a game that has just ended is counted when the screen is shown again")
    void readAgainOnShow() {
        onEdt(() -> {
            List<GameRecord> games = new ArrayList<>(GAMES);
            StatisticsView v = new StatisticsView();
            v.setSource(() -> new HistoryStore.Contents(List.copyOf(games), List.of()));
            v.onShow();
            assertEquals("3 players, 3 games", label(v, "stats.count").getText());
            games.add(game(4, Difficulty.MEDIUM, "00:20:00", "Mohamed", "Rakan"));
            v.onShow();
            assertEquals("3 players, 4 games", label(v, "stats.count").getText());
        });
    }

    @Test
    @DisplayName("B14: the Game History button goes back and is the default button")
    void backButton() {
        onEdt(() -> {
            StatisticsView v = new StatisticsView();
            AtomicInteger backs = new AtomicInteger();
            v.setBackAction(backs::incrementAndGet);
            AbstractButton back = button(v, "stats.back");
            assertSame(back, v.defaultButton());
            back.doClick();
            assertEquals(1, backs.get());
        });
    }

    @Test
    @DisplayName("B14: Game History has a Statistics button that runs its action")
    void historyHasAStatisticsButton() {
        onEdt(() -> {
            GameHistoryView history = new GameHistoryView();
            AtomicInteger opened = new AtomicInteger();
            history.setStatisticsAction(opened::incrementAndGet);
            button(history, "history.statistics").doClick();
            assertEquals(1, opened.get());
        });
    }

    @Test
    @DisplayName("B14: after a Hebrew name a left-to-right mark keeps \"(wins)\" on the right of the name")
    void hebrewTopNameKeepsTheCountAfterIt() {
        Model.PlayerStatistics s = new Model.PlayerStatistics(List.of(
                game(1, Difficulty.EASY, "00:10:00", "\u05e8\u05db\u05d0\u05df", "Ben")));
        String text = StatisticsView.mostWins(s.level(Difficulty.EASY));
        assertTrue(text.contains("\u05e8\u05db\u05d0\u05df\u200E (1)"), text);
        assertEquals("Most wins: Ben (1)", StatisticsView.mostWins(new Model.PlayerStatistics(List.of(
                game(2, Difficulty.EASY, "00:10:00", "Ben", "Ann"))).level(Difficulty.EASY)),
                "English names get no mark");
    }

    @Test
    @DisplayName("B14: percent and place are rounded for the table")
    void numberFormats() {
        assertEquals("67%", StatisticsView.percent(200.0 / 3));
        assertEquals("0%", StatisticsView.percent(0));
        assertEquals("100%", StatisticsView.percent(100));
        assertEquals("1.3", StatisticsView.place(4.0 / 3));
        assertEquals("2.5", StatisticsView.place(2.5));
    }

    // ------------------------------------------------------------------ helpers

    private static List<String> columns(JTable t) {
        List<String> out = new ArrayList<>();
        for (int c = 0; c < t.getColumnCount(); c++) {
            out.add(t.getColumnName(c));
        }
        return out;
    }

    private static List<String> row(JTable t, int r) {
        List<String> out = new ArrayList<>();
        for (int c = 0; c < t.getColumnCount(); c++) {
            out.add(String.valueOf(t.getValueAt(r, c)));
        }
        return out;
    }

    private static JLabel label(Container root, String name) {
        Component c = find(root, name);
        assertNotNull(c, "no component named " + name);
        return (JLabel) c;
    }

    private static AbstractButton button(Container root, String name) {
        Component c = find(root, name);
        assertNotNull(c, "no component named " + name);
        return (AbstractButton) c;
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container k) {
                Component hit = find(k, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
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
