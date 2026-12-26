package View;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

import View.components.CustomButton;
import View.components.Icons;
import View.components.Theme;
import View.components.UiKit;
import View.ocean.GlassPanel;
import View.ocean.OceanBackdrop;
import View.ocean.OceanButton;
import View.ocean.OceanChip;
import View.ocean.OceanNotice;
import View.ocean.OceanStyle;
import View.ocean.OceanTable;
import Model.Difficulty;
import Model.Question;
import Model.QuestionBank;
import java.util.ArrayList;

/**
 * Question management (T3-04, FR-56..FR-62): the table, add, edit, delete, the level filter and log out.
 *
 * <p>Based on Rakan's Assignment 3 prototype ({@code Assignment3_Prototype/src/view}). Changed for Iteration 3:
 * the screen holds no data source of its own; {@link Controller.QuestionManagementController} gives it the
 * questions ({@link #showQuestions}) and does every change through the repository (NFR-08).
 */
public class QuestionManagementView extends OceanBackdrop implements ScreenView {

    private static final String[] COLUMNS = {"ID", "Question", "Difficulty", "Correct Answer"};

    private List<Question> all = List.of();
    private final QuestionModel model = new QuestionModel();
    private final JTable table = new JTable(model);
    private final CustomButton add = new OceanButton("Add Question", Icons.Type.PLUS, OceanButton.Kind.GOLD);
    private final CustomButton edit = new OceanButton("Edit", Icons.Type.EDIT, OceanButton.Kind.GLASS);
    private final CustomButton delete = new OceanButton("Delete", Icons.Type.TRASH, OceanButton.Kind.GLASS);
    private final CustomButton changePassword = new OceanButton("Change Password", Icons.Type.LOCK,
            OceanButton.Kind.GLASS);
    private final CustomButton logout = new OceanButton("Log Out", Icons.Type.EXIT, OceanButton.Kind.GLASS);
    private final JLabel stats = UiKit.label(" ", Theme.font(Font.PLAIN, 13.5f), OceanStyle.MUTED);
    private final JLabel hint = UiKit.label("Double-click a row, or press Enter on it, to edit",
            Theme.font(Font.PLAIN, 13.5f), OceanStyle.MUTED);
    private final OceanNotice message = new OceanNotice(OceanNotice.Kind.OK, 13.5f);
    private final CardLayout cards = new CardLayout();
    private final JPanel tableArea = new JPanel(cards);
    private final JLabel emptyText = UiKit.label(" ", Theme.font(Font.BOLD, 17f), OceanStyle.TEXT);
    private Difficulty filter;
    private final java.util.Map<Difficulty, OceanChip> filterChips = new java.util.HashMap<>();
    private Runnable onChangePassword;

    public QuestionManagementView() {
        super(new BorderLayout(0, 14), Scene.DEEP);
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        changePassword.setName("questions.changePassword");
        changePassword.setToolTipText("Change the administrator password (FR-55)");
        logout.setName("questions.logout");
        logout.setToolTipText("End the administrator session and return to the main menu");
        add(OceanStyle.header(null, "Question Management",
                "Signed in as administrator. Changes apply from the next game.", accountActions()),
                BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setOpaque(false);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        actions.setOpaque(false);
        add.setName("questions.add");
        edit.setName("questions.edit");
        delete.setName("questions.delete");
        actions.add(add);
        actions.add(UiKit.hgap(10));
        actions.add(edit);
        actions.add(UiKit.hgap(10));
        actions.add(delete);
        toolbar.add(actions, BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        filters.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        addFilter(filters, group, "All", null, true);
        for (Difficulty d : Difficulty.values()) {
            addFilter(filters, group, d.label(), d, false);
        }
        toolbar.add(filters, BorderLayout.EAST);
        // The message has its own row under the toolbar, so a long one never runs over the level filter (NFR-23).
        message.setName("questions.message");
        JPanel top = new JPanel(new BorderLayout(0, 8));
        top.setOpaque(false);
        top.add(toolbar, BorderLayout.NORTH);
        top.add(message, BorderLayout.SOUTH);
        center.add(top, BorderLayout.NORTH);

        OceanTable.style(table);
        table.setName("questions.table");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths = {70, 560, 110, 260};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        OceanTable.keepWhole(table, 0, 2);
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        GlassPanel card = new GlassPanel(new BorderLayout(), false);
        card.setPadding(6, 6, 8, 6);
        emptyText.setName("questions.empty");
        tableArea.setOpaque(false);
        tableArea.add(OceanTable.scroll(table), "table");
        tableArea.add(OceanStyle.emptyState(emptyText), "empty");
        card.add(tableArea, BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        stats.setName("questions.stats");
        hint.setName("questions.hint");
        add(new Footer(stats, hint), BorderLayout.SOUTH);
        updateButtons();
    }

    private void addFilter(JPanel panel, ButtonGroup group, String label, Difficulty level, boolean selected) {
        OceanChip chip = new OceanChip(label, level);
        chip.setName("questions.filter." + (level == null ? "all" : level.name().toLowerCase()));
        chip.setSelected(selected);
        chip.addActionListener(e -> setFilter(level));
        filterChips.put(level, chip);
        group.add(chip);
        panel.add(UiKit.hgap(8));
        panel.add(chip);
    }

    public void setActions(Runnable onAdd, Consumer<Question> onEdit, Consumer<Question> onDelete, Runnable onLogout) {
        add.addActionListener(e -> onAdd.run());
        edit.addActionListener(e -> {
            Question q = selectedQuestion();
            if (q != null) {
                onEdit.accept(q);
            }
        });
        delete.addActionListener(e -> {
            Question q = selectedQuestion();
            if (q != null) {
                onDelete.accept(q);
            }
        });
        logout.addActionListener(e -> onLogout.run());
        changePassword.addActionListener(e -> {
            if (onChangePassword != null) {
                onChangePassword.run();
            }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selectedQuestion() != null) {
                    onEdit.accept(selectedQuestion());
                }
            }
        });
        // The keyboard does what the mouse does: Enter edits the selected row and Delete asks to delete it.
        rowKey(KeyEvent.VK_ENTER, edit);
        rowKey(KeyEvent.VK_DELETE, delete);
    }

    private void rowKey(int key, CustomButton button) {
        String name = "questions.row." + key;
        table.getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
        table.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                button.doClick();
            }
        });
    }

    /** Action of the Change Password button (FR-55). */
    public void setChangePasswordAction(Runnable action) {
        onChangePassword = action;
    }

    private JPanel accountActions() {
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        actions.setOpaque(false);
        actions.add(changePassword);
        actions.add(UiKit.hgap(10));
        actions.add(logout);
        return actions;
    }

    public void setFilter(Difficulty level) {
        filter = level;
        filterChips.get(level).setSelected(true);
        refresh();
    }

    /** Shows {@code questions} (FR-57), through the current level filter (FR-62). */
    public void showQuestions(List<Question> questions) {
        all = List.copyOf(questions);
        refresh();
    }

    /** @return the level the table is filtered by, or null for all levels */
    public Difficulty filter() {
        return filter;
    }

    private void refresh() {
        Question selected = selectedQuestion();
        List<Question> rows = new ArrayList<>();
        for (Question q : all) {
            if (filter == null || q.level() == filter) {
                rows.add(q);
            }
        }
        model.setRows(rows);
        emptyText.setText(filter == null || all.isEmpty() ? "No questions to show."
                : "No " + filter.label() + " questions to show.");
        cards.show(tableArea, rows.isEmpty() ? "empty" : "table");
        if (selected != null) {
            select(selected.id());
        }
        stats.setText(all.size() + " questions in the bank  •  Easy " + count(Difficulty.EASY)
                + "  •  Medium " + count(Difficulty.MEDIUM) + "  •  Hard " + count(Difficulty.HARD)
                + "  •  at least " + QuestionBank.MINIMUM_QUESTIONS + " must remain");
        updateButtons();
    }

    private long count(Difficulty level) {
        return all.stream().filter(q -> q.level() == level).count();
    }

    /** Selects the row of the question with this id, if it is shown. */
    public void select(String id) {
        int row = -1;
        for (int i = 0; i < model.rows.size(); i++) {
            if (model.rows.get(i).id().equals(id)) {
                row = i;
            }
        }
        if (row >= 0) {
            table.setRowSelectionInterval(row, row);
            table.scrollRectToVisible(table.getCellRect(row, 0, true));
        }
    }

    public Question selectedQuestion() {
        int row = table.getSelectedRow();
        return row >= 0 && row < model.rows.size() ? model.rows.get(row) : null;
    }

    /** Short confirmation text next to the toolbar, e.g. "Question Q-037 added". */
    public void showMessage(String text) {
        message.setKind(OceanNotice.Kind.OK);
        message.setText(text);
    }

    /** A problem in the same place, in red, e.g. when the file could not be written (NFR-11). */
    public void showProblem(String text) {
        message.setKind(OceanNotice.Kind.PROBLEM);
        message.setText(text);
    }

    /** @return the text shown next to the toolbar, or a blank */
    public String messageText() {
        return message.getText();
    }

    public JTable table() {
        return table;
    }

    private void updateButtons() {
        boolean has = selectedQuestion() != null;
        edit.setEnabled(has);
        delete.setEnabled(has);
    }

    @Override
    public void onShow() {
        message.setText(" ");
    }

    /** Two labels at the ends of one line, or one under the other when the window is too narrow for both (NFR-23). */
    private static final class Footer extends JPanel {
        private static final int GAP = 24;
        private final JLabel start;
        private final JLabel end;

        Footer(JLabel start, JLabel end) {
            super(null);
            this.start = start;
            this.end = end;
            setOpaque(false);
            add(start);
            add(end);
        }

        private boolean oneLine() {
            return start.getPreferredSize().width + GAP + end.getPreferredSize().width <= getWidth();
        }

        /** BorderLayout sets the width before it asks for the height, so the height can follow from the width. */
        @Override
        public Dimension getPreferredSize() {
            Dimension a = start.getPreferredSize();
            Dimension b = end.getPreferredSize();
            return new Dimension(a.width + GAP + b.width,
                    oneLine() ? Math.max(a.height, b.height) : a.height + b.height);
        }

        @Override
        public void doLayout() {
            Dimension a = start.getPreferredSize();
            Dimension b = end.getPreferredSize();
            start.setBounds(0, 0, Math.min(a.width, getWidth()), a.height);
            if (oneLine()) {
                end.setBounds(getWidth() - b.width, 0, b.width, b.height);
            } else {
                end.setBounds(0, a.height, Math.min(b.width, getWidth()), b.height);
            }
        }
    }

    private static final class QuestionModel extends AbstractTableModel {
        private List<Question> rows = List.of();

        void setRows(List<Question> rows) {
            this.rows = List.copyOf(rows);
            fireTableDataChanged();
        }

        @Override
        public int getRowCount() {
            return rows.size();
        }

        @Override
        public int getColumnCount() {
            return COLUMNS.length;
        }

        @Override
        public String getColumnName(int column) {
            return COLUMNS[column];
        }

        @Override
        public Class<?> getColumnClass(int column) {
            return column == 2 ? Difficulty.class : Object.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            Question q = rows.get(row);
            return switch (column) {
                case 0 -> q.id();
                case 1 -> q.text();
                case 2 -> q.level();
                default -> (char) ('A' + q.correctIndex()) + ". " + q.correctAnswer();
            };
        }
    }
}
