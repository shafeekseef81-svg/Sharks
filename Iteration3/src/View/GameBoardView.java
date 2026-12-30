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
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.font.TextAttribute;
import java.util.List;
import java.util.Map;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;

import View.components.BoardComponent;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.DiceComponent;
import View.components.Animations;
import View.components.Assets;
import View.components.Brand;
import View.components.OceanBackground;
import View.components.OceanWeather;
import View.components.VisualEvents;
import View.components.Icons;
import View.components.ReactionLayer;
import View.components.Theme;
import View.components.UiKit;
import Model.DiceRoll;
import Model.Difficulty;
import Model.DieType;
import Model.GameModel;
import Model.Player;
import Model.PlayerColor;
import Model.SquareType;

/**
 * Screen 3: the game board with the side panels (Iteration 1: Easy board):
 * players, time and legend on the left; turn, dice and status on the right.
 */
public class GameBoardView extends OceanBackground implements ScreenView {

    /** Tone of a status message. */
    public enum StatusKind { INFO, SUCCESS, WARNING, ERROR }

    private static final int LEFT_WIDTH = 236;
    private static final int RIGHT_WIDTH = 328;
    /** Below this width the side columns get narrower, so that the board gets the room. */
    private static final int COMPACT_BELOW = 1150;
    private static final int COMPACT_LEFT = 218;
    private static final int COMPACT_RIGHT = 296;
    /** The edge of every side card. */
    private static final Color CARD_EDGE = new Color(0xC9A24A);

    private final BoardComponent board = new BoardComponent();
    /** Bonus B11: emoji reactions float over the board in this layer. */
    private final ReactionLayer reactions = new ReactionLayer(board);
    /** Bonus B11: the players' chat row under the piece chat. */
    private final ChatBar chatBar = new ChatBar();
    private final DiceComponent regularDie = new DiceComponent(DieType.REGULAR, 74);
    private final DiceComponent specialDie = new DiceComponent(DieType.BOOST, 74);
    private final JLabel times = UiKit.label("×", Theme.font(Font.BOLD, 26f), Theme.TEXT_ON_DARK_MUTED);
    private final JLabel regularCaption = caption("Regular (1-6)");
    private final JLabel specialCaption = caption("Boost (1-3)");
    private final JPanel specialBox = new JPanel(new BorderLayout(0, 4));
    private final JLabel formula = UiKit.label(" ", Theme.font(Font.BOLD, 18f), Color.WHITE);
    private final JLabel formulaDetail = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.TEXT_ON_DARK_MUTED);
    private final CustomButton roll = new CustomButton("Roll Dice", Icons.get(Icons.Type.DICE, 22, Theme.NAVY),
            CustomButton.Variant.HERO);
    private final CustomButton back = new CustomButton("Main Menu", Icons.get(Icons.Type.BACK, 18, Color.WHITE),
            CustomButton.Variant.OUTLINE);
    /** Bonus B13: pauses the game; Esc does the same. */
    private final CustomButton pause = new CustomButton("", new PauseGlyph(16, Color.WHITE),
            CustomButton.Variant.OUTLINE);
    private Runnable pauseAction;
    private final JLabel timer = UiKit.label("00:00:00", Theme.mono(Font.BOLD, 27f),
            new Color(0xFFE27A));
    private final UiKit.Pill levelPill = (UiKit.Pill) UiKit.pill("EASY", Color.WHITE, Theme.TEXT);
    private final JLabel boardSize = UiKit.label(" ", Theme.font(Font.BOLD, 14f), Color.WHITE);
    private final JLabel trackInfo = UiKit.label(" ", Theme.font(Font.PLAIN, 12f), Theme.TEXT_ON_DARK_MUTED);
    private final JPanel playerList = new JPanel();
    private final JPanel legend = new JPanel();
    private final View.components.ToggleChip sound = new View.components.ToggleChip("Sound", true);
    private final TurnCard turnCard = new TurnCard();
    private final JLabel statusIcon = new JLabel();
    private final JLabel statusText = UiKit.label(" ", Theme.font(Font.PLAIN, 14f), Color.WHITE);
    private final PieceChatPanel chat = new PieceChatPanel();
    private GameModel state;
    private Runnable rollAction;
    /** The player whose turn the card shows, to report a change once. */
    private Player shownTurn;
    /** The tail that strikes the dice; {@code 1} when it is not showing. */
    private double strike = 1;
    /** How strongly the dice glow after a six or a big special result; 0 when they do not. */
    private float celebrate;
    private JComponent diceStage;

    public GameBoardView() {
        super(null, new BorderLayout(14, 0));
        board.setAtmosphere(true);
        setBorder(BorderFactory.createEmptyBorder(14, 14, 14, 14));
        add(leftPanel(), BorderLayout.WEST);
        add(boardWithReactions(), BorderLayout.CENTER);
        add(rightPanel(), BorderLayout.EAST);
        roll.setName("game.roll");
        back.setName("game.back");
        pause.setName("game.pause");
        pause.setToolTipText("Pause the game (Esc)");
        pause.getAccessibleContext().setAccessibleName("Pause the game");
        roll.setToolTipText("Roll the dice (Space)");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "roll");
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0), "sound");
        getActionMap().put("sound", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && View.components.ModalOverlay.openCount() == 0) {
                    sound.doClick();
                }
            }
        });
        // B13: Esc pauses and resumes. A focused chat field uses Esc itself (it consumes the key), and the
        // controller ignores Esc while a question or other card is open.
        getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "pause");
        getActionMap().put("pause", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && pauseAction != null) {
                    pauseAction.run();
                }
            }
        });
        // The keys 1-4 choose the movable piece with that number, as a click on it does (the piece shows it).
        for (int number = 1; number <= 4; number++) {
            final int chosen = number;
            String name = "piece." + number;
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_0 + number, 0), name);
            getInputMap(WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD0 + number, 0), name);
            getActionMap().put(name, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (View.components.ModalOverlay.openCount() == 0) {
                        board.chooseTarget(chosen);
                    }
                }
            });
        }
        getActionMap().put("roll", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                if (isShowing() && roll.isEnabled() && rollAction != null
                        && View.components.ModalOverlay.openCount() == 0) {
                    rollAction.run();
                }
            }
        });
    }

    /** The light of the level over its sea; the cards are opaque enough to read over any of them. */
    @Override
    protected void paintShade(java.awt.Graphics2D g, int width, int height) {
        if (state != null) {
            OceanWeather.paintSky(g, state.difficulty(), width, height);
        }
    }

    private boolean compact() {
        return getWidth() > 0 && getWidth() < COMPACT_BELOW;
    }

    private static JLabel caption(String text) {
        JLabel l = UiKit.label(text, Theme.font(Font.PLAIN, 12.5f), Theme.TEXT_ON_DARK_MUTED);
        l.setHorizontalAlignment(SwingConstants.CENTER);
        return l;
    }

    private static Font eyebrow() {
        return Theme.font(Font.BOLD, 12f).deriveFont(Map.of(TextAttribute.TRACKING, 0.12f));
    }

    // ------------------------------------------------------------------ layout

    private JComponent leftPanel() {
        JPanel col = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(compact() ? COMPACT_LEFT : LEFT_WIDTH, 100);
            }
        };
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        // B13: the pause button shares the row of Main Menu, so the column is no taller than before.
        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);
        topRow.add(back, BorderLayout.CENTER);
        pause.setPreferredSize(new Dimension(46, 42));
        topRow.add(pause, BorderLayout.EAST);
        topRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        topRow.setMaximumSize(new Dimension(LEFT_WIDTH, 42));
        back.setBorder(BorderFactory.createEmptyBorder(8, 14, 8, 14));
        pause.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        col.add(topRow);
        col.add(UiKit.vgap(10));

        CustomPanel info = glass(new BorderLayout(0, 4));
        JPanel infoTop = new JPanel(new BorderLayout(8, 0));
        infoTop.setOpaque(false);
        JPanel pillHolder = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        pillHolder.setOpaque(false);
        pillHolder.add(levelPill);
        infoTop.add(pillHolder, BorderLayout.WEST);
        infoTop.add(boardSize, BorderLayout.CENTER);
        info.add(infoTop, BorderLayout.NORTH);
        info.add(trackInfo, BorderLayout.CENTER);
        JPanel clock = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        clock.setOpaque(false);
        clock.add(new JLabel(Icons.get(Icons.Type.CLOCK, 22, Theme.TEXT_ON_DARK_MUTED)));
        timer.setName("game.timer");
        clock.add(timer);
        clock.setToolTipText("Elapsed game time (HH:MM:SS)");
        info.add(clock, BorderLayout.SOUTH);
        col.add(info);
        col.add(UiKit.vgap(8));

        CustomPanel players = glass(new BorderLayout(0, 6));
        players.add(UiKit.label("PLAYERS", eyebrow(), Theme.TEXT_ON_DARK_MUTED), BorderLayout.NORTH);
        playerList.setOpaque(false);
        playerList.setLayout(new BoxLayout(playerList, BoxLayout.Y_AXIS));
        players.add(playerList, BorderLayout.CENTER);
        col.add(players);
        col.add(UiKit.vgap(8));

        CustomPanel legendCard = glass(new BorderLayout(0, 4));
        JPanel legendHead = new JPanel(new BorderLayout(8, 0));
        legendHead.setOpaque(false);
        legendHead.add(UiKit.label("BOARD LEGEND", eyebrow(), Theme.TEXT_ON_DARK_MUTED), BorderLayout.WEST);
        // B8: sound on or off (also the M key). Sound only repeats what the screen shows.
        sound.setName("game.sound");
        sound.setSelected(!View.components.Sfx.isMuted());
        sound.setToolTipText("Game sounds on or off (M)");
        sound.getAccessibleContext().setAccessibleName("Game sounds");
        sound.addActionListener(e -> View.components.Sfx.setMuted(!sound.isSelected()));
        legendHead.add(sound, BorderLayout.EAST);
        legendCard.add(legendHead, BorderLayout.NORTH);
        legend.setOpaque(false);
        legend.setLayout(new BoxLayout(legend, BoxLayout.Y_AXIS));
        legendCard.add(legend, BorderLayout.CENTER);
        col.add(legendCard);
        col.add(Box.createVerticalGlue());
        return col;
    }

    private JComponent rightPanel() {
        JPanel col = new JPanel() {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(compact() ? COMPACT_RIGHT : RIGHT_WIDTH, 100);
            }
        };
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));

        turnCard.setAlignmentX(Component.LEFT_ALIGNMENT);
        col.add(turnCard);
        col.add(UiKit.vgap(10));

        CustomPanel dice = glass(new BorderLayout(0, 8));
        dice.setPadding(14, 16, 16, 16);
        JPanel diceRow = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0)) {
            @Override
            protected void paintComponent(Graphics g) {
                paintStrike((java.awt.Graphics2D) g, getWidth(), getHeight());
                paintRollGlow((java.awt.Graphics2D) g, this);
            }
        };
        // Only the die everyone rolls drives the tail; it changes nothing about the roll or its length.
        regularDie.setRollListener(t -> {
            strike = Animations.reducedMotion || Animations.instant ? 1 : t;
            if (t < 1) {
                celebrate = 0;
            }
            diceRow.repaint();
        });
        diceRow.setOpaque(false);
        this.diceStage = diceRow;
        JPanel regularBox = new JPanel(new BorderLayout(0, 4));
        regularBox.setOpaque(false);
        regularBox.add(regularDie, BorderLayout.CENTER);
        regularBox.add(regularCaption, BorderLayout.SOUTH);
        specialBox.setOpaque(false);
        specialBox.add(specialDie, BorderLayout.CENTER);
        specialBox.add(specialCaption, BorderLayout.SOUTH);
        regularDie.setName("game.regularDie");
        specialDie.setName("game.specialDie");
        diceRow.add(regularBox);
        diceRow.add(times);
        diceRow.add(specialBox);
        dice.add(diceRow, BorderLayout.NORTH);
        JPanel texts = new JPanel(new GridLayout(2, 1, 0, 2));
        texts.setOpaque(false);
        formula.setHorizontalAlignment(SwingConstants.CENTER);
        formula.setName("game.formula");
        formulaDetail.setHorizontalAlignment(SwingConstants.CENTER);
        texts.add(formula);
        texts.add(formulaDetail);
        dice.add(texts, BorderLayout.CENTER);
        roll.setPreferredSize(new Dimension(COMPACT_RIGHT - 32, 52));
        roll.setFont(Theme.brand(22f));
        dice.add(roll, BorderLayout.SOUTH);
        col.add(dice);
        col.add(UiKit.vgap(10));

        CustomPanel status = glass(new BorderLayout(10, 0));
        status.setPadding(12, 14, 12, 14);
        statusIcon.setVerticalAlignment(SwingConstants.TOP);
        status.add(statusIcon, BorderLayout.WEST);
        statusText.setName("game.status");
        status.add(statusText, BorderLayout.CENTER);
        col.add(status);
        col.add(UiKit.vgap(10));

        // The piece chat takes the rest of the column (it grows with the window).
        CustomPanel chatCard = new CustomPanel(new BorderLayout(0, 8), CustomPanel.Style.GLASS) {
            @Override
            protected void paintComponent(Graphics g) {
                paintCard((java.awt.Graphics2D) g, getWidth(), getHeight());
            }
        };
        chatCard.setPadding(12, 12, 12, 12);
        chatCard.add(UiKit.label("PIECE CHAT", eyebrow(), Theme.TEXT_ON_DARK_MUTED), BorderLayout.NORTH);
        chatCard.add(chat, BorderLayout.CENTER);
        chatCard.add(chatBar, BorderLayout.SOUTH);                      // B11: the players' own messages
        // B11 (R8): with the chat row the card is 42 px taller. At the smallest window the piece chat may shrink
        // below its own 90 px minimum, so the column always fits and the row is never cut off: about 70 px with a
        // short status, 35 px while a status needs three lines, 20 px for four (a very wide name).
        chat.setMinimumSize(new Dimension(120, 20));
        col.add(chatCard);

        for (Component c : col.getComponents()) {
            if (c instanceof JComponent jc) {
                jc.setAlignmentX(Component.LEFT_ALIGNMENT);
            }
        }
        return col;
    }

    /** A gold halo behind the dice after a six, or after the top value of the special die. */
    private void paintRollGlow(java.awt.Graphics2D g, JComponent stage) {
        if (celebrate <= 0) {
            return;
        }
        for (java.awt.Component box : stage.getComponents()) {
            if (box == times || !box.isVisible()) {
                continue;
            }
            float x = box.getX() + box.getWidth() / 2f;
            float y = box.getY() + 37;
            g.setPaint(new java.awt.RadialGradientPaint(x, y, 52, new float[] {0f, 0.55f, 1f}, new Color[] {
                    new Color(255, 220, 110, (int) (190 * celebrate)), new Color(255, 190, 60,
                    (int) (90 * celebrate)), new Color(255, 190, 60, 0)}));
            g.fillOval((int) x - 52, (int) y - 52, 104, 104);
        }
    }

    /**
     * The shark's tail sweeps up from under the dice as they are thrown. {@link #strike} runs from 0 to 1 with
     * the roll; the tail has gone again well before the dice settle.
     */
    private void paintStrike(java.awt.Graphics2D g, int width, int height) {
        java.awt.image.BufferedImage tail = Assets.image("tail-splash");
        if (tail == null || strike >= 0.7) {
            return;
        }
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        double rise = Math.sin(Math.min(1, strike / 0.7) * Math.PI);
        double size = height * 1.5;
        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.min(1, rise * 1.6)));
        g2.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.translate(width / 2.0, height * (1.35 - 0.75 * rise));
        g2.rotate(-0.55 + strike * 1.5);
        double k = size / Math.max(tail.getWidth(), tail.getHeight());
        g2.scale(k, k);
        g2.drawImage(tail, -tail.getWidth() / 2, -tail.getHeight() / 2, null);
        g2.dispose();
    }

    /** Deep-water card with a fine gold edge; it keeps its preferred height inside the side columns. */
    private static CustomPanel glass(java.awt.LayoutManager layout) {
        CustomPanel p = new CustomPanel(layout, CustomPanel.Style.GLASS) {
            @Override
            public Dimension getMaximumSize() {
                return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
            }

            @Override
            protected void paintComponent(Graphics g) {
                paintCard((java.awt.Graphics2D) g, getWidth(), getHeight());
            }
        };
        p.setPadding(9, 12, 9, 12);
        p.setAlignmentX(Component.LEFT_ALIGNMENT);
        return p;
    }

    private static void paintCard(java.awt.Graphics2D g, int width, int height) {
        java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
        Theme.antialias(g2);
        RoundRectangle2D card = new RoundRectangle2D.Double(0.5, 0.5, width - 1, height - 1, 16, 16);
        g2.setPaint(new GradientPaint(0, 0, new Color(16, 46, 78, 225), 0, height, new Color(3, 14, 32, 235)));
        g2.fill(card);
        g2.setPaint(new GradientPaint(0, 0, Theme.alpha(CARD_EDGE, 190), width, height,
                Theme.alpha(CARD_EDGE, 60)));
        g2.setStroke(new BasicStroke(1.1f));
        g2.draw(card);
        g2.dispose();
    }

    // ------------------------------------------------------------------ binding

    /**
     * Connects the buttons to the controller.
     *
     * @param onRoll roll the dice (FR-15)
     * @param onBack leave the game (FR-03)
     */
    public void setActions(Runnable onRoll, Runnable onBack) {
        this.rollAction = onRoll;
        roll.addActionListener(e -> onRoll.run());
        back.addActionListener(e -> onBack.run());
    }

    /**
     * Bonus B13: what the pause button and the Esc key do (the controller pauses or resumes the game).
     *
     * @param onPause pause, or resume when the game is paused
     */
    public void setPauseAction(Runnable onPause) {
        this.pauseAction = onPause;
        pause.addActionListener(e -> onPause.run());
    }

    /** B13: the Sound switch can also be changed in the pause menu; the board's switch follows it. */
    public void syncSound() {
        sound.setSelected(!View.components.Sfx.isMuted());
    }

    public void bind(GameModel state) {
        this.state = state;
        setImage("sea-" + state.difficulty().name().toLowerCase());
        board.setGame(state);
        chat.bind(state);
        Difficulty d = state.difficulty();
        levelPill.setText(d.label().toUpperCase());
        levelPill.setPillColors(Theme.level(d), Color.WHITE);
        boardSize.setText(d.gridSize() + " x " + d.gridSize() + " board");
        trackInfo.setText("Track: " + d.trackFormula() + " squares");
        boolean special = d.specialDie() != DieType.NONE;
        specialDie.setType(special ? d.specialDie() : DieType.ULTRA_BOOST);
        specialCaption.setText(special ? specialLabel(d.specialDie()) : "UltraBoost (1-6)");
        buildLegend();
        resetDice();
        refresh();
    }

    private static String specialLabel(DieType type) {
        return type == DieType.BOOST ? "Boost (1-3)" : "UltraBoost (1-6)";
    }

    private void buildLegend() {
        legend.removeAll();
        Difficulty d = state.difficulty();
        legend.add(legendRow(new LegendIcon(SquareType.START, null), "Start square", 4));
        legend.add(legendRow(new LegendIcon(SquareType.PROTECTION, null), "Protection (safe)",
                d.protectionSquares()));
        legend.add(legendRow(new LegendIcon(SquareType.ARROW, null), "Arrow: turn inward",
                d.arrowSquares()));
        if (d.questionSquares() > 0) {
            legend.add(legendRow(new LegendIcon(SquareType.QUESTION, null), "Question E / M / H",
                    d.questionSquares()));
        }
        if (d.surpriseSquares() > 0) {
            legend.add(legendRow(new LegendIcon(SquareType.SURPRISE, null), "Surprise (safe)",
                    d.surpriseSquares()));
        }
        legend.add(legendRow(new LegendIcon(SquareType.HOME_PATH, null), "Home path", 6));
        if (d.outerRings() > 0) {
            // On Medium and Hard the official diagram still draws the classic start square of each colour,
            // although a piece starts on the outer corner there and this square does nothing. Without this
            // row it is the one coloured square on the board with no explanation (FR-14).
            legend.add(legendRow(new LegendIcon(SquareType.TRACK, Theme.player(PlayerColor.RED)), "Old start (no effect)", 4));
        }
        legend.revalidate();
    }

    /** A square, what it means and how many there are (FR-14). */
    private static JComponent legendRow(Icon icon, String text, int count) {
        JPanel row = new JPanel(new BorderLayout(7, 0));
        row.setOpaque(false);
        row.add(new JLabel(icon), BorderLayout.WEST);
        row.add(UiKit.label(text, Theme.font(Font.PLAIN, 12.5f), Color.WHITE), BorderLayout.CENTER);
        row.add(UiKit.label("x" + count, Theme.font(Font.BOLD, 12.5f), new Color(0xFFE27A)), BorderLayout.EAST);
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 19));
        return row;
    }

    /** Updates the turn card, the player list and the roll button colour. */
    public void refresh() {
        if (state == null) {
            return;
        }
        Player current = state.currentPlayer();
        List<Player> players = state.players();
        turnCard.show(current, players.indexOf(current) + 1, players.size(), state.isGameOver());
        if (current != shownTurn) {
            shownTurn = current;
            VisualEvents.fire(VisualEvents.Type.TURN_CHANGED);
        }
        playerList.removeAll();
        for (Player p : players) {
            playerList.add(new PlayerRow(p, p == current && !state.isGameOver(), state.board().finishIndex()));
            playerList.add(UiKit.vgap(3));
        }
        playerList.revalidate();
        playerList.repaint();
        DiceRoll last = state.lastRoll();
        DieType shown = last != null && last.hasSpecial() ? last.specialType() : state.difficulty().specialDie();
        boolean special = shown != DieType.NONE;
        specialBox.setVisible(special);
        times.setVisible(special);
        if (special) {
            specialDie.setType(shown);
            specialCaption.setText(specialLabel(shown));
        }
    }

    /** Dims the dice and shows the hint before a roll. */
    public void resetDice() {
        celebrate = 0;
        regularDie.setDimmed(true);
        specialDie.setDimmed(true);
        formula.setText("Roll the dice");
        formulaDetail.setText(state != null && state.difficulty().specialDie() != DieType.NONE
                ? "Steps = Regular x (" + state.difficulty().specialDie().label() + " - 1)"
                : "Steps = Regular die");
    }

    /** Shows the dice values and the calculated movement (FR-17). */
    public void showRoll(DiceRoll r) {
        regularDie.setValue(r.regular());
        regularDie.setDimmed(false);
        if (r.hasSpecial()) {
            specialDie.setType(r.specialType());
            specialDie.setValue(r.special());
            specialDie.setDimmed(false);
        }
        boolean six = r.regular() == 6 && !r.cancelled();
        celebrate = six || r.hasSpecial() && !r.cancelled() && r.special() == r.specialType().faces() ? 1f : 0f;
        if (six) {
            VisualEvents.fire(VisualEvents.Type.SIX_ROLLED);
        }
        diceStage.repaint();
        if (r.cancelled()) {
            formula.setText("Third 6 in a row");
            formulaDetail.setText("This roll is cancelled (rule of 6)");
            return;
        }
        if (r.hasSpecial()) {
            formula.setText(r.regular() + " × (" + r.special() + " − 1) = " + r.movement() + " steps");
            formulaDetail.setText(r.surpriseRoll()
                    ? "Surprise extra roll with the UltraBoost die"
                    : r.movement() == 0 ? (r.regular() == 6 ? "0 steps, but a 6 can bring a piece out"
                    : "0 steps: no piece moves this time")
                    : "Home-path pieces move " + r.regular() + " (regular die only)");
        } else {
            formula.setText("Move " + r.movement() + (r.movement() == 1 ? " step" : " steps"));
            formulaDetail.setText(r.regular() == 6 ? "A 6 can bring a piece out of the castle" : "Regular die = " + r.regular());
        }
    }

    public void setStatus(String text, StatusKind kind) {
        Icons.Type icon = switch (kind) {
            case SUCCESS -> Icons.Type.CHECK;
            case WARNING -> Icons.Type.WARNING;
            case ERROR -> Icons.Type.CROSS;
            default -> Icons.Type.INFO;
        };
        Color color = switch (kind) {
            case SUCCESS -> new Color(0x6EE7A5);
            case WARNING -> new Color(0xFFC861);
            case ERROR -> new Color(0xFF9A9E);
            default -> new Color(0xA9C1FF);
        };
        statusIcon.setIcon(Icons.get(icon, 22, color));
        UiKit.setWrapped(statusText, text, (compact() ? COMPACT_RIGHT : RIGHT_WIDTH) - 90);
    }

    public String statusText() {
        return statusText.getText().replaceAll("<[^>]+>", "").replace("&amp;", "&");
    }

    public void setElapsed(String hhmmss) {
        timer.setText(hhmmss);
    }

    /**
     * Enables the roll button and Main Menu (disabled only while dice or pieces move).
     *
     * <p>Swing gives the focus of a button that is disabled to the next control, here "Writing as" in the chat row,
     * which would then take the next Space (RC4). So the focus waits on the board, where Space, M and 1-4 work,
     * and returns to Roll Dice for the next roll. A player who is writing in the chat keeps it.
     *
     * @param rollEnabled whether the Roll button is enabled
     * @param backEnabled whether the Main Menu button is enabled
     */
    public void setControls(boolean rollEnabled, boolean backEnabled) {
        boolean rollLosesFocus = !rollEnabled && roll.isFocusOwner();
        roll.setEnabled(rollEnabled);
        back.setEnabled(backEnabled);
        if (rollLosesFocus) {
            board.requestFocusInWindow();
        } else if (rollEnabled && board.isFocusOwner()) {
            roll.requestFocusInWindow();
        }
    }

    public BoardComponent board() {
        return board;
    }

    public DiceComponent regularDie() {
        return regularDie;
    }

    public DiceComponent specialDie() {
        return specialDie;
    }

    public CustomButton rollButton() {
        return roll;
    }

    /** @return the piece chat of this game */
    public PieceChatPanel chat() {
        return chat;
    }

    /** @return bonus B11: the players' chat row under the piece chat */
    public ChatBar chatBar() {
        return chatBar;
    }

    /** @return bonus B11: the layer over the board where emoji reactions float */
    public ReactionLayer reactions() {
        return reactions;
    }

    /**
     * Bonus B11: the board with the reaction layer on top, both at the panel's full bounds. The panel does not
     * use Swing's optimised drawing, which assumes children never overlap: a board repaint (an animation) must
     * not paint over a floating emoji.
     */
    private JComponent boardWithReactions() {
        JPanel stack = new JPanel(null) {
            @Override
            public void doLayout() {
                for (Component c : getComponents()) {
                    c.setBounds(0, 0, getWidth(), getHeight());
                }
            }

            @Override
            public boolean isOptimizedDrawingEnabled() {
                return false;
            }

            @Override
            public Dimension getPreferredSize() {
                return board.getPreferredSize();
            }

            @Override
            public Dimension getMinimumSize() {
                return board.getMinimumSize();
            }
        };
        stack.setOpaque(false);
        stack.add(reactions);        // the first child is painted last, so it is on top
        stack.add(board);
        return stack;
    }

    @Override
    public void onShow() {
        board.refreshStatic();
        roll.requestFocusInWindow();
    }

    // ------------------------------------------------------------------ parts

    /** Turn indicator in the active player's colour (FR-15, NFR-24: colour plus name). */
    private static final class TurnCard extends JPanel {
        private final JLabel eyebrowLabel = UiKit.label("CURRENT TURN", eyebrow(), Color.WHITE);
        private final JLabel name = UiKit.label(" ", Theme.brand(26f), Color.WHITE);
        private final JLabel detail = UiKit.label(" ", Theme.font(Font.PLAIN, 14f), Color.WHITE);
        private final JLabel pawn = new JLabel();
        private PlayerColor color = PlayerColor.RED;

        TurnCard() {
            super(new BorderLayout(12, 0));
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
            JPanel texts = new JPanel();
            texts.setOpaque(false);
            texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
            texts.add(eyebrowLabel);
            texts.add(UiKit.vgap(2));
            name.setName("game.turnName");
            texts.add(name);
            texts.add(detail);
            add(pawn, BorderLayout.WEST);
            add(texts, BorderLayout.CENTER);
            setMaximumSize(new Dimension(RIGHT_WIDTH, 104));
            setPreferredSize(new Dimension(RIGHT_WIDTH, 104));
        }

        void show(Player p, int index, int total, boolean over) {
            color = p.color();
            eyebrowLabel.setText(over ? "GAME OVER" : "CURRENT TURN");
            eyebrowLabel.setForeground(Theme.SHARK_YELLOW);
            // A long name gets smaller letters before it is ever cut short.
            float size = 26f;
            int room = (getWidth() > 0 ? getWidth() : COMPACT_RIGHT) - 118;
            while (size > 13f && getFontMetrics(Theme.brandFor(p.name(), size)).stringWidth(p.name()) > room) {
                size--;
            }
            name.setFont(Theme.brandFor(p.name(), size));
            name.setText(p.name());
            detail.setText(Brand.sharkName(color) + "  •  " + color.label() + "  •  " + index + " of " + total);
            detail.setFont(Theme.font(Font.PLAIN, 13f));
            detail.setForeground(Theme.TEXT_ON_DARK_MUTED);
            pawn.setIcon(medallion(color, 72));
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            Color base = Theme.player(color);
            RoundRectangle2D shape = new RoundRectangle2D.Double(1.5, 1.5, getWidth() - 3, getHeight() - 3, 18, 18);
            g2.setPaint(new GradientPaint(0, 0, Theme.mix(Theme.playerDark(color), Theme.NAVY, 0.15),
                    getWidth(), getHeight(), Theme.mix(Theme.playerDark(color), Theme.NAVY, 0.82)));
            g2.fill(shape);
            // The active player's colour glows around the card.
            g2.setColor(Theme.alpha(base, 90));
            g2.setStroke(new BasicStroke(5f));
            g2.draw(shape);
            g2.setColor(Theme.mix(base, Color.WHITE, 0.25));
            g2.setStroke(new BasicStroke(2f));
            g2.draw(shape);
            g2.dispose();
        }
    }

    private static Icon medallion(PlayerColor color, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Brand.paintMedallion((java.awt.Graphics2D) g, color, x + size / 2.0, y + size / 2.0, size / 2.0 - 3);
            }

            @Override
            public int getIconWidth() {
                return size;
            }

            @Override
            public int getIconHeight() {
                return size;
            }
        };
    }

    /** Row of the player list: pawn, name, pieces at home, turn/skip/rank tags. */
    private static final class PlayerRow extends JPanel {
        private final boolean active;
        private final PlayerColor color;

        /** How far the player's four sharks have come together, 0 to 1. */
        private final double progress;
        private final int home;
        private final JPanel tags;
        private final JLabel label;

        /** Four rows, the legend and the cards above must all fit the smallest window. */
        private static final int ROW_HEIGHT = 39;

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(super.getPreferredSize().width, ROW_HEIGHT);
        }

        /** A long name gets smaller letters, down to a readable size, rather than being cut short. */
        @Override
        public void doLayout() {
            int room = getWidth() - getInsets().left - getInsets().right - 32 - 8;
            float size = 14f;
            while (size > 10f && label.getFontMetrics(Theme.font(Font.BOLD, size)).stringWidth(label.getText()) > room) {
                size -= 0.5f;
            }
            label.setFont(Theme.font(Font.BOLD, size));
            super.doLayout();
        }

        PlayerRow(Player p, boolean active, int finishIndex) {
            super(new BorderLayout(8, 0));
            double swum = 0;
            for (Model.Piece piece : p.pieces()) {
                swum += piece.finished() ? 1 : piece.inCastle() ? 0 : Math.min(1.0, piece.progress() / (double) finishIndex);
            }
            this.progress = swum / Math.max(1, p.pieces().size());
            this.home = p.finishedCount();
            this.active = active;
            this.color = p.color();
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(1, 4, 4, 4));
            add(new JLabel(medallion(p.color(), 32)), BorderLayout.WEST);
            JLabel name = UiKit.label(p.name(), Theme.font(Font.BOLD, 14f), Color.WHITE);
            name.setToolTipText(p.name() + " (" + p.color().label() + ", " + Brand.sharkName(p.color())
                    + "), " + Math.round(progress * 100) + "% of the race swum");
            name.setName("game.playerName." + p.color());
            JPanel words = new JPanel(new BorderLayout());
            words.setOpaque(false);
            words.add(name, BorderLayout.NORTH);
            add(words, BorderLayout.CENTER);
            JPanel tags = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
            tags.setOpaque(false);
            if (p.rank() > 0) {
                tags.add(UiKit.pill("#" + p.rank(), Theme.GOLD, Theme.TEXT));
            } else if (p.skipNextTurn()) {
                tags.add(UiKit.pill("SKIPS", new Color(0xFFC861), Theme.TEXT));
            } else if (active) {
                JLabel now = new JLabel(new TurnGlyph(Theme.mix(Theme.player(p.color()), Color.WHITE, 0.45)));
                now.setToolTipText("Playing now");
                now.getAccessibleContext().setAccessibleName("Playing now");
                tags.add(now);
            }
            tags.add(UiKit.label(p.finishedCount() + "/4", Theme.font(Font.BOLD, 13f), Theme.TEXT_ON_DARK_MUTED));
            tags.setToolTipText("Pieces at the finish");
            words.add(tags, BorderLayout.EAST);          // under the name, beside the race lane
            this.tags = tags;
            this.label = name;
            setAlignmentX(Component.LEFT_ALIGNMENT);
            setMaximumSize(new Dimension(Integer.MAX_VALUE, ROW_HEIGHT));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            RoundRectangle2D card = new RoundRectangle2D.Double(0.7, 0.7, getWidth() - 1.4, getHeight() - 1.4, 12, 12);
            g2.setColor(active ? Theme.alpha(Theme.player(color), 80) : new Color(255, 255, 255, 14));
            g2.fill(card);
            g2.setColor(active ? Theme.mix(Theme.player(color), Color.WHITE, 0.3) : new Color(255, 255, 255, 36));
            g2.setStroke(new BasicStroke(active ? 1.8f : 1f));
            g2.draw(card);
            // The race: a lane from the yacht to the finish, filled as far as the four sharks have swum.
            double x = 46;
            double y = getHeight() - 8;
            double w = getWidth() - x - tags.getWidth() - 12;
            g2.setColor(new Color(0, 0, 0, 120));
            g2.fill(new RoundRectangle2D.Double(x, y, w, 4, 4, 4));
            g2.setColor(Theme.mix(Theme.player(color), Color.WHITE, 0.2));
            g2.fill(new RoundRectangle2D.Double(x, y, Math.max(home > 0 || progress > 0 ? 4 : 0, w * progress), 4, 4,
                    4));
            g2.setColor(new Color(255, 255, 255, 150));
            for (int i = 1; i <= 4; i++) {
                g2.fill(new Rectangle2D.Double(x + w * i / 4 - 1, y - 1, 1.4, 6));
            }
            g2.dispose();
        }
    }

    /** A small triangle that marks the player whose turn it is, a shape as well as a colour (NFR-24). */
    private record TurnGlyph(Color color) implements Icon {
        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(color);
            g2.fillPolygon(new int[] {x + 1, x + 11, x + 1}, new int[] {y, y + 6, y + 12}, 3);
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 12;
        }

        @Override
        public int getIconHeight() {
            return 12;
        }
    }

    /** Small board-cell icon used in the legend. */
    private static final class LegendIcon implements Icon {
        private final SquareType type;
        private final Color fill;

        /**
         * @param type the square type to draw
         * @param fill the cell colour, or null for the colour this type uses on the board
         */
        LegendIcon(SquareType type, Color fill) {
            this.type = type;
            this.fill = fill;
        }

        @Override
        public void paintIcon(Component c, Graphics g, int x, int y) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.translate(x, y);
            g2.scale(0.74, 0.74);
            g2.translate(-x, -y);
            double s = 22;
            Color cellColor = fill != null ? fill : switch (type) {
                case START -> Theme.player(PlayerColor.RED);
                case HOME_PATH -> Theme.player(PlayerColor.BLUE);
                default -> Color.WHITE;
            };
            if (type == SquareType.QUESTION) {
                double w = s / 3.0;
                Difficulty[] levels = Difficulty.values();
                for (int i = 0; i < 3; i++) {
                    g2.setColor(Theme.levelLight(levels[i]));
                    g2.fill(new Rectangle2D.Double(x + i * w, y, w, s));
                    g2.setColor(Theme.level(levels[i]));
                    g2.fill(Icons.glyph("?", Theme.font(Font.BOLD, 30f), x + i * w + w / 2, y + s / 2, s * 0.55));
                }
                g2.setColor(Theme.BOARD_LINE);
                g2.draw(new Rectangle2D.Double(x, y, s, s));
                g2.dispose();
                return;
            }
            g2.setColor(cellColor);
            g2.fill(new RoundRectangle2D.Double(x, y, s, s, 5, 5));
            g2.setColor(Theme.BOARD_LINE);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(new RoundRectangle2D.Double(x, y, s, s, 5, 5));
            switch (type) {
                case START -> {
                    g2.setColor(Color.WHITE);
                    g2.fill(Icons.glyph("#", Theme.font(Font.BOLD, 30f), x + s / 2, y + s / 2, s * 0.6));
                }
                case PROTECTION -> {
                    java.awt.Shape star = Icons.star(x + s / 2, y + s / 2 + 0.6, s * 0.38, s * 0.16, 5);
                    g2.setColor(Theme.STAR);
                    g2.setStroke(new BasicStroke(1.3f));
                    g2.draw(star);
                }
                case ARROW -> Icons.paint(g2, Icons.Type.ARROW_RIGHT, x + 2, y + 2, s - 4, Theme.player(PlayerColor.GREEN));
                case SURPRISE -> Icons.gift(g2, x + 3, y + 2.5, s - 6, Theme.SURPRISE);
                default -> {
                    // plain coloured cell
                }
            }
            g2.dispose();
        }

        @Override
        public int getIconWidth() {
            return 18;
        }

        @Override
        public int getIconHeight() {
            return 18;
        }
    }

    /** B13: the usual pause sign, two rounded bars (the icon set has none). */
    static final class PauseGlyph implements javax.swing.Icon {
        private final int size;
        private final Color color;

        PauseGlyph(int size, Color color) {
            this.size = size;
            this.color = color;
        }

        @Override
        public void paintIcon(Component c, java.awt.Graphics g0, int x, int y) {
            java.awt.Graphics2D g = (java.awt.Graphics2D) g0.create();
            Theme.antialias(g);
            g.setColor(color);
            double w = size * 0.3;
            double r = size * 0.12;
            g.fill(new java.awt.geom.RoundRectangle2D.Double(x + size * 0.12, y, w, size, r, r));
            g.fill(new java.awt.geom.RoundRectangle2D.Double(x + size * 0.58, y, w, size, r, r));
            g.dispose();
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
    }
}
