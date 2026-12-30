package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.LinearGradientPaint;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiFunction;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JToggleButton;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import View.components.Animations;
import View.components.ColorSwatch;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.Brand;
import View.components.OceanBackground;
import View.components.Picture;
import View.components.Icons;
import View.components.StyledTextField;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;
import Model.Difficulty;
import Model.GameSettings;
import Model.PlayerColor;

/** Screen 2: game setup (FR-04..FR-09) with inline validation messages. */
public class GameSetupView extends OceanBackground implements ScreenView {

    private static final PlayerColor[] DEFAULT_COLORS = {PlayerColor.RED, PlayerColor.YELLOW, PlayerColor.GREEN,
            PlayerColor.BLUE};

    private final CustomButton back = new CustomButton("Main Menu", Icons.get(Icons.Type.BACK, 18, Color.WHITE),
            CustomButton.Variant.OUTLINE);
    private final CustomButton start = new CustomButton("Start Game", Icons.get(Icons.Type.PLAY, 20, Theme.NAVY),
            CustomButton.Variant.HERO);
    private final Map<Integer, ToggleChip> countChips = new java.util.HashMap<>();
    private final Map<Difficulty, DifficultyCard> difficultyCards = new EnumMap<>(Difficulty.class);
    private final List<PlayerRow> rows = new ArrayList<>();
    private final JLabel summary = UiKit.label(" ", Theme.font(Font.BOLD, 14f), new Color(0xFFB4B4));
    private int playerCount = 2;
    private Difficulty difficulty = Difficulty.EASY;
    private BiFunction<Difficulty, List<GameSettings.PlayerSetup>, List<GameSettings.FieldError>> startHandler;

    public GameSetupView() {
        super("setup", new BorderLayout(0, 10));
        setFocus(0.5, 0);
        setBorder(BorderFactory.createEmptyBorder(14, 24, 14, 24));
        back.setName("setup.back");
        start.setName("setup.start");
        start.setFont(Theme.brand(22f));
        add(UiKit.header(back, "Match setup",
                "Choose the number of players and the difficulty, then each name and colour.",
                motionChoice()),
                BorderLayout.NORTH);

        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(countRow(), BorderLayout.NORTH);
        center.add(playerCards(), BorderLayout.CENTER);
        center.add(levelCards(), BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new BorderLayout(16, 0));
        footer.setOpaque(false);
        summary.setName("setup.summary");
        footer.add(summary, BorderLayout.CENTER);
        start.setPreferredSize(new Dimension(250, 52));
        footer.add(start, BorderLayout.EAST);
        add(footer, BorderLayout.SOUTH);

        start.addActionListener(e -> submit());
        setPlayerCount(2);
        setDifficulty(Difficulty.EASY);
    }

    /**
     * The hint in an empty name field. It is short so it fits the field at the smallest window; the length limit
     * is shown by the counter next to it ("0/12") and in the field's tooltip.
     */
    static final String NAME_HINT = "Player name";

    /** B9: fill of the chosen Motion chip; a little darker than ACCENT so its white text reaches 4.5:1 (WCAG 1.4.3). */
    public static final Color MOTION_SELECTED = new Color(0x0B6E66);

    /**
     * B9 (accessibility): a calmer game for players who are bothered by movement on screen. It sits in the header,
     * which keeps its height at every window size, so it is never cut off (review of #176).
     */
    private static JComponent motionChoice() {
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        JLabel title = UiKit.label("Motion", Theme.font(Font.BOLD, 14f), Theme.TEXT_ON_DARK_MUTED);
        title.setAlignmentX(Component.RIGHT_ALIGNMENT);
        box.add(title);
        box.add(UiKit.vgap(4));
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        chips.setOpaque(false);
        ButtonGroup motionGroup = new ButtonGroup();
        ToggleChip full = new ToggleChip("Full", true);
        ToggleChip reduced = new ToggleChip("Reduced", true);
        full.setName("setup.motion.full");
        reduced.setName("setup.motion.reduced");
        full.setSelectedColor(MOTION_SELECTED);
        reduced.setSelectedColor(MOTION_SELECTED);
        full.setSelectedBorder(Theme.GOLD);
        reduced.setSelectedBorder(Theme.GOLD);
        full.setToolTipText("Dice tumble and sharks swim");
        reduced.setToolTipText("Reduced motion: no bouncing, spinning or confetti; every result still shows");
        full.getAccessibleContext().setAccessibleName("Full motion");
        reduced.getAccessibleContext().setAccessibleName("Reduced motion");
        title.setLabelFor(full);
        full.addActionListener(e -> Animations.reducedMotion = false);
        reduced.addActionListener(e -> Animations.reducedMotion = true);
        motionGroup.add(full);
        motionGroup.add(reduced);
        (Animations.reducedMotion ? reduced : full).setSelected(true);
        chips.add(full);
        chips.add(UiKit.hgap(8));
        chips.add(reduced);
        chips.setAlignmentX(Component.RIGHT_ALIGNMENT);
        box.add(chips);
        return box;
    }

    private JComponent countRow() {
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        chips.setOpaque(false);
        ButtonGroup group = new ButtonGroup();
        for (int n = 2; n <= 4; n++) {
            ToggleChip chip = new ToggleChip(n + " players", true);
            chip.setName("setup.players." + n);
            chip.setSelectedColor(MOTION_SELECTED);
            chip.setSelectedBorder(Theme.GOLD);
            int count = n;
            chip.addActionListener(e -> setPlayerCount(count));
            group.add(chip);
            countChips.put(n, chip);
            chips.add(chip);
            chips.add(UiKit.hgap(8));
        }
        row.add(chips, BorderLayout.WEST);
        row.add(UiKit.label("Turns go from left to right", Theme.font(Font.PLAIN, 13f), Theme.TEXT_ON_DARK_MUTED),
                BorderLayout.EAST);
        return row;
    }

    /** Four places side by side; a place without a player is drawn as an empty outline. */
    private JComponent playerCards() {
        JPanel cards = new JPanel(new GridLayout(1, 4, 12, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setStroke(new BasicStroke(1.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[] {6f, 6f}, 0f));
                double width = (getWidth() - 36) / 4.0;
                for (int i = playerCount; i < 4; i++) {
                    RoundRectangle2D slot = new RoundRectangle2D.Double(i * (width + 12) + 1, 1, width - 2,
                            getHeight() - 2, 16, 16);
                    g2.setColor(Theme.alpha(Theme.NAVY, 110));
                    g2.fill(slot);
                    g2.setColor(new Color(255, 255, 255, 60));
                    g2.draw(slot);
                }
                g2.dispose();
            }
        };
        cards.setOpaque(false);
        for (int i = 0; i < 4; i++) {
            PlayerRow row = new PlayerRow(i, DEFAULT_COLORS[i]);
            rows.add(row);
            cards.add(row);
        }
        return cards;
    }

    private JComponent levelCards() {
        CustomPanel panel = new CustomPanel(new GridLayout(1, 3, 12, 0), CustomPanel.Style.SOLID);
        panel.setFill(new Color(0, 0, 0, 0));
        panel.setPadding(0);
        ButtonGroup levels = new ButtonGroup();
        for (Difficulty d : Difficulty.values()) {
            DifficultyCard dc = new DifficultyCard(d);
            dc.setName("setup.level." + d.name().toLowerCase());
            dc.addActionListener(e -> setDifficulty(d));
            dc.setToolTipText(d.label() + ": " + d.gridSize() + " x " + d.gridSize() + " board, "
                    + d.diceDescription());
            levels.add(dc);
            difficultyCards.put(d, dc);
            panel.add(dc);
        }
        return panel;
    }

    /** Darker at the top, where the title and its subtitle lie on the bright surface (WCAG 1.4.3). */
    @Override
    protected void paintShade(Graphics2D g, int width, int height) {
        super.paintShade(g, width, height);
        g.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.NAVY, 205), 0, 150, Theme.alpha(Theme.NAVY, 0)));
        g.fillRect(0, 0, width, 150);
    }

    // ------------------------------------------------------------------ behaviour

    public void setStartHandler(
            BiFunction<Difficulty, List<GameSettings.PlayerSetup>, List<GameSettings.FieldError>> handler) {
        this.startHandler = handler;
    }

    public void setBackAction(Runnable onBack) {
        back.addActionListener(e -> onBack.run());
    }

    public void setPlayerCount(int count) {
        playerCount = count;
        countChips.get(count).setSelected(true);
        for (int i = 0; i < rows.size(); i++) {
            PlayerRow row = rows.get(i);
            boolean visible = i < count;
            if (visible && !row.isVisible()) {
                for (int j = 0; j < i; j++) {
                    if (rows.get(j).color == row.color) {
                        row.setColor(firstFreeColor(i));
                        break;
                    }
                }
            }
            row.setVisible(visible);
            if (!visible) {
                row.clearError();
            }
        }
        refreshSwatches();
        summary.setText(" ");
        revalidate();
        repaint();
    }

    /**
     * Whether a level can be played. Every level can, since T2-04 gave each one its dice: the Regular die
     * on Easy, Regular + Boost on Medium and Regular + UltraBoost on Hard (FR-05, FR-16). Until then this
     * screen offered Easy alone, because a roll on the other two levels threw (issue #13, section 2).
     *
     * <p>The method stays as the one place the screen asks, so that nothing can start a game without a
     * level, and so that a level that is not offered in some future iteration is refused here as well.
     *
     * @param d the level
     * @return {@code true} if a game of this level can be played; {@code false} for no level at all
     */
    public static boolean playable(Difficulty d) {
        return d != null;
    }

    /**
     * Chooses the level: Easy, Medium or Hard (FR-05). No level at all is ignored and the current choice
     * stays.
     *
     * @param d the level to choose
     */
    public void setDifficulty(Difficulty d) {
        if (!playable(d)) {
            return;
        }
        difficulty = d;
        difficultyCards.get(d).setSelected(true);
        repaint();
    }

    /** @return the chosen level */
    public Difficulty difficulty() {
        return difficulty;
    }

    public void setPlayerName(int index, String name) {
        rows.get(index).name.setText(name);
    }

    public void setPlayerColor(int index, PlayerColor color) {
        rows.get(index).setColor(color);
        refreshSwatches();
    }

    public int playerCount() {
        return playerCount;
    }

    /** Validation messages currently shown (used by the self-test). */
    public List<String> visibleErrors() {
        List<String> list = new ArrayList<>();
        for (PlayerRow row : rows) {
            if (row.isVisible() && !row.error.getText().isBlank()) {
                list.add(row.error.getText());
            }
        }
        return list;
    }

    private PlayerColor firstFreeColor(int forRow) {
        for (PlayerColor c : PlayerColor.values()) {
            boolean taken = false;
            for (int j = 0; j < playerCount && j < rows.size(); j++) {
                if (j != forRow && rows.get(j).isVisible() && rows.get(j).color == c) {
                    taken = true;
                }
            }
            if (!taken) {
                return c;
            }
        }
        return PlayerColor.values()[forRow];
    }

    private void refreshSwatches() {
        for (int i = 0; i < rows.size(); i++) {
            PlayerRow row = rows.get(i);
            for (ColorSwatch sw : row.swatches) {
                String owner = null;
                for (int j = 0; j < playerCount; j++) {
                    if (j != i && rows.get(j).color == sw.playerColor()) {
                        owner = "Player " + (j + 1);
                    }
                }
                sw.setEnabled(owner == null);
                sw.setToolTipText(owner == null ? sw.playerColor().label() : sw.playerColor().label() + " is taken by " + owner);
            }
            row.repaint();
        }
    }

    private void submit() {
        List<GameSettings.PlayerSetup> players = new ArrayList<>();
        for (int i = 0; i < playerCount; i++) {
            PlayerRow row = rows.get(i);
            players.add(new GameSettings.PlayerSetup(row.name.getText(), row.color));
        }
        for (PlayerRow row : rows) {
            row.clearError();
        }
        if (!playable(difficulty)) {
            // Cannot normally happen: a level is always chosen and all three are offered (FR-05). The
            // guard stays so that no route can start a game without a level.
            summary.setText("Please choose a difficulty to start the game.");
            return;
        }
        List<GameSettings.FieldError> errors = startHandler == null ? List.of() : startHandler.apply(difficulty, players);
        if (errors.isEmpty()) {
            summary.setText(" ");
            return;
        }
        for (GameSettings.FieldError e : errors) {
            if (e.player() >= 0 && e.player() < rows.size()) {
                rows.get(e.player()).showError(e.field(), e.message());
            }
        }
        summary.setText(errors.size() == 1 ? "Please fix the highlighted field to start the game."
                : "Please fix the " + errors.size() + " highlighted fields to start the game.");
        for (GameSettings.FieldError e : errors) {
            if (e.player() >= 0 && "name".equals(e.field())) {
                rows.get(e.player()).name.requestFocusInWindow();
                break;
            }
        }
    }

    @Override
    public JButton defaultButton() {
        return start;
    }

    @Override
    public void onShow() {
        summary.setText(" ");
        for (PlayerRow row : rows) {
            row.clearError();
        }
    }

    // ------------------------------------------------------------------ parts

    /** One player: number badge, name field with counter, colour swatches and an error line. */
    /**
     * The narrowest a name field may get: its whole hint in its own font plus its insets. GridBagLayout falls back
     * to minimum sizes at the smallest window, and the fonts differ between Windows, macOS and Linux (#179).
     */
    static int hintWidth(StyledTextField field) {
        Insets in = field.getInsets();
        return in.left + 2 + field.getFontMetrics(field.getFont()).stringWidth(NAME_HINT) + in.right;
    }

    private final class PlayerRow extends JPanel {
        private final Picture portrait = new Picture();
        private final StyledTextField name = new StyledTextField(NAME_HINT,
                Icons.get(Icons.Type.USER, 16, new Color(0x8C94AE)));
        private final JLabel counter = UiKit.label("0/12", Theme.font(Font.PLAIN, 12.5f),
                Theme.TEXT_ON_DARK_MUTED);
        private final JLabel error = UiKit.label(" ", Theme.font(Font.PLAIN, 12f), new Color(0xFFB4B4));
        private final List<ColorSwatch> swatches = new ArrayList<>();
        private final Badge badge;
        private PlayerColor color;

        PlayerRow(int index, PlayerColor initial) {
            super(new GridBagLayout());
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(6, 6, 4, 6));
            this.color = initial;
            badge = new Badge(index + 1);
            name.useOceanStyle();
            name.setName("setup.name." + index);
            name.setToolTipText("Player name, 1-12 characters");
            // At the smallest window the row gets less than its preferred width; GridBagLayout then uses minimum
            // sizes, so these keep the field readable and the counter whole (the badge keeps its own size).
            name.setMinimumSize(new Dimension(hintWidth(name), name.getPreferredSize().height));
            name.setMaxLength(GameSettings.MAX_NAME_LENGTH);
            name.setColumns(12);
            name.getDocument().addDocumentListener(new DocumentListener() {
                @Override
                public void insertUpdate(DocumentEvent e) {
                    changed();
                }

                @Override
                public void removeUpdate(DocumentEvent e) {
                    changed();
                }

                @Override
                public void changedUpdate(DocumentEvent e) {
                    changed();
                }
            });
            JPanel line = new JPanel(new GridBagLayout());
            line.setOpaque(false);
            // Two lines in one panel: the name with its counter, then the number badge and the colours.
            GridBagConstraints c = new GridBagConstraints();
            c.gridy = 0;
            c.gridx = 0;
            c.gridwidth = 5;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            line.add(name, c);
            c.gridx = 5;
            c.gridwidth = 1;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            c.insets = new Insets(0, 4, 0, 0);
            // As wide as the longest count in this font (fonts differ between Windows, macOS and Linux).
            counter.setPreferredSize(new Dimension(
                    Math.max(36, counter.getFontMetrics(counter.getFont()).stringWidth("12/12") + 2), 20));
            counter.setMinimumSize(counter.getPreferredSize());
            line.add(counter, c);
            c.gridy = 1;
            c.gridx = 0;
            c.insets = new Insets(4, 0, 0, 2);
            line.add(badge, c);
            ButtonGroup group = new ButtonGroup();
            c.insets = new Insets(4, 0, 0, 0);
            for (PlayerColor pc : PlayerColor.values()) {
                ColorSwatch sw = new ColorSwatch(pc);
                sw.useFinStyle();
                sw.setName("setup.color." + index + "." + pc.name().toLowerCase());
                sw.setSelected(pc == initial);
                sw.addActionListener(e -> {
                    setColor(pc);
                    refreshSwatches();
                });
                group.add(sw);
                swatches.add(sw);
                // A little narrower than usual, so badge, colours and counter fit the smallest window.
                sw.setPreferredSize(new Dimension(34, 36));
                sw.setMinimumSize(sw.getPreferredSize());
                c.gridx++;
                // Any spare width of the last column lies after its colour, so the four stay together.
                c.anchor = GridBagConstraints.WEST;
                line.add(sw, c);
            }
            GridBagConstraints at = new GridBagConstraints();
            at.gridx = 0;
            at.weightx = 1;
            at.weighty = 1;
            at.fill = GridBagConstraints.BOTH;
            add(new Portrait(), at);
            at.weighty = 0;
            at.fill = GridBagConstraints.HORIZONTAL;
            add(line, at);
            error.setName("setup.error." + index);
            add(error, at);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            RoundRectangle2D card = new RoundRectangle2D.Double(1, 1, getWidth() - 2, getHeight() - 2, 16, 16);
            g2.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.NAVY, 170), 0, getHeight(),
                    Theme.alpha(Theme.mix(Theme.NAVY, Theme.playerDark(color), 0.35), 240)));
            g2.fill(card);
            // A metallic frame: light catches the top left and the bottom right.
            Color main = Theme.player(color);
            g2.setPaint(new LinearGradientPaint(0, 0, getWidth(), getHeight(), new float[] {0f, 0.3f, 0.7f, 1f},
                    new Color[] {Theme.mix(main, Color.WHITE, 0.55), main, Theme.playerDark(color), main}));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(card);
            g2.dispose();
        }

        /** The shark of the chosen colour, with its name. */
        private final class Portrait extends JComponent {
            Portrait() {
                setPreferredSize(new Dimension(180, 150));
                setMinimumSize(new Dimension(120, 60));
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                int w = getWidth();
                int h = getHeight();
                g2.clip(new RoundRectangle2D.Double(0, 0, w, h, 12, 12));
                if (!portrait.paint(g2, "portrait-" + Brand.shark(color), w, h, 0.6, 0.4)) {
                    g2.setColor(Theme.playerDark(color));
                    g2.fillRect(0, 0, w, h);
                }
                g2.setPaint(new GradientPaint(0, h - 34, Theme.alpha(Theme.NAVY, 0), 0, h,
                        Theme.alpha(Theme.NAVY, 235)));
                g2.fillRect(0, h - 34, w, 34);
                g2.setFont(Theme.brand(16f));
                FontMetrics fm = g2.getFontMetrics();
                String shark = Brand.sharkName(color);
                g2.setColor(Color.WHITE);
                g2.drawString(shark, (w - fm.stringWidth(shark)) / 2f, h - 8f);
                g2.dispose();
            }
        }

        void setColor(PlayerColor c) {
            color = c;
            for (ColorSwatch sw : swatches) {
                sw.setSelected(sw.playerColor() == c);
            }
            badge.repaint();
            repaint();
        }

        private void changed() {
            counter.setText(name.getText().length() + "/12");
            if (name.hasError()) {
                name.setError(false);
                error.setText(" ");
            }
        }

        void showError(String field, String message) {
            if ("name".equals(field)) {
                name.setError(true);
            }
            String current = error.getText().isBlank() ? "" : error.getText() + "  ";
            error.setText(current + message);
            error.setToolTipText(error.getText());
        }

        void clearError() {
            name.setError(false);
            error.setText(" ");
        }

        /** Circle with the player number in the chosen colour. */
        private final class Badge extends JComponent {
            private final int number;

            Badge(int number) {
                this.number = number;
                setPreferredSize(new Dimension(30, 30));
                setMinimumSize(getPreferredSize());     // never squeezed away at the smallest window
            }

            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setColor(Theme.player(color));
                g2.fill(new Ellipse2D.Double(1, 1, 28, 28));
                g2.setColor(Theme.playerDark(color));
                g2.setStroke(new BasicStroke(1.5f));
                g2.draw(new Ellipse2D.Double(1, 1, 28, 28));
                g2.setFont(Theme.font(Font.BOLD, 16f));
                FontMetrics fm = g2.getFontMetrics();
                String s = String.valueOf(number);
                g2.setColor(Theme.textOn(color));
                g2.drawString(s, 15 - fm.stringWidth(s) / 2f, 15 + (fm.getAscent() - fm.getDescent()) / 2f);
                g2.dispose();
            }
        }
    }

    /** Selectable card describing a difficulty level (board size, special squares, dice). */
    private static final class DifficultyCard extends JToggleButton {
        /** The three cards stand side by side under the players. */
        private static final int CARD_HEIGHT = 100;

        private final Difficulty level;
        private final Picture picture = new Picture();
        private boolean hover;

        DifficultyCard(Difficulty level) {
            this.level = level;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(320, CARD_HEIGHT));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, CARD_HEIGHT));
            getAccessibleContext().setAccessibleName(level.label());
            addMouseListener(new java.awt.event.MouseAdapter() {
                @Override
                public void mouseEntered(java.awt.event.MouseEvent e) {
                    hover = true;
                    repaint();
                }

                @Override
                public void mouseExited(java.awt.event.MouseEvent e) {
                    hover = false;
                    repaint();
                }
            });
        }

        /** Wide enough for the longest line of text and the selection check (the last 34 px). */
        @Override
        public Dimension getMinimumSize() {
            return new Dimension(textRight() + 34, CARD_HEIGHT);
        }

        /** Where the text starts. */
        private static final int TEXT_X = 14;

        private static Font titleFont() {
            return Theme.brand(20f);
        }

        private static Font detailFont() {
            return Theme.font(Font.BOLD, 12f);
        }

        /** Where the longest line of text ends. */
        int textRight() {
            FontMetrics title = getFontMetrics(titleFont());
            FontMetrics body = getFontMetrics(detailFont());
            int widest = Math.max(title.stringWidth(level.label()), Math.max(body.stringWidth(line1()),
                    Math.max(body.stringWidth(line2()), body.stringWidth(line3()))));
            return TEXT_X + widest;
        }

        private String line1() {
            return switch (level) {
                case EASY -> "15 x 15 board • 52 squares";
                case MEDIUM -> "17 x 17 board • 52 + 64 squares";
                case HARD -> "19 x 19 • 52 + 64 + 72 squares";
            };
        }

        private String line2() {
            return switch (level) {
                case EASY -> "4 protection • 4 arrows";
                case MEDIUM -> "6 questions • 2 surprises";
                case HARD -> "9 questions • 3 surprises";
            };
        }

        private String line3() {
            return switch (level) {
                case EASY -> "Regular die";
                case MEDIUM -> "Regular + Boost dice";
                case HARD -> "Regular + UltraBoost dice";
            };
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int w = getWidth();
            int h = getHeight();
            RoundRectangle2D shape = new RoundRectangle2D.Double(2, 2, w - 4, h - 4, 14, 14);
            Graphics2D art = (Graphics2D) g2.create();
            art.clip(shape);
            if (!picture.paint(art, "level-" + level.name().toLowerCase(), w, h, 0.5, 0.5)) {
                art.setColor(Theme.NAVY);
                art.fillRect(0, 0, w, h);
            }
            // The veil keeps the white text readable over any part of the picture (WCAG 1.4.3).
            art.setPaint(new GradientPaint(0, 0, Theme.alpha(Theme.NAVY, 225), w * 0.85f, 0,
                    Theme.alpha(Theme.NAVY, isSelected() || hover ? 10 : 90)));
            art.fillRect(0, 0, w, h);
            art.dispose();
            if (isSelected()) {
                g2.setColor(Theme.alpha(Theme.GOLD, 70));
                g2.setStroke(new BasicStroke(6f));
                g2.draw(shape);
                g2.setPaint(new LinearGradientPaint(0, 0, w, h, new float[] {0f, 0.4f, 0.7f, 1f}, new Color[] {
                        new Color(0xFFF0A8), Theme.GOLD, new Color(0xA9780C), new Color(0xFFD95E)}));
                g2.setStroke(new BasicStroke(2.6f));
            } else {
                g2.setColor(new Color(255, 255, 255, 70));
                g2.setStroke(new BasicStroke(1.2f));
            }
            g2.draw(shape);
            if (isFocusOwner()) {
                Theme.paintFocusRing(g2, new RoundRectangle2D.Double(5, 5, w - 10, h - 10, 11, 11));
            }
            java.awt.geom.Path2D.Double slash = new java.awt.geom.Path2D.Double();
            slash.moveTo(TEXT_X + 4, 13);
            slash.lineTo(TEXT_X + 9, 13);
            slash.lineTo(TEXT_X + 4, 31);
            slash.lineTo(TEXT_X - 1, 31);
            slash.closePath();
            g2.setColor(Theme.SHARK_YELLOW);
            g2.fill(slash);
            g2.setColor(Color.WHITE);
            g2.setFont(titleFont());
            g2.drawString(level.label(), TEXT_X + 14, 30);
            g2.setFont(detailFont());
            g2.drawString(line1(), TEXT_X, 52);
            g2.drawString(line2(), TEXT_X, 70);
            g2.drawString(line3(), TEXT_X, 88);
            if (isSelected()) {
                g2.setColor(Theme.SHARK_YELLOW);
                g2.fill(new Ellipse2D.Double(w - 34, 10, 24, 24));
                Icons.paint(g2, Icons.Type.CHECK, w - 29, 15, 14, Theme.NAVY);
            }
            g2.dispose();
        }
    }
}
