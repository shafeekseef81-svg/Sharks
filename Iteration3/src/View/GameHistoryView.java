package View;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.table.AbstractTableModel;

import Model.Difficulty;
import Model.GameHistoryQuery;
import Model.GameRecord;
import Model.HistoryStore;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.GradientBackground;
import View.components.Icons;
import View.components.StyledTable;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;

/**
 * The Game History screen: the completed games newest first (FR-49), with a level filter (FR-50). Its
 * columns are the fields of the history CSV template, in order (SRS 3.6, FR-63). Empty places are shown as a
 * light dash.
 *
 * <p>The screen does not read the history file itself. The controller gives it a {@link Source} (the history
 * store of T3-02), and the screen reads it again every time it is shown, so a game that has just ended is in
 * the list. If the source fails, the screen says so instead of stopping the program (NFR-11). If the file has
 * damaged rows, the store skips them and the screen says how many, and on which lines (NFR-12).
 *
 * <p>Owner: Shafeek Saif (Iteration 3, task T3-05). The layout follows the Assignment 3 prototype screen.
 */
public class GameHistoryView extends GradientBackground implements ScreenView {

    /** Where the screen reads the history from: {@code HistoryStore::load} in the game (T3-02). */
    @FunctionalInterface
    public interface Source {
        /**
         * @return the completed games, in any order, and the line numbers of the damaged rows that were skipped
         * @throws IOException if the history cannot be read
         */
        HistoryStore.Contents read() throws IOException;
    }

    private static final String[] COLUMNS = {"Game ID", "Difficulty", "Date & Time", "1st Place", "2nd Place",
            "3rd Place", "4th Place", "Duration"};
    private static final int[] WIDTHS = {80, 110, 175, 120, 120, 120, 120, 95};
    private static final String TABLE = "table";
    private static final String EMPTY = "empty";
    /** At most this many line numbers are listed in the damaged-rows notice; the rest are counted. */
    private static final int LINES_LISTED = 5;

    private final RecordTable model = new RecordTable();
    private final JTable table = new JTable(model);
    private final JLabel count = UiKit.label(" ", Theme.font(Font.BOLD, 14f), Theme.TEXT_ON_DARK_MUTED);
    private final JLabel emptyText = UiKit.label(" ", Theme.font(Font.BOLD, 16f), Theme.TEXT_MUTED);
    private final JLabel damagedText = UiKit.label(" ", Theme.font(Font.BOLD, 13f), Theme.GOLD);
    private final CardLayout cards = new CardLayout();
    private final JPanel tableArea = new JPanel(cards);
    private final Map<Difficulty, ToggleChip> levelChips = new EnumMap<>(Difficulty.class);
    private final ToggleChip allChip = new ToggleChip("All", true);
    private final CustomButton back = new CustomButton("Main Menu", Icons.get(Icons.Type.BACK, 18, Color.WHITE),
            CustomButton.Variant.LIGHT);
    private Source source = () -> new HistoryStore.Contents(List.of(), List.of());
    private GameHistoryQuery query = new GameHistoryQuery(List.of());
    private List<Integer> damagedLines = List.of();
    private boolean readFailed;
    private Difficulty filter;
    private Runnable backAction = () -> { };
    /** Bonus B14 (Rakan): opens the Statistics screen. */
    private final CustomButton statistics = new CustomButton("Statistics",
            Icons.get(Icons.Type.TROPHY, 18, Color.WHITE), CustomButton.Variant.LIGHT);
    private Runnable statisticsAction = () -> { };
    /** Bonus B15 (Rakan): writes the games shown to a CSV file for Excel. */
    private final CustomButton export = new CustomButton("Export to Excel",
            Icons.get(Icons.Type.LIST, 18, Color.WHITE), CustomButton.Variant.LIGHT);
    private Runnable exportAction = () -> { };

    public GameHistoryView() {
        super(new BorderLayout(0, 16));
        setName("history.screen");
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        back.setName("history.back");
        back.addActionListener(e -> backAction.run());
        add(UiKit.header(back, "Game History", "Completed games, newest first", null), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(toolbar(), BorderLayout.NORTH);

        StyledTable.style(table);
        table.setName("history.table");
        for (int i = 0; i < WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(WIDTHS[i]);
        }
        CustomPanel card = new CustomPanel(new BorderLayout(), CustomPanel.Style.CARD);
        card.setPadding(6);
        tableArea.setOpaque(false);
        tableArea.add(StyledTable.scroll(table), TABLE);
        tableArea.add(emptyState(), EMPTY);
        card.add(tableArea, BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // BorderLayout leaves out a hidden child, so the notice takes no room while there is nothing to report.
        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        damagedText.setName("history.damaged");
        damagedText.setIcon(Icons.get(Icons.Type.WARNING, 16, Theme.GOLD));
        damagedText.setIconTextGap(6);
        south.add(damagedText, BorderLayout.NORTH);
        south.add(UiKit.label("A game is saved here when it ends. A game that is left before it ends is not saved.",
                Theme.font(Font.PLAIN, 13f), Theme.TEXT_ON_DARK_MUTED), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        show(query);
    }

    private JComponent toolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filters.setOpaque(false);
        filters.add(UiKit.label("Filter by difficulty:  ", Theme.font(Font.BOLD, 14f), Color.WHITE));
        ButtonGroup group = new ButtonGroup();
        addChip(filters, group, allChip, null);
        for (Difficulty d : Difficulty.values()) {
            ToggleChip chip = new ToggleChip(d.label(), true);
            chip.setSelectedColor(Theme.level(d));
            levelChips.put(d, chip);
            addChip(filters, group, chip, d);
        }
        allChip.setSelected(true);
        bar.add(filters, BorderLayout.WEST);
        count.setName("history.count");
        // B14: the Statistics button sits after the game count.
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 14, 0));
        right.setOpaque(false);
        right.add(count);
        statistics.setName("history.statistics");
        statistics.setToolTipText("Hall of Fame: wins, podiums and the time of the games of each level");
        statistics.addActionListener(e -> statisticsAction.run());
        right.add(statistics);
        // B15: export the games shown (the level filter applies) to a file Excel opens with Hebrew intact.
        export.setName("history.export");
        export.setToolTipText("Save the games shown to a CSV file that Excel opens correctly, Hebrew names included");
        export.addActionListener(e -> exportAction.run());
        right.add(export);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    private void addChip(JPanel panel, ButtonGroup group, ToggleChip chip, Difficulty level) {
        chip.setName("history.filter." + (level == null ? "all" : level.name().toLowerCase()));
        chip.addActionListener(e -> setFilter(level));
        group.add(chip);
        panel.add(chip);
        panel.add(UiKit.hgap(8));
    }

    private JComponent emptyState() {
        JPanel empty = new JPanel(new GridBagLayout());
        empty.setOpaque(false);
        JPanel text = new JPanel();
        text.setOpaque(false);
        text.setLayout(new BoxLayout(text, BoxLayout.Y_AXIS));
        JLabel icon = new JLabel(Icons.get(Icons.Type.HISTORY, 40, new Color(0xA8B0C6)));
        icon.setAlignmentX(CENTER_ALIGNMENT);
        text.add(icon);
        text.add(UiKit.vgap(8));
        emptyText.setName("history.empty");
        emptyText.setAlignmentX(CENTER_ALIGNMENT);
        text.add(emptyText);
        empty.add(text);
        return empty;
    }

    // ------------------------------------------------------------------ controller API

    /**
     * Sets where the screen reads the completed games from (the history store, T3-02).
     *
     * @param source gives the completed games and the damaged rows; it is read every time the screen is shown
     */
    public void setSource(Source source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /** @param action what the Main Menu button does */
    public void setBackAction(Runnable action) {
        this.backAction = Objects.requireNonNull(action, "action");
    }

    /** @param action what the Statistics button does (bonus B14) */
    public void setStatisticsAction(Runnable action) {
        this.statisticsAction = Objects.requireNonNull(action, "action");
    }

    /** @param action what the Export to Excel button does (bonus B15) */
    public void setExportAction(Runnable action) {
        this.exportAction = Objects.requireNonNull(action, "action");
    }

    /** @return the games the table shows now, in its order: the chosen level, newest first (B15 exports these) */
    public List<GameRecord> shownGames() {
        return query.games(filter);
    }

    /** Reads the games again and shows them; the chosen level stays (FR-49, FR-50). */
    public void refresh() {
        GameHistoryQuery read;
        try {
            HistoryStore.Contents contents = source.read();
            read = new GameHistoryQuery(contents.games());
            damagedLines = contents.damagedLines();
            readFailed = false;
        } catch (IOException | RuntimeException e) {
            // NFR-11: a history that cannot be read must not stop the program; the screen says so instead.
            read = new GameHistoryQuery(List.of());
            damagedLines = List.of();
            readFailed = true;
        }
        show(read);
    }

    /**
     * Shows one level, or every level (FR-50), and selects its chip.
     *
     * @param level the level to show, or null for every level
     */
    public void setFilter(Difficulty level) {
        filter = level;
        (level == null ? allChip : levelChips.get(level)).setSelected(true);
        show(query);
    }

    /** @return the level shown, or null for every level */
    public Difficulty filter() {
        return filter;
    }

    /** @return the table of games */
    public JTable table() {
        return table;
    }

    @Override
    public void onShow() {
        refresh();
    }

    // ------------------------------------------------------------------ showing a query

    private void show(GameHistoryQuery q) {
        query = q;
        List<GameRecord> rows = q.games(filter);
        model.setRows(rows);
        int all = q.count(null);
        count.setText(filter == null ? games(all) : rows.size() + " of " + games(all));
        emptyText.setText(emptyMessage());
        cards.show(tableArea, rows.isEmpty() ? EMPTY : TABLE);
        export.setEnabled(!rows.isEmpty());     // B15: nothing to export
        damagedText.setText(damagedMessage(damagedLines));
        damagedText.setVisible(!damagedLines.isEmpty());
    }

    /**
     * NFR-12: the damaged rows the history store skipped, e.g. "2 damaged rows in the history file were
     * skipped (lines 4, 9)." Only the first {@value #LINES_LISTED} line numbers are listed.
     *
     * @param lines the 1-based line numbers of the damaged rows
     * @return the notice, or {@code " "} if there are none
     */
    static String damagedMessage(List<Integer> lines) {
        if (lines.isEmpty()) {
            return " ";
        }
        String listed = lines.stream().limit(LINES_LISTED).map(String::valueOf).collect(Collectors.joining(", "));
        if (lines.size() > LINES_LISTED) {
            listed += ", …";
        }
        return lines.size() == 1
                ? "1 damaged row in the history file was skipped (line " + listed + ")."
                : lines.size() + " damaged rows in the history file were skipped (lines " + listed + ").";
    }

    private String emptyMessage() {
        if (readFailed) {
            return "The game history could not be read.";
        }
        if (filter == null || query.isEmpty()) {
            return "No completed games yet.";
        }
        return "No completed " + filter.label() + " games yet.";
    }

    private static String games(int n) {
        return n + (n == 1 ? " game" : " games");
    }

    /** The table's rows: one completed game per row, in the columns of the CSV template (SRS 3.6). */
    private static final class RecordTable extends AbstractTableModel {
        private List<GameRecord> rows = List.of();

        void setRows(List<GameRecord> rows) {
            this.rows = rows;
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
            return column == 1 ? Difficulty.class : Object.class;
        }

        @Override
        public Object getValueAt(int row, int column) {
            GameRecord r = rows.get(row);
            return switch (column) {
                case 0 -> String.valueOf(r.gameId());
                case 1 -> r.difficulty();
                case 2 -> r.timestampText();
                case 7 -> r.duration();
                default -> r.place(column - 3);
            };
        }
    }
}
