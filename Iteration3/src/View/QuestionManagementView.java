package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.ButtonGroup;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.AbstractTableModel;

import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.GradientBackground;
import View.components.Icons;
import View.components.StyledTable;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;
import Model.AnswerStat;
import Model.Calibration;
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
public class QuestionManagementView extends GradientBackground implements ScreenView {

    private static final String[] COLUMNS = {"ID", "Question", "Difficulty", "Correct Answer", "Answered Correctly"};

    private List<Question> all = List.of();
    private final QuestionModel model = new QuestionModel();
    /** Bonus B3: a row with a review suggestion explains it in its tooltip. */
    private final JTable table = new JTable(model) {
        @Override
        public String getToolTipText(java.awt.event.MouseEvent e) {
            int row = rowAtPoint(e.getPoint());
            String hint = row < 0 ? null : model.suggestion(row);
            return hint != null ? hint : super.getToolTipText(e);
        }
    };
    private final CustomButton add = new CustomButton("Add Question", Icons.get(Icons.Type.PLUS, 18, Color.WHITE),
            CustomButton.Variant.PRIMARY);
    private final CustomButton edit = new CustomButton("Edit", Icons.get(Icons.Type.EDIT, 17, Color.WHITE),
            CustomButton.Variant.LIGHT);
    private final CustomButton delete = new CustomButton("Delete", Icons.get(Icons.Type.TRASH, 17, Color.WHITE),
            CustomButton.Variant.LIGHT);
    private final CustomButton changePassword = new CustomButton("Change Password",
            Icons.get(Icons.Type.LOCK, 17, Color.WHITE), CustomButton.Variant.LIGHT);
    private final CustomButton logout = new CustomButton("Log Out", Icons.get(Icons.Type.EXIT, 18, Color.WHITE),
            CustomButton.Variant.LIGHT);
    private final JLabel stats = UiKit.label(" ", Theme.font(Font.PLAIN, 13.5f), Theme.TEXT_ON_DARK_MUTED);
    private static final Color OK = new Color(0x6EE7A5);
    private static final Color PROBLEM = new Color(0xFFB4B4);
    private final JLabel message = UiKit.label(" ", Theme.font(Font.BOLD, 14f), OK);
    private Difficulty filter;
    private Runnable onChangePassword;
    private Runnable onCoverage;
    private final CustomButton coverage = new CustomButton("Coverage", CustomButton.Variant.LIGHT);

    public QuestionManagementView() {
        super(new BorderLayout(0, 14));
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        changePassword.setName("questions.changePassword");
        changePassword.setToolTipText("Change the administrator password (FR-55)");
        logout.setName("questions.logout");
        logout.setToolTipText("End the administrator session and return to the main menu");
        add(UiKit.header(null, "Question Management",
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
        actions.add(UiKit.hgap(10));
        coverage.setName("questions.coverage");
        coverage.setToolTipText("Questions per course topic and level (Learning Loop)");
        coverage.addActionListener(e -> {
            if (onCoverage != null) {
                onCoverage.run();
            }
        });
        actions.add(coverage);
        actions.add(UiKit.hgap(16));
        message.setName("questions.message");
        actions.add(message);
        toolbar.add(actions, BorderLayout.WEST);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        filters.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        addFilter(filters, group, "All", null, true);
        for (Difficulty d : Difficulty.values()) {
            addFilter(filters, group, d.label(), d, false);
        }
        toolbar.add(filters, BorderLayout.EAST);
        center.add(toolbar, BorderLayout.NORTH);

        StyledTable.style(table);
        table.setName("questions.table");
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        int[] widths = {70, 500, 100, 230, 150};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
        table.getSelectionModel().addListSelectionListener(e -> updateButtons());
        CustomPanel card = new CustomPanel(new BorderLayout(), CustomPanel.Style.CARD);
        card.setPadding(6);
        card.add(StyledTable.scroll(table), BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        stats.setName("questions.stats");
        add(stats, BorderLayout.SOUTH);
        updateButtons();
    }

    private void addFilter(JPanel panel, ButtonGroup group, String label, Difficulty level, boolean selected) {
        ToggleChip chip = new ToggleChip(label, true);
        chip.setName("questions.filter." + (level == null ? "all" : level.name().toLowerCase()));
        chip.setSelected(selected);
        if (level != null) {
            chip.setSelectedColor(Theme.level(level));
        }
        chip.addActionListener(e -> setFilter(level));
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
    }

    /** Action of the Coverage button (bonus B3). */
    public void setCoverageAction(Runnable action) {
        onCoverage = action;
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
        refresh();
    }

    /**
     * Bonus B3: shows how often each question was answered correctly, and marks the ones with a review
     * suggestion ({@link Calibration}). Questions missing from {@code stats} show "-".
     */
    public void showStatistics(Map<String, AnswerStat> stats) {
        model.setStats(stats);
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
        if (selected != null) {
            select(selected.id());
        }
        stats.setText(all.size() + " questions in the bank  •  Easy " + count(Difficulty.EASY)
                + "  •  Medium " + count(Difficulty.MEDIUM) + "  •  Hard " + count(Difficulty.HARD)
                + "  •  at least " + QuestionBank.MINIMUM_QUESTIONS + " must remain  •  double-click a row to edit");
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
        message.setForeground(OK);
        message.setText(text);
    }

    /** A problem in the same place, in red, e.g. when the file could not be written (NFR-11). */
    public void showProblem(String text) {
        message.setForeground(PROBLEM);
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

    private static final class QuestionModel extends AbstractTableModel {
        private List<Question> rows = List.of();
        private Map<String, AnswerStat> stats = Map.of();

        void setStats(Map<String, AnswerStat> newStats) {
            stats = Map.copyOf(newStats);
            fireTableDataChanged();
        }

        AnswerStat stat(int row) {
            return stats.getOrDefault(rows.get(row).id(), AnswerStat.NONE);
        }

        /** @return the review suggestion of the row, or null */
        String suggestion(int row) {
            return Calibration.suggestion(rows.get(row).level(), stat(row));
        }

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
                case 3 -> (char) ('A' + q.correctIndex()) + ". " + q.correctAnswer();
                default -> stat(row).summary() + (suggestion(row) != null ? "  - review" : "");
            };
        }
    }
}
