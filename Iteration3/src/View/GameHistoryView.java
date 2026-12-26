package View;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import javax.swing.BorderFactory;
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
public class GameHistoryView extends OceanBackdrop implements ScreenView {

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
    private static final int[] WIDTHS = {80, 105, 175, 150, 120, 120, 120, 90};
    private static final String TABLE = "table";
    private static final String EMPTY = "empty";
    /** At most this many line numbers are listed in the damaged-rows notice; the rest are counted. */
    private static final int LINES_LISTED = 5;

    private final RecordTable model = new RecordTable();
    private final JTable table = new JTable(model);
    private final JLabel count = UiKit.label(" ", Theme.font(Font.BOLD, 14f), OceanStyle.MUTED);
    private final JLabel emptyText = UiKit.label(" ", Theme.font(Font.BOLD, 17f), OceanStyle.TEXT);
    private final JLabel damagedText = new OceanNotice(OceanNotice.Kind.WARNING, 13f);
    private final CardLayout cards = new CardLayout();
    private final JPanel tableArea = new JPanel(cards);
    private final Map<Difficulty, OceanChip> levelChips = new EnumMap<>(Difficulty.class);
    private final OceanChip allChip = new OceanChip("All", null);
    private final CustomButton back = new OceanButton("Main Menu", Icons.Type.BACK, OceanButton.Kind.GLASS);
    private Source source = () -> new HistoryStore.Contents(List.of(), List.of());
    private GameHistoryQuery query = new GameHistoryQuery(List.of());
    private List<Integer> damagedLines = List.of();
    private boolean readFailed;
    private Difficulty filter;
    private Runnable backAction = () -> { };
    /** Bonus B14 (Rakan): opens the Statistics screen. */
    private final CustomButton statistics = new OceanButton("Statistics", Icons.Type.TROPHY,
            OceanButton.Kind.GLASS);
    private Runnable statisticsAction = () -> { };
    /** Bonus B15 (Rakan): writes the games shown to a CSV file for Excel. */
    private final CustomButton export = new OceanButton("Export to Excel", Icons.Type.LIST,
            OceanButton.Kind.GLASS);
    private Runnable exportAction = () -> { };

    public GameHistoryView() {
        super(new BorderLayout(0, 18), Scene.DEEP);
        setName("history.screen");
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        back.setName("history.back");
        back.addActionListener(e -> backAction.run());
        add(OceanStyle.header(back, "Game History", "Completed games, newest first", actions()), BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        center.add(toolbar(), BorderLayout.NORTH);

        OceanTable.style(table);
        table.setName("history.table");
        for (int i = 0; i < WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(WIDTHS[i]);
        }
        table.getColumnModel().getColumn(3).setCellRenderer(new OceanTable.Cell(true));
        OceanTable.keepWhole(table, 0, 1, 2, 7);
        GlassPanel card = new GlassPanel(new BorderLayout(), false);
        card.setPadding(6, 6, 8, 6);
        tableArea.setOpaque(false);
        tableArea.add(OceanTable.scroll(table), TABLE);
        emptyText.setName("history.empty");
        tableArea.add(OceanStyle.emptyState(emptyText), EMPTY);
        card.add(tableArea, BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        // BorderLayout leaves out a hidden child, so the notice takes no room while there is nothing to report.
        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        damagedText.setName("history.damaged");
        south.add(damagedText, BorderLayout.NORTH);
        south.add(UiKit.label("A game is saved here when it ends. A game that is left before it ends is not saved.",
                Theme.font(Font.PLAIN, 13f), OceanStyle.MUTED), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        show(query);
    }

    private JComponent toolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filters.setOpaque(false);
        filters.add(UiKit.label("Filter by difficulty:  ", Theme.font(Font.BOLD, 14f), OceanStyle.TEXT));
        ButtonGroup group = new ButtonGroup();
        addChip(filters, group, allChip, null);
        for (Difficulty d : Difficulty.values()) {
            OceanChip chip = new OceanChip(d.label(), d);
            levelChips.put(d, chip);
            addChip(filters, group, chip, d);
        }
        allChip.setSelected(true);
        bar.add(filters, BorderLayout.WEST);
        count.setName("history.count");
        bar.add(count, BorderLayout.EAST);
        return bar;
    }

    /** The Statistics (B14) and Export to Excel (B15) buttons, at the right of the header. */
    private JComponent actions() {
        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        right.setOpaque(false);
        statistics.setName("history.statistics");
        statistics.setToolTipText("Hall of Fame: wins, podiums and the time of the games of each level");
        statistics.addActionListener(e -> statisticsAction.run());
        right.add(statistics);
        right.add(UiKit.hgap(10));
        // B15: export the games shown (the level filter applies) to a file Excel opens with Hebrew intact.
        export.setName("history.export");
        export.setToolTipText("Save the games shown to a CSV file that Excel opens correctly, Hebrew names included");
        export.addActionListener(e -> exportAction.run());
        right.add(export);
        return right;
    }

    private void addChip(JPanel panel, ButtonGroup group, OceanChip chip, Difficulty level) {
        chip.setName("history.filter." + (level == null ? "all" : level.name().toLowerCase()));
        chip.addActionListener(e -> setFilter(level));
        group.add(chip);
        panel.add(chip);
        panel.add(UiKit.hgap(8));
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
