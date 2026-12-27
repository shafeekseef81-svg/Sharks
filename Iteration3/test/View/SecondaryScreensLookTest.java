package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.FocusListener;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.AbstractButton;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.CourseQuestions;
import Model.Difficulty;
import Model.GameRecord;
import Model.HistoryStore;
import Model.Question;
import Model.QuestionValidator;
import View.components.Icons;
import View.components.ModalOverlay;
import View.ocean.OceanButton;
import View.ocean.OceanField;
import View.ocean.OceanStyle;

/**
 * The Premium Ocean look of the secondary screens: readable colours, the keyboard, Hebrew and Arabic names, and
 * nothing cut off at the default and the smallest window. No window is created.
 */
class SecondaryScreensLookTest {

    private static final int[][] SIZES = {{1264, 721}, {1006, 593}};
    private static final List<GameRecord> GAMES = List.of(
            game(1, Difficulty.EASY, "נועה", "محمد", "", ""),
            game(2, Difficulty.HARD, "محمد", "שפיק", "Rakan", "ليلى"));

    private static GameRecord game(int id, Difficulty level, String... places) {
        return new GameRecord(id, level, LocalDateTime.of(2026, 12, 24, 10, id), List.of(places), "00:12:30");
    }

    @Test
    @DisplayName("NFR-24: every text colour has a contrast of at least 4.5:1 on the lightest glass; gold carries navy")
    void textColoursAreReadable() {
        Color glass = new Color(12, 36, 68);
        for (Color c : new Color[] {OceanStyle.TEXT, OceanStyle.MUTED, OceanStyle.AQUA, OceanStyle.GOLD, OceanStyle.OK,
                OceanStyle.PROBLEM, OceanStyle.level(Difficulty.EASY), OceanStyle.level(Difficulty.MEDIUM),
                OceanStyle.level(Difficulty.HARD)}) {
            assertTrue(contrast(c, glass) >= 4.5, c + " has only " + contrast(c, glass));
        }
        assertTrue(contrast(OceanStyle.NAVY, new Color(0xE3A008)) >= 4.5, "navy on the darkest gold");
    }

    @Test
    @DisplayName("NFR-23: on History, Statistics and Question Management no label is cut off at either window size")
    void noLabelIsCutOff() {
        onEdt(() -> {
            GameHistoryView history = new GameHistoryView();
            history.setSource(() -> new HistoryStore.Contents(GAMES, List.of(2, 3, 5, 8, 13, 21)));
            history.onShow();
            StatisticsView statistics = new StatisticsView();
            statistics.setSource(() -> new HistoryStore.Contents(GAMES, List.of(2, 3, 5, 8, 13, 21)));
            statistics.onShow();
            QuestionManagementView questions = new QuestionManagementView();
            questions.showQuestions(CourseQuestions.all());
            List<String> cut = new ArrayList<>();
            for (JComponent view : new JComponent[] {history, statistics, questions, new AdminLoginView()}) {
                for (int[] size : SIZES) {
                    layoutAt(view, size[0], size[1]);
                    for (Component c : all(view)) {
                        if ((c instanceof JLabel || c instanceof AbstractButton) && c.getWidth() > 0 && c.isVisible()) {
                            if (c.getPreferredSize().width > c.getWidth()) {
                                cut.add(view.getClass().getSimpleName() + " " + size[0] + ": " + c.getName()
                                        + " needs " + c.getPreferredSize().width + " px, has " + c.getWidth());
                            }
                        }
                    }
                }
            }
            assertEquals(List.of(), cut);
        });
    }

    @Test
    @DisplayName("Hebrew and Arabic names can be drawn by the table fonts, for the winner too")
    void rightToLeftNames() {
        onEdt(() -> {
            GameHistoryView view = new GameHistoryView();
            view.setSource(() -> new HistoryStore.Contents(GAMES, List.of()));
            view.onShow();
            JTable t = view.table();
            for (int row = 0; row < t.getRowCount(); row++) {
                for (int column = 3; column < 7; column++) {
                    JLabel cell = (JLabel) t.prepareRenderer(t.getCellRenderer(row, column), row, column);
                    assertEquals(-1, cell.getFont().canDisplayUpTo(cell.getText()), cell.getText());
                }
            }
            JLabel winner = (JLabel) t.prepareRenderer(t.getCellRenderer(0, 3), 0, 3);
            assertNotNull(winner.getIcon(), "the first place has a trophy, not only a colour");
        });
    }

    @Test
    @DisplayName("Keyboard: Tab leaves a table, Enter edits the selected question and Delete asks to delete it")
    void theQuestionTableWorksFromTheKeyboard() {
        onEdt(() -> {
            QuestionManagementView view = new QuestionManagementView();
            view.showQuestions(CourseQuestions.all());
            List<Question> edited = new ArrayList<>();
            List<Question> deleted = new ArrayList<>();
            view.setActions(() -> { }, edited::add, deleted::add, () -> { });
            JTable t = view.table();
            assertTrue(t.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS)
                    .contains(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0)));
            press(t, KeyEvent.VK_ENTER, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
            assertTrue(edited.isEmpty(), "nothing is selected, so nothing opens");
            view.select("Q-004");
            press(t, KeyEvent.VK_ENTER, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
            press(t, KeyEvent.VK_DELETE, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
            assertEquals("Q-004", edited.get(0).id());
            assertEquals("Q-004", deleted.get(0).id());
        });
    }

    @Test
    @DisplayName("Keyboard: Enter presses the focused button once, and a disabled button not at all")
    void enterPressesTheButton() {
        onEdt(() -> {
            AtomicInteger pressed = new AtomicInteger();
            OceanButton button = new OceanButton("Save", Icons.Type.CHECK, OceanButton.Kind.GOLD);
            button.addActionListener(e -> pressed.incrementAndGet());
            press(button, KeyEvent.VK_ENTER, JComponent.WHEN_FOCUSED);
            assertEquals(1, pressed.get());
            button.setEnabled(false);
            press(button, KeyEvent.VK_ENTER, JComponent.WHEN_FOCUSED);
            assertEquals(1, pressed.get());
        });
    }

    @Test
    @DisplayName("How to Play: each jump button brings its section to the top, and Page Down scrolls")
    void howToPlayNavigation() {
        onEdt(() -> {
            HowToPlayView view = new HowToPlayView();
            layoutAt(view, SIZES[1][0], SIZES[1][1]);
            layoutAt(view, SIZES[1][0], SIZES[1][1]);
            JScrollPane page = (JScrollPane) find(view, "howto.scroll");
            press(view, KeyEvent.VK_PAGE_DOWN, JComponent.WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
            assertNotEquals(0, page.getVerticalScrollBar().getValue());
            int last = -1;
            for (String part : new String[] {"goal", "turn", "squares", "levels"}) {
                ((AbstractButton) find(view, "howto.jump." + part)).doClick();
                int at = page.getVerticalScrollBar().getValue();
                assertTrue(at > last, part + " is below the section before it");
                last = at;
            }
            assertNotNull(find(view, "howto.jump.keys"));
        });
    }

    @Test
    @DisplayName("NFR-23: IDs, dates, times and levels are never cut in the smallest window, also with a wider font")
    void theShortColumnsStayWhole() {
        onEdt(() -> {
            for (float wider : new float[] {1f, 1.2f}) {   // the Linux fonts are up to 1.2 times as wide as Segoe UI
                GameHistoryView history = new GameHistoryView();
                JTable games = history.table();
                games.setFont(games.getFont().deriveFont(games.getFont().getSize2D() * wider));
                history.setSource(() -> new HistoryStore.Contents(GAMES, List.of()));
                history.onShow();
                layoutAt(history, SIZES[1][0], SIZES[1][1]);
                assertWhole(games, 0, 1, 2, 7);
                QuestionManagementView questions = new QuestionManagementView();
                JTable bank = questions.table();
                bank.setFont(bank.getFont().deriveFont(bank.getFont().getSize2D() * wider));
                questions.showQuestions(CourseQuestions.all());
                layoutAt(questions, SIZES[1][0], SIZES[1][1]);
                assertWhole(bank, 0, 2);
            }
        });
    }

    private static void assertWhole(JTable t, int... columns) {
        for (int column : columns) {
            int width = t.getColumnModel().getColumn(column).getWidth();
            Component header = t.getTableHeader().getDefaultRenderer()
                    .getTableCellRendererComponent(t, t.getColumnName(column), false, false, -1, column);
            assertTrue(header.getPreferredSize().width <= width, "header " + t.getColumnName(column) + " needs "
                    + header.getPreferredSize().width + " px, has " + width);
            for (int row = 0; row < t.getRowCount(); row++) {
                int needs = t.prepareRenderer(t.getCellRenderer(row, column), row, column).getPreferredSize().width;
                assertTrue(needs > 0 && needs <= width, t.getColumnName(column) + " " + t.getValueAt(row, column)
                        + " needs " + needs + " px, has " + width);
            }
        }
        assertTrue(t.getWidth() <= t.getParent().getWidth(), "the table is not wider than its card");
    }

    @Test
    @DisplayName("NFR-23: a title too long for its card continues on a second line")
    void aLongDialogTitleWraps() {
        onEdt(() -> {
            for (String title : new String[] {"This question cannot be deleted",
                    "This question cannot be deleted from the question bank"}) {
                ConfirmDialog card = new OceanConfirmDialog(title, "The reason.", "OK", null, false, Icons.Type.INFO,
                        () -> { }, () -> { });
                layoutAt(card, card.getPreferredSize().width, card.getPreferredSize().height);
                for (Component c : all(card)) {
                    if (c instanceof JLabel) {
                        assertTrue(c.getPreferredSize().width <= c.getWidth() && c.getPreferredSize().height <= c.getHeight(),
                                "\"" + title + "\" needs " + c.getPreferredSize() + ", has " + c.getSize());
                    }
                }
            }
        });
    }

    @Test
    @DisplayName("NFR-23: the line under the question table becomes two lines when its font is too wide for one")
    void theQuestionFooterReflows() {
        onEdt(() -> {
            QuestionManagementView view = new QuestionManagementView();
            view.showQuestions(CourseQuestions.all());
            JLabel stats = (JLabel) find(view, "questions.stats");
            JLabel hint = (JLabel) find(view, "questions.hint");
            layoutAt(view, 1900, 900);
            assertEquals(stats.getY(), hint.getY(), "one line in a wide window");
            // Fonts differ between systems; 1.4 times is far wider than the Linux fonts are.
            for (JLabel label : new JLabel[] {stats, hint}) {
                label.setFont(label.getFont().deriveFont(label.getFont().getSize2D() * 1.4f));
            }
            layoutAt(view, SIZES[1][0], SIZES[1][1]);
            assertTrue(hint.getY() >= stats.getY() + stats.getHeight(), "the hint moves under the numbers");
            for (JLabel label : new JLabel[] {stats, hint}) {
                assertTrue(label.getPreferredSize().width <= label.getWidth(), label.getName() + " is cut off");
                assertEquals(label.getSize(), label.getVisibleRect().getSize(), label.getName() + " is not in view");
            }
        });
    }

    @Test
    @DisplayName("Keyboard: Tab and Shift+Tab leave the question text instead of typing a tab into the question")
    void tabLeavesTheQuestionText() {
        onEdt(() -> {
            QuestionFormDialog form = new QuestionFormDialog(null, d -> { }, () -> { });
            Component text = find(form, "form.text");
            assertTrue(text.getFocusTraversalKeys(KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS)
                    .contains(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, 0)), "Tab goes to the next field");
            assertTrue(text.getFocusTraversalKeys(KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS)
                    .contains(KeyStroke.getKeyStroke(KeyEvent.VK_TAB, InputEvent.SHIFT_DOWN_MASK)), "Shift+Tab goes back");
        });
    }

    @Test
    @DisplayName("NFR-23: Change Password asks for more room when a message appears, so its buttons stay in view")
    void theChangePasswordCardGrowsWithItsMessage() {
        onEdt(() -> {
            JLayeredPane window = new JLayeredPane();
            window.setSize(SIZES[1][0], SIZES[1][1]);
            ChangePasswordDialog card = new ChangePasswordDialog(() -> { }, () -> { });
            ModalOverlay overlay = ModalOverlay.show(window, card);
            RepaintManager usual = RepaintManager.currentManager(window);
            List<Component> laidOutAgain = new ArrayList<>();
            RepaintManager.setCurrentManager(new RepaintManager() {
                @Override
                public void addInvalidComponent(JComponent c) {
                    laidOutAgain.add(c);
                }
            });
            try {
                layoutTree(window);
                card.showProblem("The new password and its repetition are not the same.");
                // The card is in a scroll pane, which keeps a request of the card to itself.
                assertTrue(laidOutAgain.contains(overlay), "the overlay gives the card its new height");
                layoutTree(window);
                layoutTree(window);
                for (String name : new String[] {"password.save", "password.cancel", "password.message"}) {
                    JComponent c = (JComponent) find(card, name);
                    assertEquals(c.getSize(), c.getVisibleRect().getSize(), name + " is not fully in view");
                }
            } finally {
                RepaintManager.setCurrentManager(usual);
                overlay.close();
            }
        });
    }

    @Test
    @DisplayName("NFR-23: a long file path in a message is broken into lines, whole and in order")
    void aLongPathInAMessageIsNotCutOff() {
        onEdt(() -> {
            for (String path : new String[] {"C:\\Users\\Shafeek\\OneDrive\\Documents\\Sharks_history_27-12-2026.csv",
                "/home/shafeek/university/software-engineering/games/Sharks_history_27-12-2026.csv", "W".repeat(90)}) {
                String message = "1 game was saved to " + path + ". Open it with Excel.";
                OceanConfirmDialog dialog = new OceanConfirmDialog("Export to Excel", message, "OK", null, false,
                        Icons.Type.CHECK, () -> { }, () -> { });
                layoutAt(dialog, dialog.getPreferredSize().width, dialog.getPreferredSize().height);
                JLabel text = (JLabel) all(dialog).stream()
                        .filter(c -> c instanceof JLabel l && l.getText().contains("saved")).findFirst().orElseThrow();
                assertTrue(text.getPreferredSize().width <= text.getWidth(), path + " is cut off: needs "
                        + text.getPreferredSize().width + ", has " + text.getWidth());
                assertEquals(message, text.getText().replaceAll("<[^>]*>", ""), "nothing is lost or added");
            }
        });
    }

    @Test
    @DisplayName("NFR-23: in the smallest window, Save and Cancel stay in view with every message showing")
    void theQuestionFormKeepsItsButtonsInView() {
        onEdt(() -> {
            JLayeredPane window = new JLayeredPane();
            window.setSize(SIZES[1][0], SIZES[1][1]);
            QuestionFormDialog form = new QuestionFormDialog(null, d -> { }, () -> { });
            ModalOverlay overlay = ModalOverlay.show(window, form);
            try {
                form.showValidation(QuestionValidator.validate("", new String[4], -1, null));
                form.showProblem("The question could not be saved. Your text is still in the form; try again.");
                layoutTree(window);
                layoutTree(window);
                for (String name : new String[] {"form.save", "form.cancel", "form.problem", "form.level.easy"}) {
                    JComponent c = (JComponent) find(form, name);
                    assertEquals(c.getSize(), c.getVisibleRect().getSize(), name + " is not fully in view");
                }
                for (Component c : all(form)) {
                    assertFalse(c instanceof JButton && c.getName() == null && c.isFocusable(), "an invisible Tab stop");
                }
                for (String name : new String[] {"form.answer.3", "form.answer.0", "form.answer.3"}) {
                    JComponent field = (JComponent) find(form, name);
                    for (FocusListener l : field.getFocusListeners()) {
                        l.focusGained(new FocusEvent(field, FocusEvent.FOCUS_GAINED));
                    }
                    assertEquals(field.getSize(), field.getVisibleRect().getSize(), name + " comes into view on Tab");
                }
            } finally {
                overlay.close();
            }
        });
    }

    @Test
    @DisplayName("Question Management says so when it has no questions to show")
    void emptyQuestionTable() {
        onEdt(() -> {
            QuestionManagementView view = new QuestionManagementView();
            view.showQuestions(List.of());
            JLabel empty = (JLabel) find(view, "questions.empty");
            assertEquals("No questions to show.", empty.getText());
            assertTrue(empty.getParent().getParent().isVisible());
            view.showQuestions(CourseQuestions.all());
            assertFalse(empty.getParent().getParent().isVisible(), "the table is back");
        });
    }

    @Test
    @DisplayName("A field paints its icon, and an error or a disabled field looks different")
    void fieldsPaintTheirStates() {
        onEdt(() -> {
            BufferedImage plain = paint(new OceanField.Password("Password", null));
            OceanField.Password icon = new OceanField.Password("Password", Icons.Type.LOCK);
            int drawn = 0;
            BufferedImage withIcon = paint(icon);
            for (int y = 8; y < 34; y++) {
                for (int x = 13; x < 30; x++) {
                    drawn += new Color(withIcon.getRGB(x, y)).getBlue() > 150 ? 1 : 0;
                }
            }
            assertTrue(drawn > 20, "the lock is missing");
            assertFalse(same(plain, withIcon));
            icon.setError(true);
            BufferedImage error = paint(icon);
            assertFalse(same(withIcon, error));
            icon.setError(false);
            icon.setEnabled(false);
            assertFalse(same(withIcon, paint(icon)));
        });
    }

    // ------------------------------------------------------------------ helpers

    private static void press(JComponent c, int key, int condition) {
        Object name = c.getInputMap(condition).get(KeyStroke.getKeyStroke(key, 0));
        assertNotNull(name, "no action for this key");
        c.getActionMap().get(name).actionPerformed(new ActionEvent(c, ActionEvent.ACTION_PERFORMED, ""));
    }

    private static double contrast(Color a, Color b) {
        double la = luminance(a);
        double lb = luminance(b);
        return (Math.max(la, lb) + 0.05) / (Math.min(la, lb) + 0.05);
    }

    private static double luminance(Color c) {
        double[] v = new double[3];
        int[] rgb = {c.getRed(), c.getGreen(), c.getBlue()};
        for (int i = 0; i < 3; i++) {
            double s = rgb[i] / 255.0;
            v[i] = s <= 0.03928 ? s / 12.92 : Math.pow((s + 0.055) / 1.055, 2.4);
        }
        return 0.2126 * v[0] + 0.7152 * v[1] + 0.0722 * v[2];
    }

    private static BufferedImage paint(JComponent c) {
        c.setSize(260, 42);
        BufferedImage image = new BufferedImage(260, 42, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        c.paint(g);
        g.dispose();
        return image;
    }

    private static boolean same(BufferedImage a, BufferedImage b) {
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return false;
                }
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
            for (Component child : container.getComponents()) {
                layoutTree(child);
            }
        }
    }

    private static List<Component> all(Container root) {
        List<Component> list = new ArrayList<>();
        for (Component c : root.getComponents()) {
            list.add(c);
            if (c instanceof Container container) {
                list.addAll(all(container));
            }
        }
        return list;
    }

    private static Component find(Container root, String name) {
        return all(root).stream().filter(c -> name.equals(c.getName())).findFirst().orElse(null);
    }

    private static void onEdt(Runnable body) {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw new AssertionError(e.getCause());
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AssertionError(e);
        }
    }
}
