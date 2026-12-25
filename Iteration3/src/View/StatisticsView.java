package View;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.io.IOException;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import Model.Difficulty;
import Model.HistoryStore;
import Model.PlayerStatistics;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.GradientBackground;
import View.components.Icons;
import View.components.StyledTable;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;

/**
 * Bonus B14: the Statistics screen, opened from Game History. A card per level shows how many games were
 * played, their average and shortest time and who won that level most; the Hall of Fame table ranks the players
 * by wins, with their games, podiums, win rate and average place. The level chips filter the table, as on the
 * Game History screen (FR-50).
 *
 * <p>The numbers come from {@link PlayerStatistics}; the screen reads the same history store as Game History
 * (T3-02) every time it is shown, so a game that has just ended is counted. If the history cannot be read, the
 * screen says so instead of stopping the program (NFR-11), and damaged rows are reported as on Game History
 * (NFR-12).
 *
 * <p>Owner: Rakan Ziyan (Assignment 7 bonus B14).
 */
public class StatisticsView extends GradientBackground implements ScreenView {

    static final String[] COLUMNS = {"#", "Player", "Games", "Wins", "Podiums", "Win %", "Avg. place"};
    private static final int[] WIDTHS = {50, 220, 90, 90, 100, 100, 110};
    private static final String TABLE = "table";
    private static final String EMPTY = "empty";

    private final HallOfFame model = new HallOfFame();
    private final JTable table = new JTable(model);
    private final JLabel count = UiKit.label(" ", Theme.font(Font.BOLD, 14f), Theme.TEXT_ON_DARK_MUTED);
    private final JLabel emptyText = UiKit.label(" ", Theme.font(Font.BOLD, 16f), Theme.TEXT_MUTED);
    private final JLabel damagedText = UiKit.label(" ", Theme.font(Font.BOLD, 13f), Theme.GOLD);
    private final CardLayout cards = new CardLayout();
    private final JPanel tableArea = new JPanel(cards);
    private final Map<Difficulty, ToggleChip> levelChips = new EnumMap<>(Difficulty.class);
    private final ToggleChip allChip = new ToggleChip("All", true);
    private final Map<Difficulty, LevelCard> levelCards = new EnumMap<>(Difficulty.class);
    private final CustomButton back = new CustomButton("Game History", Icons.get(Icons.Type.BACK, 18, Color.WHITE),
            CustomButton.Variant.LIGHT);
    private GameHistoryView.Source source = () -> new HistoryStore.Contents(List.of(), List.of());
    private PlayerStatistics stats = new PlayerStatistics(List.of());
    private List<Integer> damagedLines = List.of();
    private boolean readFailed;
    private Difficulty filter;
    private Runnable backAction = () -> { };

    public StatisticsView() {
        super(new BorderLayout(0, 14));
        setName("stats.screen");
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        back.setName("stats.back");
        back.addActionListener(e -> backAction.run());
        add(UiKit.header(back, "Statistics", "Hall of Fame and level records from the game history", null),
                BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 12));
        center.setOpaque(false);
        JPanel levelRow = new JPanel(new GridLayout(1, 0, 14, 0));
        levelRow.setOpaque(false);
        for (Difficulty d : Difficulty.values()) {
            LevelCard card = new LevelCard(d);
            levelCards.put(d, card);
            levelRow.add(card);
        }
        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(levelRow, BorderLayout.NORTH);
        top.add(toolbar(), BorderLayout.SOUTH);
        center.add(top, BorderLayout.NORTH);

        StyledTable.style(table);
        table.setName("stats.table");
        for (int i = 0; i < WIDTHS.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(WIDTHS[i]);
        }
        DefaultTableCellRenderer centered = new StyledTable.TextRenderer();
        centered.setHorizontalAlignment(SwingConstants.CENTER);
        for (int i = 0; i < COLUMNS.length; i++) {
            if (i != 1) {
                table.getColumnModel().getColumn(i).setCellRenderer(centered);
            }
        }
        CustomPanel card = new CustomPanel(new BorderLayout(), CustomPanel.Style.CARD);
        card.setPadding(6);
        tableArea.setOpaque(false);
        tableArea.add(StyledTable.scroll(table), TABLE);
        tableArea.add(emptyState(), EMPTY);
        card.add(tableArea, BorderLayout.CENTER);
        center.add(card, BorderLayout.CENTER);
        add(center, BorderLayout.CENTER);

        JPanel south = new JPanel(new BorderLayout(0, 4));
        south.setOpaque(false);
        damagedText.setName("stats.damaged");
        damagedText.setIcon(Icons.get(Icons.Type.WARNING, 16, Theme.GOLD));
        damagedText.setIconTextGap(6);
        south.add(damagedText, BorderLayout.NORTH);
        south.add(UiKit.label("Players are matched by name: spaces around it and upper or lower case do not "
                + "matter. A podium is a 1st, 2nd or 3rd place.", Theme.font(Font.PLAIN, 13f),
                Theme.TEXT_ON_DARK_MUTED), BorderLayout.CENTER);
        add(south, BorderLayout.SOUTH);
        show(stats);
    }

    private JComponent toolbar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setOpaque(false);
        JPanel filters = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        filters.setOpaque(false);
        JLabel title = UiKit.label("Hall of Fame", Theme.font(Font.BOLD, 16f), Color.WHITE);
        title.setIcon(Icons.get(Icons.Type.TROPHY, 18, Theme.GOLD));
        title.setIconTextGap(8);
        filters.add(title);
        filters.add(UiKit.hgap(18));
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
        count.setName("stats.count");
        bar.add(count, BorderLayout.EAST);
        return bar;
    }

    private void addChip(JPanel panel, ButtonGroup group, ToggleChip chip, Difficulty level) {
        chip.setName("stats.filter." + (level == null ? "all" : level.name().toLowerCase(Locale.ROOT)));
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
        JLabel icon = new JLabel(Icons.get(Icons.Type.TROPHY, 40, new Color(0xA8B0C6)));
        icon.setAlignmentX(CENTER_ALIGNMENT);
        text.add(icon);
        text.add(UiKit.vgap(8));
        emptyText.setName("stats.empty");
        emptyText.setAlignmentX(CENTER_ALIGNMENT);
        text.add(emptyText);
        empty.add(text);
        return empty;
    }

    // ------------------------------------------------------------------ controller API

    /** @param source the history to count; it is read every time the screen is shown */
    public void setSource(GameHistoryView.Source source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /** @param action what the Game History button does */
    public void setBackAction(Runnable action) {
        this.backAction = Objects.requireNonNull(action, "action");
    }

    /** Reads the history again and shows its statistics; the chosen level stays. */
    public void refresh() {
        PlayerStatistics read;
        try {
            HistoryStore.Contents contents = source.read();
            read = new PlayerStatistics(contents.games());
            read.levels(); // reads every duration now, so a bad one is caught here and not while drawing (NFR-11)
            damagedLines = contents.damagedLines();
            readFailed = false;
        } catch (IOException | RuntimeException e) {
            // NFR-11: a history that cannot be read must not stop the program.
            read = new PlayerStatistics(List.of());
            damagedLines = List.of();
            readFailed = true;
        }
        show(read);
    }

    /** @param level the level of the Hall of Fame, or null for every level */
    public void setFilter(Difficulty level) {
        filter = level;
        (level == null ? allChip : levelChips.get(level)).setSelected(true);
        show(stats);
    }

    public Difficulty filter() {
        return filter;
    }

    public JTable table() {
        return table;
    }

    @Override
    public void onShow() {
        refresh();
    }

    @Override
    public JButton defaultButton() {
        return back;
    }

    // ------------------------------------------------------------------ showing

    private void show(PlayerStatistics s) {
        stats = s;
        List<PlayerStatistics.PlayerRow> rows = s.players(filter);
        model.setRows(rows);
        int games = s.totalGames(filter);
        count.setText(rows.size() + (rows.size() == 1 ? " player, " : " players, ") + games
                + (games == 1 ? " game" : " games") + (filter == null ? "" : " (" + filter.label() + ")"));
        for (Map.Entry<Difficulty, LevelCard> e : levelCards.entrySet()) {
            e.getValue().show(s.level(e.getKey()));
        }
        emptyText.setText(emptyMessage(s));
        cards.show(tableArea, rows.isEmpty() ? EMPTY : TABLE);
        damagedText.setText(GameHistoryView.damagedMessage(damagedLines));
        damagedText.setVisible(!damagedLines.isEmpty());
    }

    private String emptyMessage(PlayerStatistics s) {
        if (readFailed) {
            return "The game history could not be read.";
        }
        if (filter == null || s.totalGames(null) == 0) {
            return "No completed games yet. Finish a game to see the statistics.";
        }
        return "No completed " + filter.label() + " games yet.";
    }

    /** @return the win rate as shown in the table, e.g. "67%" */
    static String percent(double rate) {
        return Math.round(rate) + "%";
    }

    /** @return the average place as shown in the table, e.g. "1.5" */
    static String place(double average) {
        return String.format(Locale.ROOT, "%.1f", average);
    }

    /**
     * "Most wins: Rakan (2)". A left-to-right mark follows the name, so after a Hebrew name the "(2)" stays on
     * its right instead of jumping in front of the name.
     */
    static String mostWins(PlayerStatistics.LevelRow row) {
        return UiKit.ltr("Most wins: " + row.topName()
                .map(n -> n + (java.text.Bidi.requiresBidi(n.toCharArray(), 0, n.length()) ? "\u200E" : "")
                        + " (" + row.topWins() + ")")
                .orElse("-"));
    }

    /** One level's games: count, average and shortest time, most wins. */
    static final class LevelCard extends CustomPanel {
        private final JLabel games = UiKit.label(" ", Theme.font(Font.BOLD, 22f), Theme.TEXT);
        private final JLabel average = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.TEXT);
        private final JLabel shortest = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.TEXT);
        private final JLabel top = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.TEXT);

        LevelCard(Difficulty level) {
            super(null, Style.SOLID);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setFill(Theme.levelLight(level));
            setPadding(10, 14, 10, 14);
            String key = level.name().toLowerCase(Locale.ROOT);
            setName("stats.level." + key);
            JLabel name = UiKit.label(level.label(), Theme.font(Font.BOLD, 15f), Theme.level(level).darker());
            games.setName("stats.level." + key + ".games");
            average.setName("stats.level." + key + ".average");
            shortest.setName("stats.level." + key + ".shortest");
            top.setName("stats.level." + key + ".top");
            JPanel head = new JPanel(new BorderLayout());
            head.setOpaque(false);
            head.add(name, BorderLayout.WEST);
            head.add(games, BorderLayout.EAST);
            head.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(head);
            for (JLabel l : new JLabel[] {average, shortest, top}) {
                add(UiKit.vgap(3));
                l.setAlignmentX(Component.LEFT_ALIGNMENT);
                add(l);
            }
        }

        void show(PlayerStatistics.LevelRow row) {
            games.setText(row.games() + (row.games() == 1 ? " game" : " games"));
            average.setText("Average time: " + row.average().map(PlayerStatistics::format).orElse("-"));
            shortest.setText("Shortest game: " + row.shortest().map(PlayerStatistics::format).orElse("-"));
            top.setText(mostWins(row));
        }
    }

    /** The Hall of Fame rows, in {@link PlayerStatistics#HALL_OF_FAME} order. */
    private static final class HallOfFame extends AbstractTableModel {
        private List<PlayerStatistics.PlayerRow> rows = List.of();

        void setRows(List<PlayerStatistics.PlayerRow> rows) {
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
        public Object getValueAt(int row, int column) {
            PlayerStatistics.PlayerRow r = rows.get(row);
            return switch (column) {
                case 0 -> String.valueOf(row + 1);
                case 1 -> UiKit.ltr(r.name());
                case 2 -> String.valueOf(r.games());
                case 3 -> String.valueOf(r.wins());
                case 4 -> String.valueOf(r.podiums());
                case 5 -> percent(r.winRate());
                default -> place(r.averagePlace());
            };
        }
    }
}
