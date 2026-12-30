package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Rectangle;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.Scrollable;
import javax.swing.SwingConstants;

import Model.Difficulty;
import Model.DieType;
import Model.LevelConfig;
import Model.PlayerColor;
import Model.SquareType;
import View.components.CustomButton;
import View.components.Icons;
import View.components.Theme;
import View.components.UiKit;
import View.ocean.GlassPanel;
import View.ocean.OceanArtwork;
import View.ocean.OceanBackdrop;
import View.ocean.OceanButton;
import View.ocean.OceanScrollBarUI;
import View.ocean.OceanStyle;

/**
 * Bonus B12: the How to Play screen. It explains the goal, a turn, every kind of square, the dice of each level
 * and the keyboard keys, so a new player (or a grader) can start without reading the documents.
 *
 * <p>Nothing on this screen is typed in twice. The legend has one line per {@link SquareType}, chosen by an
 * exhaustive {@code switch}: a new square type does not compile until it has a line here. The level cards read
 * their numbers (track squares, question and surprise squares, the special die and the question steps) from
 * {@link LevelConfig}, the same object the board is built from. The small square pictures use the colours and
 * shapes of {@code BoardComponent.drawSquare}, so the legend looks like the board.
 *
 * <p>The page is in a scroll pane, so it fits the smallest supported window (NFR-23). The rules part is also
 * available on its own through {@link #rulesContent()}, for a card that shows the rules over a running game.
 *
 * <p>Owner: Rakan Ziyan (Assignment 7 bonus B12).
 */
public class HowToPlayView extends OceanBackdrop implements ScreenView {

    /** Width at which the text of a legend line wraps (the pictures take up to 150px on its left). */
    static final int LEGEND_TEXT_WIDTH = 600;
    /** Width at which the text of a full-width line wraps. */
    static final int LINE_TEXT_WIDTH = 760;
    /** Width at which the goal wraps, beside the trophy. */
    static final int GOAL_TEXT_WIDTH = 560;
    /** Side of a square picture in the legend. */
    static final int TILE = 44;
    /** Client property of a section: its short name on the jump bar. */
    private static final String JUMP = "howto.jump";

    private final CustomButton back = new OceanButton("Main Menu", Icons.Type.BACK, OceanButton.Kind.GLASS);
    private final JScrollPane scroller;
    private Runnable backAction = () -> { };

    public HowToPlayView() {
        super(new BorderLayout(0, 16), Scene.DEEP);
        setName("howto.screen");
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        back.setName("howto.back");
        back.addActionListener(e -> backAction.run());
        add(OceanStyle.header(back, "How to Play", "The goal, a turn, the squares, the dice and the keys", null),
                BorderLayout.NORTH);
        JComponent content = rulesContent();
        scroller = scrollable(content);
        JPanel page = new JPanel(new BorderLayout(0, 12));
        page.setOpaque(false);
        page.add(jumpBar(content), BorderLayout.NORTH);
        page.add(scroller, BorderLayout.CENTER);
        add(page, BorderLayout.CENTER);
        scrollKey(KeyEvent.VK_DOWN, 1, false);
        scrollKey(KeyEvent.VK_UP, -1, false);
        scrollKey(KeyEvent.VK_PAGE_DOWN, 1, true);
        scrollKey(KeyEvent.VK_PAGE_UP, -1, true);
    }

    /** One button per section of the page; it brings the section to the top. */
    private JComponent jumpBar(JComponent content) {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        bar.setOpaque(false);
        for (Component c : content.getComponents()) {
            if (c instanceof JComponent section && section.getClientProperty(JUMP) instanceof String label) {
                OceanButton jump = new OceanButton(label, null, OceanButton.Kind.GLASS);
                jump.setName("howto.jump." + label.toLowerCase(Locale.ROOT));
                jump.setToolTipText("Go to this part of the page");
                jump.addActionListener(e -> scroller.getVerticalScrollBar().setValue(section.getY()));
                bar.add(jump);
                bar.add(UiKit.hgap(8));
            }
        }
        return bar;
    }

    /** The page scrolls with the arrow and page keys, whichever button has the focus. */
    private void scrollKey(int key, int direction, boolean page) {
        String name = "howto.key." + key;
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
        getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                JScrollBar bar = scroller.getVerticalScrollBar();
                int step = page ? bar.getBlockIncrement(direction) : 3 * bar.getUnitIncrement(direction);
                bar.setValue(bar.getValue() + direction * step);
            }
        });
    }

    /** @param action what the Main Menu button does */
    public void setBackAction(Runnable action) {
        this.backAction = Objects.requireNonNull(action, "action");
    }

    /** Every visit starts at the top of the page. */
    @Override
    public void onShow() {
        scroller.getVerticalScrollBar().setValue(0);
        back.requestFocusInWindow();   // so the arrow and page keys scroll at once
    }

    @Override
    public JButton defaultButton() {
        return back;
    }

    // ------------------------------------------------------------------ content

    /**
     * The rules as one column of cards on the dark background: goal, turn, squares, levels and keys.
     *
     * @return a new panel; each call builds its own, so it can be placed in more than one container
     */
    public static JComponent rulesContent() {
        Column col = new Column();
        col.setName("howto.content");
        col.add(goalSection());
        col.add(UiKit.vgap(14));
        col.add(card("Your turn", "Turn", Icons.Type.DICE, lines(turnLines(), LINE_TEXT_WIDTH)));
        col.add(UiKit.vgap(14));
        col.add(legendSection());
        col.add(UiKit.vgap(14));
        col.add(levelSection());
        col.add(UiKit.vgap(14));
        col.add(card("Keys", "Keys", Icons.Type.INFO, lines(keyLines(), LINE_TEXT_WIDTH)));
        return col;
    }

    static List<String> goalLines() {
        return List.of(
                "Bring all " + Model.Player.PIECES_PER_PLAYER + " of your pieces out of your castle, once around "
                        + "every track of the level (" + trackCounts() + ", from the outside in), and up your "
                        + "home path to the centre.",
                "Players finish in the order they bring their last piece home. When only one player is left, "
                        + "the game ends and the podium shows the ranking. The game is then saved to Game History.");
    }

    static List<String> turnLines() {
        return List.of(
                "Roll the dice with the Roll button or the Space key. Only the player whose turn it is can roll.",
                "A piece leaves its castle only on a 6 of the Regular die, onto its start square.",
                "Move one piece by the number shown. The pieces that can move are highlighted; point at one to "
                        + "see where it will land. If a piece can move, you must move one.",
                "A Regular 6 gives you another roll. The third 6 in a row is cancelled and your turn ends.",
                "Land on a single opponent piece on a square that is not protected, and it goes back to its castle.",
                "Two of your pieces on one square make a Double Block: opponent pieces cannot pass it until one of "
                        + "them moves. Your own pieces can.",
                "If a Double Block stands in the way and no piece can use the whole roll, a piece may stop on "
                        + "the square just before the block.",
                "A piece must reach the centre with the exact number; a larger roll cannot move it.");
    }

    /** "1 on Easy, 2 on Medium, 3 on Hard", from {@link LevelConfig#trackSizes()}. */
    static String trackCounts() {
        List<String> parts = new java.util.ArrayList<>();
        for (Difficulty d : Difficulty.values()) {
            parts.add(LevelConfig.of(d).trackSizes().length + " on " + d.label());
        }
        return String.join(", ", parts);
    }

    static List<String> keyLines() {
        return List.of(
                "Space: roll the dice.",
                "1, 2, 3, 4: move the highlighted piece with that number.",
                "M: sound on or off.",
                "Esc: pause the game (the game clock stops), and Esc again to go on.",
                "A, B, C, D or 1, 2, 3, 4: choose an answer on a question card.",
                "Enter: press the selected button on screens and dialogs. A question card has no Enter: answer "
                        + "it with the keys above.");
    }

    /**
     * What a square does, in one or two sentences. The {@code switch} has no default on purpose: a new square
     * type is a compile error until it is explained here.
     */
    static String describe(SquareType type) {
        return switch (type) {
            case TRACK -> "Track: an ordinary square. A piece alone here can be captured. On Medium and Hard "
                    + "a coloured track square is the old start of the classic board: it works like any track square.";
            case START -> "Start: where a piece comes in after a 6. Protected: no capture here.";
            case ARROW -> "Arrow: your colour's arrow turns your piece inward, to the next inner track, or from "
                    + "the innermost track onto your home path. Other colours' arrows are passed like track squares.";
            case PROTECTION -> "Protection (star): a safe square. No piece is captured here.";
            case QUESTION -> "Question (Medium and Hard): stop here to answer a course question. Right: move "
                    + "forward 1, 2 or 3 steps (green Easy, yellow Medium, red Hard question). Wrong or No Answer: "
                    + "the same number of steps back.";
            case SURPRISE -> "Surprise (Medium and Hard): something random happens: jump to the finish, push an "
                    + "opponent back, back to the castle, 3 steps back, skip a turn, or an extra roll. Protected.";
            case HOME_PATH -> "Home path: the last six squares in your colour. Only your pieces enter it.";
        };
    }

    private static JComponent legendSection() {
        JPanel grid = new JPanel(new GridLayout(0, 1, 0, 12));
        grid.setOpaque(false);
        for (SquareType type : SquareType.values()) {
            JPanel row = new JPanel(new BorderLayout(12, 0));
            row.setOpaque(false);
            row.setName("howto.square." + type.name().toLowerCase());
            row.add(tiles(type), BorderLayout.WEST);
            row.add(UiKit.wrap(describe(type), LEGEND_TEXT_WIDTH, Theme.font(Font.PLAIN, 14.5f), OceanStyle.TEXT),
                    BorderLayout.CENTER);
            grid.add(row);
        }
        return card("The squares", "Squares", Icons.Type.BOARD, grid);
    }

    /** A question square has a colour per question level, so it gets one picture per level. */
    private static JComponent tiles(SquareType type) {
        JPanel holder = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        holder.setOpaque(false);
        if (type == SquareType.QUESTION) {
            for (Difficulty d : Difficulty.values()) {
                holder.add(new SquareTile(type, d));
            }
        } else if (type == SquareType.TRACK) {
            holder.add(new SquareTile(type, null));
            holder.add(new SquareTile(type, null, true));   // the old start square of Medium and Hard
        } else {
            holder.add(new SquareTile(type, null));
        }
        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        top.add(holder, BorderLayout.NORTH);
        return top;
    }

    private static JComponent levelSection() {
        JPanel grid = new JPanel(new GridLayout(1, 0, 14, 0));
        grid.setOpaque(false);
        for (Difficulty d : Difficulty.values()) {
            grid.add(levelCard(d));
        }
        return card("The levels and their dice", "Levels", Icons.Type.ROCKET, grid);
    }

    /** One level, with every number taken from {@link LevelConfig}. */
    static List<String> levelLines(Difficulty d) {
        LevelConfig c = LevelConfig.of(d);
        DieType special = c.specialDie();
        String dice = special == DieType.NONE
                ? "Regular die (1-6). You move what it shows."
                : "Regular die (1-6) and " + special.label() + " die (1-" + special.faces() + "). You move "
                        + "Regular x (" + special.label() + " - 1), so a " + special.label() + " 1 moves nothing, but a "
                        + "Regular 6 still brings a piece out of its castle.";
        String squares = c.questionSquares() == 0 && c.surpriseSquares() == 0
                ? "No question or surprise squares."
                : c.questionSquares() + " question squares (" + c.questionsPerLevel() + " of each colour), "
                        + c.surpriseSquares() + " surprise squares.";
        return List.of(
                "Track: " + c.trackFormula() + " squares, " + c.protectionSquares() + " stars.",
                dice,
                squares);
    }

    private static JComponent levelCard(Difficulty d) {
        GlassPanel card = new GlassPanel(null, false);
        card.setLayout(new BoxLayout(card, BoxLayout.Y_AXIS));
        card.setPicture(OceanStyle.sea(d));
        card.setAccent(OceanStyle.level(d));
        card.setPadding(14, 18, 16, 12);
        card.setName("howto.level." + d.name().toLowerCase());
        JLabel name = OceanStyle.heading(d.label(), 18f, OceanStyle.level(d));
        name.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(name);
        for (String line : levelLines(d)) {
            card.add(UiKit.vgap(6));
            JLabel l = UiKit.wrap(line, 225, Theme.font(Font.PLAIN, 13.5f), OceanStyle.TEXT);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            card.add(l);
        }
        return card;
    }

    private static JComponent lines(List<String> lines, int width) {
        JPanel list = new JPanel();
        list.setOpaque(false);
        list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        for (int i = 0; i < lines.size(); i++) {
            if (i > 0) {
                list.add(UiKit.vgap(6));
            }
            JLabel l = UiKit.wrap(lines.get(i), width, Theme.font(Font.PLAIN, 14.5f), OceanStyle.TEXT);
            l.setIcon(OceanStyle.bullet(l.getFontMetrics(l.getFont()).getHeight()));
            l.setIconTextGap(8);
            l.setVerticalTextPosition(SwingConstants.TOP);
            l.setAlignmentX(Component.LEFT_ALIGNMENT);
            list.add(l);
        }
        return list;
    }

    /** The goal beside the trophy the players race for. */
    private static JComponent goalSection() {
        JPanel body = new JPanel(new BorderLayout(18, 0));
        body.setOpaque(false);
        body.add(lines(goalLines(), GOAL_TEXT_WIDTH), BorderLayout.CENTER);
        JComponent trophy = new OceanStyle.Picture(OceanArtwork.Art.TROPHY, 260, 130);
        body.add(trophy, BorderLayout.EAST);
        return card("The goal", "Goal", Icons.Type.TROPHY, body);
    }

    private static JComponent card(String title, String jump, Icons.Type icon, JComponent body) {
        GlassPanel card = new GlassPanel(new BorderLayout(0, 12), false);
        card.putClientProperty(JUMP, jump);
        card.setPadding(16, 20, 18, 20);
        JLabel heading = OceanStyle.heading(title, 18f, OceanStyle.TEXT);
        heading.setIcon(Icons.get(icon, 20, OceanStyle.GOLD));
        heading.setIconTextGap(8);
        card.add(heading, BorderLayout.NORTH);
        card.add(body, BorderLayout.CENTER);
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        return card;
    }

    private static JScrollPane scrollable(JComponent content) {
        JScrollPane sp = new JScrollPane(content, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        sp.setName("howto.scroll");
        return OceanScrollBarUI.apply(sp);
    }

    /** A column that follows the width of the scroll pane, so only vertical scrolling is ever needed. */
    private static final class Column extends JPanel implements Scrollable {
        Column() {
            setOpaque(false);
            setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
            setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        }

        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 18;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return Math.max(18, visible.height - 40);
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /**
     * A small picture of one square, drawn like {@code BoardComponent.drawSquare}: the same fill colours, the
     * same "#" of a start square, star, "?", gift and arrow. Player-coloured squares use red.
     */
    static final class SquareTile extends JComponent {
        private static final PlayerColor SAMPLE = PlayerColor.RED;
        private final SquareType type;
        private final Difficulty questionLevel;
        /** A track square drawn in a player colour: the old start square of Medium and Hard. */
        private final boolean tinted;

        SquareTile(SquareType type, Difficulty questionLevel) {
            this(type, questionLevel, false);
        }

        SquareTile(SquareType type, Difficulty questionLevel, boolean tinted) {
            this.type = type;
            this.questionLevel = questionLevel;
            this.tinted = tinted;
            setName("howto.tile." + type.name().toLowerCase()
                    + (questionLevel == null ? "" : "." + questionLevel.name().toLowerCase())
                    + (tinted ? ".tinted" : ""));
            Dimension size = new Dimension(TILE, TILE);
            setPreferredSize(size);
            setMinimumSize(size);
            setMaximumSize(size);
        }

        SquareType type() {
            return type;
        }

        /** The fill colour of the square on the board. */
        Color fill() {
            return switch (type) {
                case HOME_PATH, START -> Theme.player(SAMPLE);
                case QUESTION -> Theme.levelLight(questionLevel == null ? Difficulty.EASY : questionLevel);
                default -> tinted ? Theme.player(SAMPLE) : Color.WHITE;
            };
        }

        @Override
        protected void paintComponent(Graphics g0) {
            Graphics2D g = (Graphics2D) g0.create();
            Theme.antialias(g);
            double cell = Math.min(getWidth(), getHeight()) - 2;
            Rectangle2D r = new Rectangle2D.Double(1, 1, cell, cell);
            Color fill = fill();
            g.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), Theme.mix(fill, Color.WHITE, 0.18),
                    (float) r.getX(), (float) r.getMaxY(), Theme.mix(fill, Color.BLACK, 0.06)));
            g.fill(r);
            g.setColor(Theme.BOARD_LINE);
            g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.045)));
            g.draw(r);
            double cx = r.getCenterX();
            double cy = r.getCenterY();
            switch (type) {
                case START -> {
                    Shape hash = Icons.glyph("#", Theme.font(Font.BOLD, 40f), cx, cy, cell * 0.58);
                    g.setColor(Theme.alpha(Theme.playerDark(SAMPLE), 150));
                    g.setStroke(new BasicStroke((float) (cell * 0.07)));
                    g.draw(hash);
                    g.setColor(Color.WHITE);
                    g.fill(hash);
                }
                case ARROW -> {
                    Path2D arrow = new Path2D.Double();
                    arrow.moveTo(-0.32, -0.08);
                    arrow.lineTo(0.06, -0.08);
                    arrow.lineTo(0.06, -0.24);
                    arrow.lineTo(0.34, 0.0);
                    arrow.lineTo(0.06, 0.24);
                    arrow.lineTo(0.06, 0.08);
                    arrow.lineTo(-0.32, 0.08);
                    arrow.closePath();
                    AffineTransform at = new AffineTransform();
                    at.translate(cx, cy);
                    at.scale(cell, cell);
                    g.setColor(Theme.player(SAMPLE));
                    g.fill(at.createTransformedShape(arrow));
                }
                case PROTECTION -> {
                    Shape star = Icons.star(cx, cy + cell * 0.03, cell * 0.36, cell * 0.155, 5);
                    g.setColor(Color.WHITE);
                    g.fill(star);
                    g.setColor(Theme.STAR);
                    g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.055), BasicStroke.CAP_ROUND,
                            BasicStroke.JOIN_ROUND));
                    g.draw(star);
                }
                case QUESTION -> {
                    g.setColor(Theme.level(questionLevel == null ? Difficulty.EASY : questionLevel));
                    g.fill(Icons.glyph("?", Theme.font(Font.BOLD, 40f), cx, cy, cell * 0.6));
                }
                case SURPRISE -> Icons.gift(g, r.getX() + cell * 0.17, r.getY() + cell * 0.13, cell * 0.66,
                        Theme.SURPRISE);
                case TRACK, HOME_PATH -> {
                    // plain square, as on the board
                }
            }
            g.dispose();
        }
    }
}
