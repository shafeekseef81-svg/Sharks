package View.components;

import java.awt.AlphaComposite;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.function.LongSupplier;

import javax.swing.JComponent;
import javax.swing.Timer;

import Model.Emoji;
import Model.GameModel;
import Model.Piece;
import Model.PlayerColor;

/**
 * A transparent layer over the board where emoji reactions float (bonus B11). A reaction appears over the
 * middle of the sender's castle, rises {@value #RISE_CELLS} of a cell and fades out within {@value #LIFE_MILLIS}
 * ms. At most {@value #MAX_FLOATING} float at once; a new one replaces the oldest.
 *
 * <p>Its position is computed from the board's geometry on every paint, so it follows the board when the window
 * is resized. The layer never takes the board's mouse clicks. It shows nothing in instant mode (tests).
 *
 * <p>Owner: Shafeek Saif (B11).
 */
public final class ReactionLayer extends JComponent {

    /** How long a reaction stays, in milliseconds. */
    public static final int LIFE_MILLIS = 2000;
    /** Most reactions floating at once. */
    public static final int MAX_FLOATING = 3;
    /** How far a reaction rises, in cells. */
    public static final double RISE_CELLS = 0.8;
    /** Size of a reaction, in cells. */
    public static final double SIZE_CELLS = 1.5;
    /** Smallest size of a reaction, in pixels. */
    public static final int MIN_SIZE_PX = 36;

    private record Floating(PlayerColor color, Emoji emoji, long start) {
    }

    private final BoardComponent board;
    private final LongSupplier clock;
    private final Deque<Floating> floating = new ArrayDeque<>();
    private final Timer timer;
    private GameModel game;

    /** @param board the board this layer lies over, at the same bounds */
    public ReactionLayer(BoardComponent board) {
        this(board, System::currentTimeMillis);
    }

    /** @param clock the time in milliseconds (replaced in tests) */
    ReactionLayer(BoardComponent board, LongSupplier clock) {
        this.board = board;
        this.clock = clock;
        setName("game.reactions");
        setOpaque(false);
        timer = new Timer(30, e -> {
            repaint();
            if (floating() == 0 || !isDisplayable()) {
                ((Timer) e.getSource()).stop();
            }
        });
    }

    /** @param game the game whose castles the reactions rise from; clears the reactions of an earlier game */
    public void setGame(GameModel game) {
        this.game = game;
        floating.clear();
        repaint();
    }

    /**
     * Shows a reaction over the sender's castle. Nothing floats in instant mode.
     *
     * @param color the sender's colour
     * @param emoji the reaction
     */
    public void show(PlayerColor color, Emoji emoji) {
        if (Animations.instant) {
            return;
        }
        floating.addLast(new Floating(color, emoji, clock.getAsLong()));
        while (floating.size() > MAX_FLOATING) {
            floating.removeFirst();
        }
        timer.start();
        repaint();
    }

    /** For tests: how many reactions float now (those older than {@value #LIFE_MILLIS} ms are dropped first). */
    public int floating() {
        long now = clock.getAsLong();
        floating.removeIf(f -> now - f.start() >= LIFE_MILLIS);
        return floating.size();
    }

    /** The middle of a player's castle, in pixels of the board (and of this layer, which has its bounds). */
    Point2D.Double anchor(PlayerColor color) {
        List<Piece> pieces = game.playerOf(color).pieces();
        double x = 0;
        double y = 0;
        for (Piece p : pieces) {
            Point2D.Double at = board.toScreen(board.castleSpot(p));
            x += at.x;
            y += at.y;
        }
        return new Point2D.Double(x / pieces.size(), y / pieces.size());
    }

    /** Clicks go through to the board below. */
    @Override
    public boolean contains(int x, int y) {
        return false;
    }

    @Override
    public void removeNotify() {
        timer.stop();
        super.removeNotify();
    }

    /**
     * How far a reaction of this age (0 to 1 of its life) has risen, in pixels, for a cell of this size. With
     * reduced motion (B9) it does not rise: it appears over the castle and fades in place (R9).
     */
    double rise(double age, double cell) {
        return Animations.reducedMotion ? 0 : RISE_CELLS * cell * Animations.easeOut(age);
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (game == null || floating() == 0) {
            return;
        }
        long now = clock.getAsLong();
        double cell = board.cellPixels();
        double size = Math.max(MIN_SIZE_PX, SIZE_CELLS * cell);
        for (Floating f : floating) {
            double age = (now - f.start()) / (double) LIFE_MILLIS;
            Point2D.Double at = anchor(f.color());
            double rise = rise(age, cell);
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setComposite(AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, 1 - age * age))));
            EmojiIcons.paint(g2, f.emoji(), at.x - size / 2, at.y - size / 2 - rise, size);
            g2.dispose();
        }
    }
}
