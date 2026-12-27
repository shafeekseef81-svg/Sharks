package View;

import View.ocean.OceanBackdrop;
import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Point;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JLayer;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.JSlider;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.plaf.LayerUI;

import Model.WinForecast;
import Model.DiceRoll;
import Model.DieType;
import Model.GameModel;
import Model.MatchReplayer;
import Model.MatchReplayer.KeyMoment;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.QuestionResult;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.DiceComponent;
import View.components.SlimScrollBarUI;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;

/**
 * Bonus B17: the Match Replay screen. It only draws what it is given and reports what the user asked for;
 * {@code Controller.ReplayController} does the playing. Pieces move with the game's own board animations, and not
 * at all with reduced motion.
 *
 * <p>Owner: Mohamed Zereny.
 */
public class ReplayView extends JPanel implements ScreenView {

    /** What the user can ask for. */
    public interface Actions {
        void back();

        void playPause();

        /** @param direction -1 or 1 */
        void step(int direction);

        /** @param direction -1 or 1 */
        void moment(int direction);

        void seek(int step);

        void speed(int factor);

        void wrongAnswersOnly(boolean on);

        /** @param highlights {@code true} for the highlights, {@code false} for the full match */
        void mode(boolean highlights);

        /** The screen is no longer visible. */
        void hidden();
    }

    private static final int SIDE_WIDTH = 470;
    private static final int TEXT_WIDTH = 320;

    private final CustomButton back = button("Back", "replay.back", "Back to the results", CustomButton.Variant.LIGHT);
    private final CustomButton prevMoment = button("Prev key", "replay.prevMoment", "Previous key moment (P)",
            CustomButton.Variant.LIGHT);
    private final CustomButton stepBack = button("\u22121 step", "replay.stepBack", "One step back (Left)",
            CustomButton.Variant.LIGHT);
    private final CustomButton play = button("Play", "replay.play", "Play or pause (Space)",
            CustomButton.Variant.PRIMARY);
    private final CustomButton stepForward = button("+1 step", "replay.stepForward", "One step forward (Right)",
            CustomButton.Variant.LIGHT);
    private final CustomButton nextMoment = button("Next key", "replay.nextMoment", "Next key moment (N)",
            CustomButton.Variant.LIGHT);
    private final ToggleChip[] speeds = {new ToggleChip("1x", true), new ToggleChip("2x", true),
            new ToggleChip("4x", true)};
    private final ToggleChip wrongOnly = new ToggleChip("Wrong only", true);
    private final ToggleChip highlights = new ToggleChip("Highlights", true);
    private final ToggleChip fullMatch = new ToggleChip("Full match", true);
    private final CustomButton again = button("Watch again", "replay.again", "Watch the highlights again",
            CustomButton.Variant.PRIMARY);
    private final CustomButton watchFull = button("Full match", "replay.watchFull", "Watch the full match",
            CustomButton.Variant.LIGHT);
    private final JLabel caption = UiKit.label(" ", Theme.font(Font.BOLD, 16f), Color.WHITE);
    private final java.awt.CardLayout stage = new java.awt.CardLayout();
    private final JPanel stagePanel = clear(stage);
    private final JPanel summary = clear(new java.awt.GridBagLayout());

    private final BoardComponent board = new BoardComponent();
    private final JLayer<JComponent> boardLayer;
    private final Timeline timeline = new Timeline();
    private final JLabel counter = UiKit.label(" ", Theme.font(Font.BOLD, 14f), Theme.TEXT_ON_DARK_MUTED);
    private final JLabel turn = UiKit.label(" ", Theme.font(Font.BOLD, 18f), Color.WHITE);
    private final JLabel next = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.TEXT_ON_DARK_MUTED);
    private final DiceComponent regularDie = new DiceComponent(DieType.REGULAR, 36);
    private final DiceComponent specialDie = new DiceComponent(DieType.BOOST, 36);
    private final JLabel diceText = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.TEXT_ON_DARK_MUTED);
    private final JLabel description = UiKit.label(" ", Theme.font(Font.PLAIN, 14f), Color.WHITE);
    private final CustomPanel card = new CustomPanel(new BorderLayout(0, 4), CustomPanel.Style.GLASS);
    private final JLabel question = UiKit.label(" ", Theme.font(Font.BOLD, 13f), Color.WHITE);
    private final JLabel chosen = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Color.WHITE);
    private final JLabel correct = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Color.WHITE);
    private final DefaultListModel<KeyMoment> moments = new DefaultListModel<>();
    private final JList<KeyMoment> momentList = new JList<>(moments);
    private boolean scrollingList;
    private Actions actions;
    private Piece moved;
    /** The pieces captured in the shown step: where each one stood, and the piece now back in its castle. */
    private final List<MoveResult.Capture> captured = new java.util.ArrayList<>();
    private boolean drawing;

    public ReplayView() {
        setLayout(new BorderLayout());
        OceanBackdrop content = new OceanBackdrop(new BorderLayout(14, 8), OceanBackdrop.Scene.DEEP);
        content.setBorder(BorderFactory.createEmptyBorder(12, 16, 12, 16));
        add(content);

        board.setInteractive(false);
        board.setName("replay.board");
        boardLayer = new JLayer<>(board, new Marks());
        summary.setName("replay.summary");
        stagePanel.add(boardLayer, "board");
        stagePanel.add(summary, "summary");
        content.add(stagePanel, BorderLayout.CENTER);
        content.add(sidePanel(), BorderLayout.EAST);
        installKeys();
        for (ToggleChip chip : new ToggleChip[] {speeds[0], speeds[1], speeds[2], wrongOnly, highlights, fullMatch}) {
            chip.setSelectedColor(View.ocean.OceanStyle.GOLD);
        }
        goldPrimaries(this);
    }

    /** The primary buttons of this screen take the gold of the ocean screens. */
    private static void goldPrimaries(java.awt.Container parent) {
        for (java.awt.Component child : parent.getComponents()) {
            if (child instanceof CustomButton button && button.variant() == CustomButton.Variant.PRIMARY) {
                button.setAccent(View.ocean.OceanStyle.GOLD);
            } else if (child instanceof java.awt.Container inner) {
                goldPrimaries(inner);
            }
        }
    }

    /** Back, title and speed; the two modes and the filter. */
    private void addHeader(JPanel column) {
        JPanel header = clear(new BorderLayout(10, 0));
        header.add(back, BorderLayout.WEST);
        JLabel title = UiKit.label("Match Replay", Theme.font(Font.BOLD, 20f), Color.WHITE);
        title.setName("screen.title");
        header.add(title, BorderLayout.CENTER);
        JPanel chips = clear(new FlowLayout(FlowLayout.RIGHT, 4, 2));
        ButtonGroup group = new ButtonGroup();
        for (int i = 0; i < speeds.length; i++) {
            int factor = 1 << i;
            speeds[i].setName("replay.speed" + factor);
            speeds[i].getAccessibleContext().setAccessibleName("Speed " + factor + " times");
            speeds[i].addActionListener(e -> actions.speed(factor));
            group.add(speeds[i]);
            chips.add(speeds[i]);
        }
        speeds[0].setSelected(true);
        header.add(chips, BorderLayout.EAST);
        add(column, header);

        JPanel modeRow = clear(new FlowLayout(FlowLayout.LEFT, 4, 4));
        ButtonGroup modes = new ButtonGroup();
        highlights.setName("replay.mode.highlights");
        fullMatch.setName("replay.mode.full");
        highlights.addActionListener(e -> actions.mode(true));
        fullMatch.addActionListener(e -> actions.mode(false));
        for (ToggleChip chip : new ToggleChip[] {highlights, fullMatch}) {
            modes.add(chip);
            modeRow.add(chip);
        }
        wrongOnly.setName("replay.wrongOnly");
        wrongOnly.getAccessibleContext().setAccessibleName("Jump between wrong answers only");
        wrongOnly.addActionListener(e -> actions.wrongAnswersOnly(wrongOnly.isSelected()));
        modeRow.add(wrongOnly);
        add(column, modeRow);
    }

    private JPanel sidePanel() {
        JPanel info = clear(null);
        info.setLayout(new BoxLayout(info, BoxLayout.Y_AXIS));
        addHeader(info);
        caption.setName("replay.caption");
        add(info, caption);
        turn.setName("replay.turn");
        next.setName("replay.next");
        next.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12)); // as for the dice text below
        counter.setName("replay.counter");
        add(info, turn);
        JPanel where = clear(new FlowLayout(FlowLayout.LEFT, 0, 0));
        where.add(counter);
        where.add(javax.swing.Box.createHorizontalStrut(14));
        where.add(next);
        add(info, where);
        JPanel dice = clear(new FlowLayout(FlowLayout.LEFT, 6, 0));
        dice.add(regularDie);
        dice.add(specialDie);
        // Room for the antialiased text, which is drawn a little wider than it is measured.
        diceText.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 12));
        diceText.setName("replay.dice");
        dice.add(diceText);
        add(info, dice);
        description.setName("replay.description");
        description.setBorder(BorderFactory.createEmptyBorder(0, 0, 2, 0));
        add(info, description);
        card.setPadding(4, 10, 4, 10);
        card.setName("replay.question");
        question.setName("replay.question.text");
        chosen.setName("replay.question.chosen");
        correct.setName("replay.question.correct");
        card.add(question, BorderLayout.NORTH);
        card.add(chosen, BorderLayout.CENTER);
        card.add(correct, BorderLayout.SOUTH);
        card.setVisible(false);
        add(info, card);

        momentList.setName("replay.moments");
        momentList.getAccessibleContext().setAccessibleName("Key moments");
        momentList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        momentList.setBackground(View.ocean.OceanStyle.NAVY);
        momentList.setForeground(View.ocean.OceanStyle.TEXT);
        momentList.setSelectionBackground(new Color(0x1D4E7A));
        momentList.setSelectionForeground(Color.WHITE);
        momentList.setFixedCellHeight(24);
        momentList.setCellRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean selected,
                                                          boolean focused) {
                super.getListCellRendererComponent(list, value, index, selected, focused);
                KeyMoment m = (KeyMoment) value;
                setText("Step " + m.step() + ": " + UiKit.ltr(m.label()));
                setIcon(markIcon(m.type()));
                setFont(Theme.font(Font.PLAIN, 13f));
                return this;
            }
        });
        momentList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (momentList.locationToIndex(e.getPoint()) >= 0) {
                    openSelectedMoment();
                }
            }
        });
        JScrollPane scroll = new JScrollPane(momentList, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        // The list changes height after it was scrolled (a smaller window, a taller card or caption), and
        // Swing does not scroll again by itself; so every layout of the viewport brings the moment back.
        JViewport viewport = new JViewport() {
            @Override
            public void doLayout() {
                super.doLayout();
                keepCurrentMomentInView();
            }
        };
        viewport.setView(momentList);
        scroll.setViewport(viewport);
        scroll.getVerticalScrollBar().setUI(new SlimScrollBarUI());
        scroll.getVerticalScrollBar().setPreferredSize(new Dimension(10, 0));

        JPanel under = clear(new BorderLayout(0, 4));
        timeline.setName("replay.timeline");
        timeline.getAccessibleContext().setAccessibleName("Replay timeline");
        under.add(timeline, BorderLayout.CENTER);
        JPanel controls = clear(new GridLayout(1, 0, 4, 0));
        for (CustomButton button : new CustomButton[] {prevMoment, stepBack, play, stepForward, nextMoment}) {
            button.setBorder(BorderFactory.createEmptyBorder(8, 2, 8, 2));
            button.setFont(Theme.font(Font.BOLD, 12.5f));
            controls.add(button);
        }
        under.add(controls, BorderLayout.SOUTH);

        JPanel side = clear(new BorderLayout(0, 4));
        side.add(info, BorderLayout.NORTH);
        side.add(scroll, BorderLayout.CENTER);
        side.add(under, BorderLayout.SOUTH);
        side.setPreferredSize(new Dimension(SIDE_WIDTH, 0));
        return side;
    }

    private static void add(JPanel column, JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        column.add(c);
    }

    private static JPanel clear(java.awt.LayoutManager layout) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        if (layout != null) {
            p.setLayout(layout);
        }
        return p;
    }

    private static CustomButton button(String text, String name, String accessible, CustomButton.Variant variant) {
        CustomButton b = new CustomButton(text, variant);
        b.setName(name);
        b.setToolTipText(accessible);
        b.getAccessibleContext().setAccessibleName(accessible);
        return b;
    }

    /** Connects the screen to the controller. */
    public void setActions(Actions a) {
        this.actions = a;
        back.addActionListener(e -> a.back());
        play.addActionListener(e -> a.playPause());
        stepBack.addActionListener(e -> a.step(-1));
        stepForward.addActionListener(e -> a.step(1));
        prevMoment.addActionListener(e -> a.moment(-1));
        nextMoment.addActionListener(e -> a.moment(1));
        again.addActionListener(e -> a.mode(true));
        watchFull.addActionListener(e -> a.mode(false));
    }

    // ------------------------------------------------------------------ keyboard

    /**
     * Space, Left, Right, P, N and Esc work wherever the focus is; Enter activates the focused control. The
     * controls' own Space and arrow keys are replaced, so one key never means two things here.
     */
    private void installKeys() {
        bind(this, WHEN_IN_FOCUSED_WINDOW, null);
        for (CustomButton b : new CustomButton[] {back, prevMoment, stepBack, play, stepForward, nextMoment}) {
            bind(b, WHEN_FOCUSED, b::doClick);
        }
        for (ToggleChip chip : new ToggleChip[] {speeds[0], speeds[1], speeds[2], highlights, fullMatch}) {
            bind(chip, WHEN_FOCUSED, chip::doClick);
        }
        bind(again, WHEN_FOCUSED, again::doClick);
        bind(watchFull, WHEN_FOCUSED, watchFull::doClick);
        bind(wrongOnly, WHEN_FOCUSED, wrongOnly::doClick);
        bind(momentList, WHEN_FOCUSED, this::openSelectedMoment);
        bind(timeline, WHEN_FOCUSED, () -> { });
    }

    private void bind(JComponent c, int condition, Runnable enter) {
        key(c, condition, KeyEvent.VK_SPACE, "replay.space", () -> actions.playPause());
        key(c, condition, KeyEvent.VK_LEFT, "replay.left", () -> actions.step(-1));
        key(c, condition, KeyEvent.VK_RIGHT, "replay.right", () -> actions.step(1));
        key(c, condition, KeyEvent.VK_P, "replay.p", () -> actions.moment(-1));
        key(c, condition, KeyEvent.VK_N, "replay.n", () -> actions.moment(1));
        key(c, condition, KeyEvent.VK_ESCAPE, "replay.esc", () -> actions.back());
        if (enter != null) {
            key(c, condition, KeyEvent.VK_ENTER, "replay.enter", enter);
            c.getInputMap(condition).put(KeyStroke.getKeyStroke("released SPACE"), "none");
        }
    }

    private static void key(JComponent c, int condition, int code, String name, Runnable action) {
        c.getInputMap(condition).put(KeyStroke.getKeyStroke(code, 0), name);
        c.getActionMap().put(name, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    private void openSelectedMoment() {
        KeyMoment m = momentList.getSelectedValue();
        if (m != null) {
            actions.seek(m.step());
        }
    }

    // ------------------------------------------------------------------ drawing

    /** A new match: its length and the marks of its key moments. */
    public void setMatch(int stepCount, List<KeyMoment> all) {
        drawing = true;
        timeline.setMatch(stepCount, all);
        drawing = false;
    }

    /** B20: shows the win chances under the board's controls; {@code null} while they are being worked out. */
    public void setTide(WinForecast.Tide tide, List<Player> players) {
        timeline.setTide(tide, players);
    }

    /** B20: the win chances could not be worked out. */
    public void setTideFailed() {
        timeline.failed = true;
        timeline.repaint();
    }

    /** The key moments listed (all of them, or the wrong answers only). */
    public void setMomentList(List<KeyMoment> listed) {
        moments.clear();
        moments.addAll(listed);
    }

    /** Shows the game as it is at {@code position}. */
    public void draw(GameModel game, int position, MatchReplayer.Step step) {
        drawing = true;
        board.cancelAnimations();
        stage.show(stagePanel, "board");
        board.setGame(game);
        moved = step.move() == null ? null : same(game, step.move().piece());
        boardLayer.repaint();
        timeline.setValue(position);
        counter.setText("Step " + position + " of " + timeline.getMaximum());
        turn.setText(step.player() == null ? "Start of the match"
                : UiKit.ltr(game.playerOf(step.player()).name()) + " (" + step.player().label() + ")");
        next.setText(game.isGameOver() ? "Match over"
                : "Next: " + UiKit.ltr(game.currentPlayer().name()) + " (" + game.currentPlayer().color().label()
                        + ")");
        captured.clear();
        if (step.move() != null) {
            for (MoveResult.Capture c : step.move().captures()) {
                captured.add(new MoveResult.Capture(same(game, c.piece()), c.from()));
            }
        }
        drawDice(step.dice());
        UiKit.setWrapped(description, step.description(), TEXT_WIDTH + 20);
        drawQuestion(step.answer());
        revalidate();
        validate(); // the card and the description change the height of the list, so lay out before scrolling
        int current = -1;
        for (int i = 0; i < moments.size() && moments.get(i).step() <= position; i++) {
            current = i;
        }
        if (!momentList.isFocusOwner()) {
            if (current < 0) {
                momentList.clearSelection();
            } else {
                momentList.setSelectedIndex(current);
                keepCurrentMomentInView();
            }
        }
        drawing = false;
        repaint();
    }

    private void drawDice(DiceRoll roll) {
        boolean special = roll != null && roll.hasSpecial();
        regularDie.setValue(roll == null ? 0 : roll.regular());
        regularDie.setDimmed(roll == null);
        specialDie.setVisible(special);
        if (special) {
            specialDie.setType(roll.specialType());
            specialDie.setValue(roll.special());
        }
        diceText.setText(roll == null ? "Dice not rolled yet" : formula(roll));
    }

    /** How the steps come from the dice: Regular x (special die - 1), as {@link DiceRoll} computes it (FR-17). */
    static String formula(DiceRoll r) {
        String steps = r.movement() + (r.movement() == 1 ? " step" : " steps");
        String sum = r.hasSpecial()
                ? r.regular() + " \u00d7 (" + r.specialType().label() + " " + r.special() + " \u2212 1) = " + steps
                : "Regular die " + r.regular() + " = " + steps;
        return r.cancelled() ? "Third 6 in a row: roll cancelled" : sum;
    }

    private void drawQuestion(QuestionResult answer) {
        card.setVisible(answer != null);
        if (answer == null) {
            return;
        }
        UiKit.setWrapped(question, answer.question().text(), TEXT_WIDTH);
        String given = answer.chosenAnswer();
        UiKit.setWrapped(chosen, "Chosen: " + (given == null ? "no answer" : given), TEXT_WIDTH);
        chosen.setIcon(markIcon(answer.correct() ? KeyMoment.Type.ANSWER_RIGHT : KeyMoment.Type.ANSWER_WRONG));
        UiKit.setWrapped(correct, "Correct: " + answer.correctAnswer(), TEXT_WIDTH);
        correct.setIcon(markIcon(KeyMoment.Type.ANSWER_RIGHT));
    }

    /** The piece of {@code game} with the colour and index of {@code other}. */
    private static Piece same(GameModel game, Piece other) {
        return game.playerOf(other.color()).pieces().get(other.index());
    }

    // ------------------------------------------------------------------ movement

    /**
     * Plays the movement of the step just drawn, with the board animations of the game. Does nothing with
     * reduced motion: the pieces already stand where the step left them.
     */
    public void animate(GameModel game, MoveResult r, double pace) {
        if (r == null || r.kind() == MoveResult.Kind.NONE || Animations.reducedMotion) {
            return;
        }
        board.setPace(pace);
        Piece p = same(game, r.piece());
        for (MoveResult.Capture c : r.captures()) {
            board.holdPiece(same(game, c.piece()), board.cellCenter(c.from()));
        }
        Runnable captures = () -> {
            for (MoveResult.Capture c : r.captures()) {
                Piece taken = same(game, c.piece());
                board.animateJump(taken, board.cellCenter(c.from()), board.castleSpot(taken), () -> { });
            }
        };
        switch (r.kind()) {
            case STEPS -> {
                board.holdPiece(p, board.cellCenter(r.cells().get(0)));
                board.animateAlong(p, r.cells(), captures);
            }
            case EXIT_CASTLE -> jump(p, board.castleSpot(p), board.cellCenter(r.cells().get(0)), captures);
            case TO_CASTLE -> jump(p, board.cellCenter(r.fromCell()), board.castleSpot(p), captures);
            case TO_FINISH -> jump(p, board.cellCenter(r.fromCell()), board.finishSpot(p), captures);
            default -> captures.run();
        }
    }

    private void jump(Piece p, java.awt.geom.Point2D.Double from, java.awt.geom.Point2D.Double to, Runnable done) {
        board.holdPiece(p, from);
        board.animateJump(p, from, to, done);
    }

    /** Stops a movement half way; the board then shows the model. */
    public void stopAnimation() {
        board.cancelAnimations();
    }

    /** @return {@code true} while a piece is moving */
    public boolean animating() {
        return board.animating();
    }

    // ------------------------------------------------------------------ highlights

    /** Which mode is on, and how long each would take at speed 1x. */
    public void setMode(boolean highlightsOn, String highlightsTime, String fullTime) {
        highlights.setText("Highlights " + highlightsTime);
        fullMatch.setText("Full " + fullTime);
        (highlightsOn ? highlights : fullMatch).setSelected(true);
    }

    /** The line above the board. */
    public void setCaption(String text) {
        if (text.isEmpty()) {
            caption.setText(" ");
        } else {
            UiKit.setWrapped(caption, text, TEXT_WIDTH); // a long one takes two lines, whatever the font
        }
        validate(); // a second caption line makes the list lower: lay out now, which scrolls the list
    }

    /** Scrolls the list to the current moment, unless the user is moving through the list. */
    private void keepCurrentMomentInView() {
        // Scrolling validates the viewport, which can lay it out again and come back here: once is enough.
        if (!scrollingList && momentList.getSelectedIndex() >= 0 && !momentList.isFocusOwner()) {
            scrollingList = true;
            try {
                momentList.ensureIndexIsVisible(momentList.getSelectedIndex());
            } finally {
                scrollingList = false;
            }
        }
    }

    /** Before a highlight: nothing of the step may give away what is coming. */
    public void hideStep() {
        moved = null;
        captured.clear();
        card.setVisible(false);
        description.setText(" ");
        boardLayer.repaint();
    }

    /** The end of the highlights, in place of the board. */
    public void showSummary(String title, String[][] table) {
        board.cancelAnimations();
        summary.removeAll();
        java.awt.GridBagConstraints at = new java.awt.GridBagConstraints();
        at.insets = new java.awt.Insets(5, 12, 5, 12);
        at.gridwidth = table[0].length;
        at.gridy = 0;
        summary.add(UiKit.label(UiKit.ltr(title), Theme.font(Font.BOLD, 24f), Theme.GOLD), at);
        at.gridwidth = 1;
        for (int row = 0; row < table.length; row++) {
            at.gridy = row + 1;
            for (int col = 0; col < table[row].length; col++) {
                at.gridx = col;
                at.anchor = col == 0 ? java.awt.GridBagConstraints.LINE_START : java.awt.GridBagConstraints.CENTER;
                summary.add(UiKit.label(UiKit.ltr(table[row][col]),
                        Theme.font(row == 0 ? Font.BOLD : Font.PLAIN, 15f),
                        row == 0 ? Theme.TEXT_ON_DARK_MUTED : Color.WHITE), at);
            }
        }
        JPanel buttons = clear(new FlowLayout(FlowLayout.CENTER, 10, 0));
        buttons.add(again);
        buttons.add(watchFull);
        at.gridx = 0;
        at.gridy = table.length + 1;
        at.gridwidth = table[0].length;
        at.anchor = java.awt.GridBagConstraints.CENTER;
        at.insets = new java.awt.Insets(18, 0, 0, 0);
        summary.add(buttons, at);
        stage.show(stagePanel, "summary");
        revalidate();
        repaint();
    }

    /** Play or Pause on the main button. */
    public void setPlaying(boolean playing) {
        play.setText(playing ? "Pause" : "Play");
    }

    @Override
    public void onShow() {
        play.requestFocusInWindow();
    }

    /** {@code CardLayout} hides a screen with this, so leaving the screen by any path stops the playback. */
    @Override
    public void setVisible(boolean visible) {
        super.setVisible(visible);
        if (!visible && actions != null) {
            actions.hidden();
        }
    }

    // ------------------------------------------------------------------ marks

    /** Each kind of key moment has its own shape as well as its colour (WCAG 1.4.1). */
    static Shape markShape(KeyMoment.Type type, double cx, double cy, double s) {
        double h = s / 2;
        return switch (type) {
            case ANSWER_RIGHT -> new Ellipse2D.Double(cx - h, cy - h, s, s);
            case ANSWER_WRONG -> cross(cx, cy, h);
            case CAPTURE -> new Rectangle2D.Double(cx - h, cy - h, s, s);
            case SURPRISE -> polygon(cx, cy - h, cx + h, cy, cx, cy + h, cx - h, cy);
            case PIECE_FINISHED -> polygon(cx, cy - h, cx + h, cy + h, cx - h, cy + h);
            case PLAYER_FINISHED -> polygon(cx - h, cy - h, cx + h, cy - h, cx, cy + h);
            case GAME_OVER -> View.components.Icons.star(cx, cy, h * 1.3, h * 0.55, 5);
        };
    }

    private static Shape cross(double cx, double cy, double h) {
        double t = h * 0.4;
        return polygon(cx - h, cy - h + t, cx - h + t, cy - h, cx, cy - t, cx + h - t, cy - h, cx + h, cy - h + t,
                cx + t, cy, cx + h, cy + h - t, cx + h - t, cy + h, cx, cy + t, cx - h + t, cy + h,
                cx - h, cy + h - t, cx - t, cy);
    }

    private static Shape polygon(double... xy) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(xy[0], xy[1]);
        for (int i = 2; i < xy.length; i += 2) {
            p.lineTo(xy[i], xy[i + 1]);
        }
        p.closePath();
        return p;
    }

    private static Color markColor(KeyMoment.Type type) {
        return switch (type) {
            case ANSWER_RIGHT -> new Color(0x2BC073);
            case ANSWER_WRONG -> new Color(0xFF5C64);
            case CAPTURE -> new Color(0xFF8A1F);
            case SURPRISE -> new Color(0xB184FF);
            case PIECE_FINISHED -> new Color(0x5B9BFF);
            case PLAYER_FINISHED -> new Color(0x40D6D0);
            case GAME_OVER -> Theme.GOLD;
        };
    }

    private static Icon markIcon(KeyMoment.Type type) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                g2.setColor(markColor(type));
                g2.fill(markShape(type, x + 7, y + 7, 10));
                g2.dispose();
            }

            @Override
            public int getIconWidth() {
                return 14;
            }

            @Override
            public int getIconHeight() {
                return 14;
            }
        };
    }

    /**
     * Rings the piece that moved. On a capture it also crosses out the square where the victim stood and draws
     * its way back to a ringed place in its castle, so the capture is visible without any movement.
     */
    private final class Marks extends LayerUI<JComponent> {
        @Override
        public void paint(Graphics g, JComponent c) {
            super.paint(g, c);
            if (moved == null || board.getWidth() == 0) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            double r = board.cellPixels() * 0.62;
            for (MoveResult.Capture capture : captured) {
                java.awt.geom.Point2D from = board.toScreen(board.cellCenter(capture.from()));
                java.awt.geom.Point2D home = board.toScreen(board.castleSpot(capture.piece()));
                g2.setStroke(new BasicStroke(2.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f,
                        new float[] {6f, 5f}, 0f));
                g2.setColor(Theme.FOCUS_HALO);
                g2.draw(new java.awt.geom.Line2D.Double(from, home));
                g2.draw(new Ellipse2D.Double(home.getX() - r, home.getY() - r, 2 * r, 2 * r));
                g2.setStroke(new BasicStroke(5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                for (Color colour : new Color[] {Color.WHITE, Theme.DANGER}) {
                    g2.setColor(colour);
                    g2.draw(cross(from.getX(), from.getY(), r * 0.8));
                    g2.setStroke(new BasicStroke(1f));
                    g2.fill(cross(from.getX(), from.getY(), r * 0.65));
                }
            }
            if (!board.animating()) {
                Point p = board.screenPosition(moved);
                Theme.paintFocusRing(g2, new Ellipse2D.Double(p.x - r, p.y - r, 2 * r, 2 * r));
            }
            g2.dispose();
        }
    }

    /**
     * The timeline: a slider under "The Tide" (B20), a stacked chart of each player's chance to win at every
     * moment, with one row of key-moment marks. A small fin marks a turning point. It handles the mouse itself;
     * the value is the step.
     */
    private final class Timeline extends JSlider {
        private static final int EDGE = 8;
        private static final int LEGEND = 31;        // the title and, under it, the players' chances
        private static final int CHART = 42;        // the moment list above must keep three rows
        private static final int MARKS = 13;
        private final List<KeyMoment> marks = new ArrayList<>();
        private List<Player> players = List.of();
        private WinForecast.Tide tide;
        private boolean failed;

        Timeline() {
            super(0, 1, 0);
            setOpaque(false);
            setFocusable(true);
            javax.swing.ToolTipManager.sharedInstance().registerComponent(this);
            enableEvents(java.awt.AWTEvent.MOUSE_EVENT_MASK | java.awt.AWTEvent.MOUSE_MOTION_EVENT_MASK);
            addChangeListener(e -> {
                if (!drawing && actions != null) {
                    actions.seek(getValue());
                }
                repaint();
            });
        }

        void setMatch(int stepCount, List<KeyMoment> all) {
            marks.clear();
            marks.addAll(all);
            tide = null;
            setMaximum(Math.max(1, stepCount));
            setValue(0);
        }

        void setTide(WinForecast.Tide curve, List<Player> order) {
            tide = curve;
            failed = false;
            players = List.copyOf(order);
            getAccessibleContext().setAccessibleDescription(curve == null ? "" : curve.turningPoints().stream()
                    .map(this::describe).collect(java.util.stream.Collectors.joining(". ")));
            repaint();
        }

        private String describe(WinForecast.TurningPoint point) {
            return "Turning point at step " + point.step() + ": " + players.get(point.player()).name() + " "
                    + percent(point.before()) + " to " + percent(point.after()) + " - " + point.what();
        }

        @Override
        public String getToolTipText(MouseEvent e) {
            WinForecast.TurningPoint point = turningPointAt(e.getX(), e.getY());
            return point == null ? "Chance to win, found by finishing the match many times with simulated players"
                    : describe(point);
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(400, LEGEND + CHART + MARKS + 18);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        protected void processMouseEvent(MouseEvent e) {
            if (e.getID() == MouseEvent.MOUSE_PRESSED) {
                requestFocusInWindow();
                WinForecast.TurningPoint point = turningPointAt(e.getX(), e.getY());
                if (point != null) {
                    setValue(point.step());
                } else {
                    seekTo(e.getX());
                }
            } else {
                super.processMouseEvent(e);             // the tooltip needs to know where the mouse is
            }
        }

        @Override
        protected void processMouseMotionEvent(MouseEvent e) {
            if (e.getID() == MouseEvent.MOUSE_DRAGGED) {
                seekTo(e.getX());
            } else {
                super.processMouseMotionEvent(e);
            }
        }

        private WinForecast.TurningPoint turningPointAt(int x, int y) {
            if (tide == null || y < LEGEND - 2 || y > LEGEND + 14) {
                return null;
            }
            return tide.turningPoints().stream().filter(t -> Math.abs(x(t.step()) - x) <= 7)
                    .min(java.util.Comparator.comparingDouble(t -> Math.abs(x(t.step()) - x))).orElse(null);
        }

        private void seekTo(int x) {
            double share = (x - EDGE) / (double) Math.max(1, getWidth() - 2 * EDGE);
            setValue((int) Math.round(Math.max(0, Math.min(1, share)) * getMaximum()));
        }

        private double x(int step) {
            return EDGE + step / (double) getMaximum() * (getWidth() - 2 * EDGE);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(new Color(255, 255, 255, 18));
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth(), getHeight(), 14, 14));
            paintTide(g2);
            double row = LEGEND + CHART + MARKS / 2.0 + 1;
            int same = 0;
            int previous = -1;
            for (KeyMoment m : marks) {
                same = m.step() == previous ? same + 1 : 0;        // marks of one step stand side by side
                previous = m.step();
                g2.setColor(markColor(m.type()));
                g2.fill(markShape(m.type(), x(m.step()) - 6 * same, row, 8));
            }
            double y = LEGEND + CHART + MARKS + 8;
            g2.setStroke(new BasicStroke(4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.setColor(new Color(255, 255, 255, 60));
            g2.draw(new java.awt.geom.Line2D.Double(x(0), y, x(getMaximum()), y));
            g2.setColor(Theme.ACCENT);
            g2.draw(new java.awt.geom.Line2D.Double(x(0), y, x(getValue()), y));
            g2.setStroke(new BasicStroke(1f));
            g2.setColor(new Color(255, 255, 255, 190));
            g2.draw(new java.awt.geom.Line2D.Double(x(getValue()), LEGEND, x(getValue()), y));
            g2.setColor(Color.WHITE);
            g2.fill(new Ellipse2D.Double(x(getValue()) - 6, y - 6, 12, 12));
            if (isFocusOwner()) {
                Theme.paintFocusRing(g2, new RoundRectangle2D.Double(2, 2, getWidth() - 4, getHeight() - 4, 12, 12));
            }
            g2.dispose();
        }

        /** The title, each player's chance at the shown step, the stacked chart and the fins. */
        private void paintTide(Graphics2D g2) {
            g2.setFont(Theme.font(Font.BOLD, 12f));
            g2.setColor(Theme.TEXT_ON_DARK_MUTED);
            String title = tide == null ? failed ? "No Tide for this match" : "The Tide is coming in..."
                    : tide.turningPoints().stream()
                    .filter(t -> t.step() == getValue()).findFirst()
                    .map(t -> "Turning point: " + players.get(t.player()).name() + " " + percent(t.before()) + " \u2192 "
                            + percent(t.after()))
                    .orElse("The Tide: chance to win");
            g2.drawString(title, EDGE, 13);
            if (tide == null) {
                return;
            }
            double[] now = chancesAt(getValue());
            int column = (getWidth() - 2 * EDGE) / Math.max(1, now.length);
            for (int p = 0; p < now.length; p++) {
                int left = EDGE + p * column;
                g2.setColor(Theme.player(players.get(p).color()));
                g2.fill(new Ellipse2D.Double(left, 18, 8, 8));
                g2.setColor(Color.WHITE);
                g2.drawString(fitted(players.get(p).name(), " " + percent(now[p]), column - 18, g2.getFontMetrics()),
                        left + 12, 27);
            }
            // Stacked from the bottom in turn order; the bands always fill the chart, because chances add to 1.
            int n = tide.steps().length;
            double[] below = new double[n];
            for (int p = 0; p < players.size(); p++) {
                java.awt.geom.Path2D.Double band = new java.awt.geom.Path2D.Double();
                java.awt.geom.Path2D.Double edge = new java.awt.geom.Path2D.Double();
                for (int i = 0; i < n; i++) {
                    double top = LEGEND + CHART * (1 - below[i] - tide.chances()[i][p]);
                    if (i == 0) {
                        band.moveTo(x(tide.steps()[0]), top);
                        edge.moveTo(x(tide.steps()[0]), top);
                    } else {
                        double held = LEGEND + CHART * (1 - below[i - 1] - tide.chances()[i - 1][p]);
                        band.lineTo(x(tide.steps()[i]), held);
                        edge.lineTo(x(tide.steps()[i]), held);
                        band.lineTo(x(tide.steps()[i]), top);
                        edge.lineTo(x(tide.steps()[i]), top);
                    }
                }
                for (int i = n - 1; i >= 0; i--) {
                    band.lineTo(x(tide.steps()[i]), LEGEND + CHART * (1 - below[i]));
                    if (i > 0) {
                        band.lineTo(x(tide.steps()[i]), LEGEND + CHART * (1 - below[i - 1]));
                    }
                }
                for (int i = 0; i < n; i++) {
                    below[i] += tide.chances()[i][p];
                }
                band.closePath();
                g2.setColor(Theme.player(players.get(p).color()));
                g2.fill(band);
                g2.setStroke(new BasicStroke(1.4f));
                g2.setColor(new Color(255, 255, 255, 170));      // the border stays visible without colour
                g2.draw(edge);
            }
            for (WinForecast.TurningPoint point : tide.turningPoints()) {
                double at = x(point.step());
                java.awt.geom.Path2D.Double fin = new java.awt.geom.Path2D.Double();
                fin.moveTo(at - 6, LEGEND + 11);
                fin.curveTo(at - 3, LEGEND + 6, at, LEGEND + 2, at + 6, LEGEND);
                fin.curveTo(at + 3, LEGEND + 5, at + 3, LEGEND + 8, at + 6, LEGEND + 11);
                fin.closePath();
                g2.setColor(Color.WHITE);
                g2.fill(fin);
                g2.setColor(Theme.TEXT);
                g2.draw(fin);
            }
        }

        /** "name 42%", with the name shortened if the two do not fit in {@code width}. */
        private String fitted(String name, String chance, int width, java.awt.FontMetrics fm) {
            if (fm.stringWidth(name + chance) <= width) {
                return name + chance;
            }
            int length = name.length();
            while (length > 1 && fm.stringWidth(name.substring(0, length) + "\u2026" + chance) > width) {
                length--;
            }
            return name.substring(0, length) + "\u2026" + chance;
        }

        /** The chances at a step: those of the last moment computed, so nothing moves before it happens. */
        private double[] chancesAt(int step) {
            int i = java.util.Arrays.binarySearch(tide.steps(), step);
            return tide.chances()[i >= 0 ? i : Math.max(0, -i - 2)];
        }

        private String percent(double chance) {
            return Math.round(100 * chance) + "%";
        }
    }
}
