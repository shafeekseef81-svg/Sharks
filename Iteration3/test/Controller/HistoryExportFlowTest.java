package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Model.HistoryExporter;
import Model.HistoryStore;
import View.ConfirmDialog;
import View.components.ModalOverlay;

/**
 * Bonus B15, the Export to Excel flow from the Game History screen: the games shown (level filter applied) are
 * written where the player chooses, a ".csv" is added when missing, replacing a file asks first, cancelling
 * writes nothing, and a failure is reported without stopping the program. The save dialog is replaced by a
 * scripted answer; the window is never shown.
 *
 * <p>Owner: Rakan Ziyan.
 */
class HistoryExportFlowTest {

    @TempDir
    Path temp;

    private NavigationController nav;
    private final List<String> suggested = new ArrayList<>();
    private Path answer;

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: NavigationController owns a JFrame");
        Path file = temp.resolve("data").resolve("Game.csv");
        Files.createDirectories(file.getParent());
        Files.writeString(file, HistoryStore.HEADER + "\r\n"
                + "1,easy,01/12/2026;10:00:00,רכאן,Ben,,,00:12:00\r\n"
                + "2,hard,02/12/2026;10:00:00,Ann,Ben,Cid,,00:20:00\r\n"
                + "3,easy,03/12/2026;10:00:00,Ben,Ann,,,00:09:00\r\n", StandardCharsets.UTF_8);
        onEdt(() -> {
            nav = IsolatedNavigation.create();
            nav.setExitHandler(() -> { });
            nav.game().useHistory(new HistoryStore(file));
            nav.setExportChooser(name -> {
                suggested.add(name);
                return answer;
            });
            nav.showHistory();
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (nav != null) {
            onEdt(() -> {
                ModalOverlay.closeAll();
                nav.frame().dispose();
            });
        }
    }

    private static List<String> rows(Path file) throws Exception {
        String text = Files.readString(file, StandardCharsets.UTF_8);
        assertTrue(text.startsWith(HistoryExporter.BOM), "the export starts with the byte order mark");
        List<String> lines = new ArrayList<>(List.of(text.substring(1).split("\r\n")));
        lines.remove(0);
        return lines;
    }

    @Test
    @DisplayName("B15: Export writes the games shown, newest first, and says where the file is")
    void exportsTheGamesShown() throws Exception {
        answer = temp.resolve("out.csv");
        onEdt(() -> {
            click(nav.historyView(), "history.export");
            assertTrue(suggested.get(0).matches("Sharks_history_\\d\\d-\\d\\d-\\d{4}\\.csv"), suggested.get(0));
            ConfirmDialog done = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            assertTrue(texts(done).contains("3 games were saved to " + answer.toAbsolutePath()), texts(done));
        });
        List<String> rows = rows(answer);
        assertEquals(3, rows.size());
        assertTrue(rows.get(0).startsWith("3,Easy,"), "newest first, as on the screen: " + rows);
        assertTrue(rows.get(2).contains("רכאן"), "Hebrew is kept: " + rows);
    }

    @Test
    @DisplayName("B15: the level filter applies: only the Hard game is exported")
    void filterApplies() throws Exception {
        answer = temp.resolve("hard.csv");
        onEdt(() -> {
            click(nav.historyView(), "history.filter.hard");
            click(nav.historyView(), "history.export");
            assertTrue(texts(ModalOverlay.top().card()).contains("1 game was saved"));
        });
        List<String> rows = rows(answer);
        assertEquals(1, rows.size());
        assertTrue(rows.get(0).startsWith("2,Hard,"));
    }

    @Test
    @DisplayName("B15: a name typed without .csv gets it")
    void csvIsAdded() throws Exception {
        answer = temp.resolve("my history");
        onEdt(() -> click(nav.historyView(), "history.export"));
        assertTrue(Files.exists(temp.resolve("my history.csv")));
        assertFalse(Files.exists(answer));
    }

    @Test
    @DisplayName("B15: Cancel in the save dialog writes nothing and shows nothing")
    void cancelWritesNothing() throws Exception {
        answer = null;
        onEdt(() -> {
            click(nav.historyView(), "history.export");
            assertNull(ModalOverlay.top());
        });
        try (var files = Files.list(temp)) {
            assertEquals(List.of(temp.resolve("data")), files.toList());
        }
    }

    @Test
    @DisplayName("B15: replacing a file asks first; Cancel keeps it, Replace writes it")
    void replacingAsksFirst() throws Exception {
        answer = temp.resolve("old.csv");
        Files.writeString(answer, "keep me");
        onEdt(() -> {
            click(nav.historyView(), "history.export");
            ConfirmDialog ask = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            assertTrue(texts(ask).contains("old.csv already exists"));
            ask.cancelButton().doClick();
        });
        assertEquals("keep me", Files.readString(answer));
        onEdt(() -> {
            click(nav.historyView(), "history.export");
            ((ConfirmDialog) ModalOverlay.top().card()).confirmButton().doClick();
            assertTrue(texts(ModalOverlay.top().card()).contains("3 games were saved"));
        });
        assertEquals(3, rows(answer).size());
    }

    @Test
    @DisplayName("B15, NFR-11: a file that cannot be written is reported and the program goes on")
    void failureIsReported() throws Exception {
        answer = temp.resolve("no such folder").resolve("x.csv");
        onEdt(() -> {
            click(nav.historyView(), "history.export");
            ConfirmDialog report = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            assertTrue(texts(report).contains("could not be saved"), texts(report));
            report.confirmButton().doClick();
            assertEquals(NavigationController.HISTORY, nav.currentScreen());
        });
    }

    @Test
    @DisplayName("B15: with no games shown the Export button is off, and an export says there is nothing")
    void nothingToExport() throws Exception {
        onEdt(() -> {
            click(nav.historyView(), "history.filter.medium");
            AbstractButton export = (AbstractButton) find(nav.historyView(), "history.export");
            assertFalse(export.isEnabled());
            nav.exportHistory();
            assertTrue(texts(ModalOverlay.top().card()).contains("There are no games to export."));
            assertTrue(suggested.isEmpty(), "the save dialog is not opened");
            click(nav.historyView(), "history.filter.all");
            assertTrue(export.isEnabled());
        });
    }

    // ------------------------------------------------------------------ helpers

    private static void click(Container root, String name) {
        Component c = find(root, name);
        assertNotNull(c, "no component named " + name);
        ((AbstractButton) c).doClick();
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

    private static String texts(Container root) {
        StringBuilder sb = new StringBuilder();
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel l && l.getText() != null) {
                sb.append(l.getText().replaceAll("<[^>]+>", "")).append(' ');
            }
            if (c instanceof Container k) {
                sb.append(texts(k));
            }
        }
        return sb.toString();
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }

    private static void onEdt(ThrowingRunnable body) throws Exception {
        Throwable[] failure = new Throwable[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    body.run();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            });
        } catch (InvocationTargetException e) {
            failure[0] = e.getCause();
        }
        if (failure[0] instanceof Exception e) {
            throw e;
        }
        if (failure[0] instanceof Error e) {
            throw e;
        }
    }
}
