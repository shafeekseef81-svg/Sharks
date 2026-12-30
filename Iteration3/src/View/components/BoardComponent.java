package View.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.Timer;

import Model.Board;
import Model.Cell;
import Model.Direction;
import Model.GameModel;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.Square;

/**
 * Java2D Ludo board that follows the official diagrams: castles in the corners, the cross-shaped
 * classic track, outer rings on Medium/Hard, coloured home paths, the centre triangles and the
 * special squares (#, arrows, stars, coloured question marks, gifts). It scales with the window.
 *
 * <p>Positions are kept in "cell units" (x = column, y = row; a cell centre is at +0.5) so that
 * animations keep working while the window is resized.
 */
public class BoardComponent extends JComponent {

    /** Receives clicks on highlighted (legal) pieces. */
    public interface PieceListener {
        void pieceClicked(Piece piece);
    }

    private static final int[][] SPOTS = {{2, 2}, {4, 2}, {2, 4}, {4, 4}};

    private GameModel state;
    private boolean interactive = true;
    private boolean showActiveGlow = true;
    private PieceListener listener;
    private Map<Piece, Integer> targets = Map.of();
    private Piece hovered;
    private final Map<Piece, Point2D.Double> overrides = new HashMap<>();
    /** How far a moving shark has left its ring: 0 at rest on it, 1 swimming free. */
    private final Map<Piece, Double> free = new HashMap<>();
    /** Where each shark looked when it was last drawn, so a movement starts by turning from there. */
    private final Map<Piece, Double> looks = new HashMap<>();
    /** Dust rings where pieces touch down (B6); decoration only, they never delay the game. */
    private final java.util.List<Ripple> ripples = new java.util.ArrayList<>();
    private BufferedImage cache;
    private int cacheW;
    private int cacheH;
    private double cacheScale;
    private final Timer pulse;
    private double pulsePhase;
    /** The last flash of lightning announced, so each one thunders once. */
    private long lastFlash = -1;
    private String bannerText;
    private Color bannerColor;
    private long bannerStart;

    private int n;
    private double cell;
    private double ox;
    private double oy;

    public BoardComponent() {
        setOpaque(false);
        setPreferredSize(new Dimension(640, 640));
        pulse = new Timer(30, e -> {
            if (!Animations.reducedMotion) {
                pulsePhase += 0.12;                           // B9: the legal-move glow stays still
            }
            long now = System.currentTimeMillis();
            ripples.removeIf(r -> now - r.start() > RIPPLE_MILLIS);
            waterMoving();                                     // drops the foam and bursts that have faded
            announceLightning(now);
            if (bannerText != null && !Animations.instant && now - bannerStart > BANNER_MILLIS) {
                bannerText = null;
            }
            repaint();
            updatePulse();
        });
        addHierarchyListener(e -> {
            if ((e.getChangeFlags() & java.awt.event.HierarchyEvent.SHOWING_CHANGED) != 0) {
                updatePulse();
            }
        });
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                if (interactive) {
                    Piece p = pieceAt(e.getPoint());
                    setHovered(p != null && targets.containsKey(p) ? p : null);
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                setHovered(null);
            }

            @Override
            public void mousePressed(MouseEvent e) {
                if (!interactive || listener == null) {
                    return;
                }
                Piece p = pieceAt(e.getPoint());
                if (p != null && targets.containsKey(p)) {
                    listener.pieceClicked(p);
                }
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    // ------------------------------------------------------------------ configuration

    public void setGame(GameModel state) {
        this.state = state;
        this.targets = Map.of();
        this.hovered = null;
        this.overrides.clear();
        this.free.clear();
        this.looks.clear();
        refreshStatic();
    }

    /** Non-interactive boards (main menu preview) ignore the mouse and do not pulse. */
    public void setInteractive(boolean interactive) {
        this.interactive = interactive;
        this.showActiveGlow = interactive;
        updatePulse();
    }

    public void setPieceListener(PieceListener listener) {
        this.listener = listener;
    }

    /**
     * Chooses a highlighted piece from the keyboard, exactly as a click on it does.
     *
     * @param number the piece's number, 1 to 4, shown beside every highlighted piece
     */
    public void chooseTarget(int number) {
        if (!interactive || listener == null) {
            return;
        }
        Piece match = targets.keySet().stream().filter(p -> p.index() == number - 1).findFirst().orElse(null);
        if (match != null) {
            listener.pieceClicked(match);
        }
    }

    /** Highlights legal pieces with their destination progress (FR-24). */
    public void setTargets(Map<Piece, Integer> targets) {
        this.targets = new HashMap<>(targets);
        this.hovered = null;
        setCursor(Cursor.getDefaultCursor());
        repaint();
    }

    public void clearTargets() {
        setTargets(Map.of());
    }

    public Map<Piece, Integer> targets() {
        return Map.copyOf(targets);
    }

    /** Shows the path preview of a piece (mouse hover; also used by the screenshot tool). */
    public void setHovered(Piece piece) {
        if (piece != hovered) {
            hovered = piece;
            setCursor(piece != null ? Cursor.getPredefinedCursor(Cursor.HAND_CURSOR) : Cursor.getDefaultCursor());
            repaint();
        }
    }

    /** Redraws the cached static layer (call after the board or the players change). */
    public void refreshStatic() {
        cache = null;
        repaint();
    }

    /** Short message over the board, e.g. "Roll again!". */
    public void showBanner(String text, Color color) {
        bannerText = UiKit.ltr(text);
        bannerColor = color;
        bannerStart = System.currentTimeMillis();
        updatePulse();
        repaint();
    }

    @Override
    public void addNotify() {
        super.addNotify();
        updatePulse();
    }

    @Override
    public void removeNotify() {
        pulse.stop();
        super.removeNotify();
    }

    /** Full speed while something is moving; a third of it when only the water is. */
    private void updateRate() {
        boolean busy = interactive && !Animations.reducedMotion || !ripples.isEmpty() || !foam.isEmpty() || !rocking.isEmpty()
                || !bursts.isEmpty() || animating();
        int delay = busy ? 30 : 90;
        if (pulse.getDelay() != delay) {
            pulse.setDelay(delay);
        }
    }

    /** Tells the sound about a new flash; not while a card or the pause menu is over the board. */
    private void announceLightning(long now) {
        long flash = ambient() ? OceanWeather.flashAt(state.difficulty(), now) : -1;
        if (flash >= 0 && flash != lastFlash) {
            lastFlash = flash;
            if (ModalOverlay.openCount() == 0) {
                VisualEvents.fire(VisualEvents.Event.LIGHTNING);
            }
        }
    }

    /**
     * Runs the pulse only while the board is on screen and something on it changes with time. With reduced motion
     * the legal-move glow stands still, so it needs no timer; a banner still has to be taken down.
     */
    private void updatePulse() {
        updateRate();
        boolean changing = interactive && !Animations.reducedMotion || !ripples.isEmpty() || !foam.isEmpty()
                || !rocking.isEmpty() || !bursts.isEmpty() || bannerText != null && !Animations.instant
                || ambient();
        if (changing && isShowing()) {
            pulse.start();
        } else {
            pulse.stop();
        }
    }

    // ------------------------------------------------------------------ positions (cell units)

    public Point2D.Double cellCenter(Cell c) {
        return new Point2D.Double(c.col() + 0.5, c.row() + 0.5);
    }

    private int[] castleOrigin(PlayerColor color) {
        Board b = state.board();
        int o = b.offset();
        int far = b.size() - o - 6;
        return switch (b.corner(color)) {
            case TOP_LEFT -> new int[] {o, o};
            case TOP_RIGHT -> new int[] {o, far};
            case BOTTOM_RIGHT -> new int[] {far, far};
            case BOTTOM_LEFT -> new int[] {far, o};
        };
    }

    public Point2D.Double castleSpot(Piece piece) {
        int[] origin = castleOrigin(piece.color());
        int[] spot = SPOTS[piece.index()];
        return new Point2D.Double(origin[1] + spot[0], origin[0] + spot[1]);
    }

    public Point2D.Double finishSpot(Piece piece) {
        Board b = state.board();
        double o = b.offset();
        double dx = (piece.index() % 2 == 0 ? -1 : 1);
        double dy = (piece.index() < 2 ? -1 : 1);
        return switch (b.corner(piece.color())) {
            case TOP_LEFT -> new Point2D.Double(o + 6.52 + dx * 0.17, o + 7.5 + dy * 0.3);
            case TOP_RIGHT -> new Point2D.Double(o + 7.5 + dx * 0.3, o + 6.52 + dy * 0.17);
            case BOTTOM_RIGHT -> new Point2D.Double(o + 8.48 + dx * 0.17, o + 7.5 + dy * 0.3);
            case BOTTOM_LEFT -> new Point2D.Double(o + 7.5 + dx * 0.3, o + 8.48 + dy * 0.17);
        };
    }

    /** Current resting position of a piece (castle spot, finish slot or square centre). */
    public Point2D.Double restingPosition(Piece piece) {
        if (piece.inCastle()) {
            return castleSpot(piece);
        }
        if (piece.finished()) {
            return finishSpot(piece);
        }
        return cellCenter(state.board().cellAt(piece.color(), piece.progress()));
    }

    // ------------------------------------------------------------------ animation

    /** Keeps a piece drawn at a position (e.g. a captured piece until the capturing piece arrives). */
    public void holdPiece(Piece piece, Point2D.Double position) {
        overrides.put(piece, position);
        repaint();
    }

    /** Shortest movement animation, so a single square is still visible (ms). */
    public static final int MIN_MOVE_MILLIS = 440;

    /**
     * Longest movement animation (ms). NFR-04 gives every movement two seconds, and the measured time
     * is this budget plus the Swing timer's latency and the repaints of the frame it ends on. Iteration 2
     * made the longest movement much longer than Iteration 1's six squares: on Hard a Regular 6 with an
     * UltraBoost 6 moves 30 squares (FR-17). At the Iteration 1 budget of 1600 ms a 30-square move was
     * measured at 1702 ms off-screen and at 2140 ms under load (task T2-14, PR #93) - over the limit.
     * 1200 ms kept the budget itself well clear of 2000 ms. The Iteration 3 redesign makes play faster:
     * 1000 ms still gives 33 ms (two frames) per square at 30 squares, so the movement stays square by
     * square, and leaves 1000 ms of the two seconds for timer latency.
     */
    public static final int MAX_MOVE_MILLIS = 1200;

    /** Milliseconds spent on one square before the budget caps the whole movement. */
    public static final int MILLIS_PER_SQUARE = 175;

    /**
     * The animation budget of a movement of {@code steps} squares (NFR-04). Public so the timing tests of
     * NFR-04 can check the budget without repeating its numbers.
     */
    public static int moveMillis(int steps) {
        return Math.max(MIN_MOVE_MILLIS, Math.min(MAX_MOVE_MILLIS, steps * MILLIS_PER_SQUARE));
    }

    /**
     * The shark swims over every square of the route without stopping on the way, and rounds the corners
     * (NFR-04: at most {@value #MAX_MOVE_MILLIS} ms).
     */
    public void animateAlong(Piece piece, List<Cell> cells, Runnable done) {
        if (cells.size() < 2) {
            done.run();
            return;
        }
        int steps = cells.size() - 1;
        List<Point2D.Double> route = cells.stream().map(this::cellCenter).toList();
        int[] passed = {0};
        Swim swim = new Swim(piece, paced(moveMillis(steps)));
        track(Animations.animate(swim.millis, t -> {
            double pos = glide(t) * steps;
            int i = Math.min((int) pos, steps - 1);
            if (i > passed[0]) {
                passed[0] = i;
                VisualEvents.fire(VisualEvents.Type.SHARK_STEP);
                if (pace <= 1) {
                    Sfx.play(Sfx.Sound.STEP);   // B17: faster than the game, the step sounds would pile up
                }
            }
            swim.frame(t, along(route, pos), courseAlong(route, pos));
        }, () -> {
            swim.end();
            ripple(route.get(steps), 1.0, Theme.player(piece.color()));
            VisualEvents.fire(VisualEvents.Type.SHARK_LANDED);
            landedOn(piece, cells.get(steps));
            Sfx.play(Sfx.Sound.LAND);
            repaint();
            done.run();
        }));
    }

    /** Duration of a swim of {@code dist} cells: out of or back to the castle, or to the finish (ms). */
    static int jumpMillis(double dist) {
        return (int) Math.max(600, Math.min(1300, 480 + dist * 52));
    }

    /**
     * The longest a movement and the captures that follow it may take together (ms). The swim home of a captured
     * shark gets what the movement left of it, so the whole turn stays inside the 2 seconds of NFR-04 and inside
     * the time the replay gives such a step.
     */
    public static final int MAX_TURN_MILLIS = 1750;

    /** @return how long the movement of {@code r} takes, without its captures (ms) */
    public int movementMillis(MoveResult r) {
        return switch (r.kind()) {
            case STEPS -> r.cells().size() < 2 ? 0 : moveMillis(r.cells().size() - 1);
            case EXIT_CASTLE -> jumpMillis(castleSpot(r.piece()).distance(cellCenter(r.cells().get(0))));
            case TO_CASTLE -> jumpMillis(cellCenter(r.fromCell()).distance(castleSpot(r.piece())));
            case TO_FINISH -> jumpMillis(cellCenter(r.fromCell()).distance(finishSpot(r.piece())));
            case NONE -> 0;
        };
    }

    /** @return how long the shark captured by {@code r} swims home (ms): faster after a long movement */
    public int captureMillis(MoveResult r, MoveResult.Capture c) {
        return Math.min(jumpMillis(cellCenter(c.from()).distance(castleSpot(c.piece()))),
                MAX_TURN_MILLIS - movementMillis(r));
    }

    /** {@code piece}, captured by {@code r} as {@code c}, swims back to its castle. */
    public void animateCapture(MoveResult r, MoveResult.Capture c, Piece piece, Runnable done) {
        swimAcross(piece, cellCenter(c.from()), castleSpot(piece), captureMillis(r, c), done);
    }

    /** The shark swims straight across the water in a slight curve, e.g. out of the castle or back to it. */
    public void animateJump(Piece piece, Point2D.Double from, Point2D.Double to, Runnable done) {
        swimAcross(piece, from, to, jumpMillis(from.distance(to)), done);
    }

    private void swimAcross(Piece piece, Point2D.Double from, Point2D.Double to, int millis, Runnable done) {
        // The Model has already moved the piece: one sent home from the track was captured (FR-29).
        boolean knockedHome = piece.inCastle() && !from.equals(castleSpot(piece));
        boolean launched = !knockedHome && from.equals(castleSpot(piece));
        if (knockedHome) {
            Sfx.play(Sfx.Sound.CAPTURE);
            splash(from);
            VisualEvents.fire(VisualEvents.Type.SHARK_CAPTURED);
        } else if (launched) {
            rock(piece.color());
            VisualEvents.fire(VisualEvents.Type.SHARK_LAUNCHED);
        }
        Color dust = Theme.player(piece.color());
        ripple(from, 0.7, dust);
        Point2D.Double bend = new Point2D.Double((from.x + to.x) / 2 - (to.y - from.y) * 0.12,
                (from.y + to.y) / 2 + (to.x - from.x) * 0.12);
        Swim swim = new Swim(piece, paced(millis));
        track(Animations.animate(swim.millis, t -> {
            double u = glide(t);
            swim.frame(t, curve(from, bend, to, u), curveCourse(from, bend, to, u));
        }, () -> {
            swim.end();
            ripple(to, 1.0, dust);
            if (knockedHome) {
                rock(piece.color());
            }
            VisualEvents.fire(piece.finished() ? VisualEvents.Type.SHARK_FINISHED : VisualEvents.Type.SHARK_LANDED);
            if (piece.finished()) {
                burst(to, true, piece.color());
            }
            Sfx.play(piece.finished() ? Sfx.Sound.FINISH : Sfx.Sound.LAND);
            repaint();
            done.run();
        }));
    }

    /** One tail beat of a swimming shark (ms). */
    private static final double BEAT_MILLIS = 360;
    /** The parts of a movement in which the shark turns onto its course, and to its resting direction (ms). */
    private static final double TURN_MILLIS = 170;

    /** One swimming shark: where it is, where it looks and how its tail beats, frame by frame. */
    private final class Swim {
        private final Piece piece;
        private final int millis;
        private final double startLook;

        Swim(Piece piece, int millis) {
            this.piece = piece;
            this.millis = millis;
            this.startLook = looks.getOrDefault(piece, heading(piece));
        }

        void frame(double t, Point2D.Double at, double course) {
            overrides.put(piece, at);
            if (effects()) {
                double turn = Math.min(0.35, TURN_MILLIS / pace / Math.max(1, millis));
                double leaving = Math.min(1, t / turn);
                double arriving = Math.min(1, (1 - t) / turn);
                double look = towards(startLook, course, smooth(leaving));
                look = towards(heading(piece), look, smooth(arriving));
                double out = smooth(Math.min(leaving, arriving));
                double phase = t * millis * pace / BEAT_MILLIS * Math.PI * 2;
                free.put(piece, out);
                headings.put(piece, look + Math.sin(phase) * 0.12 * out);   // the head swings a little too
                swimming.put(piece, phase);
                wake(at, look);
            }
            repaint();
        }

        void end() {
            overrides.remove(piece);
            free.remove(piece);
            headings.remove(piece);
            swimming.remove(piece);
        }
    }

    /** Progress of a swim at time {@code t} (0-1): it gathers speed, keeps it, and slows down at the end. */
    static double glide(double t) {
        double a = 0.22;
        double v = 1 / (1 - a);
        if (t < a) {
            return v * t * t / (2 * a);
        }
        return t > 1 - a ? 1 - v * (1 - t) * (1 - t) / (2 * a) : v * (t - a / 2);
    }

    private static double smooth(double f) {
        return f * f * (3 - 2 * f);
    }

    /** The angle {@code f} of the way from {@code a} to {@code b}, turning the short way round. */
    private static double towards(double a, double b, double f) {
        return a + Math.IEEEremainder(b - a, Math.PI * 2) * f;
    }

    private static Point2D.Double curve(Point2D.Double a, Point2D.Double c, Point2D.Double b, double u) {
        double v = 1 - u;
        return new Point2D.Double(v * v * a.x + 2 * v * u * c.x + u * u * b.x,
                v * v * a.y + 2 * v * u * c.y + u * u * b.y);
    }

    private static double curveCourse(Point2D.Double a, Point2D.Double c, Point2D.Double b, double u) {
        return Math.atan2((1 - u) * (c.y - a.y) + u * (b.y - c.y), (1 - u) * (c.x - a.x) + u * (b.x - c.x));
    }

    private static Point2D.Double middle(Point2D.Double a, Point2D.Double b) {
        return new Point2D.Double((a.x + b.x) / 2, (a.y + b.y) / 2);
    }

    /** The point {@code pos} squares along the route: straight ahead, and a rounded turn on a corner square. */
    static Point2D.Double along(List<Point2D.Double> route, double pos) {
        int last = route.size() - 1;
        int k = (int) Math.round(pos);
        if (k <= 0 || k >= last) {
            int i = k <= 0 ? 0 : last - 1;
            Point2D.Double a = route.get(i);
            Point2D.Double b = route.get(i + 1);
            return new Point2D.Double(a.x + (b.x - a.x) * (pos - i), a.y + (b.y - a.y) * (pos - i));
        }
        Point2D.Double c = route.get(k);
        return curve(middle(route.get(k - 1), c), c, middle(c, route.get(k + 1)), pos - k + 0.5);
    }

    private static double courseAlong(List<Point2D.Double> route, double pos) {
        int last = route.size() - 1;
        int k = (int) Math.round(pos);
        if (k <= 0 || k >= last) {
            int i = k <= 0 ? 0 : last - 1;
            return direction(route.get(i), route.get(i + 1));
        }
        Point2D.Double c = route.get(k);
        return curveCourse(middle(route.get(k - 1), c), c, middle(c, route.get(k + 1)), pos - k + 0.5);
    }

    // B17: the replay plays faster than the game, and can stop a movement half way.

    /** Timers of the movements that may still be running. */
    private final java.util.List<Timer> moving = new java.util.ArrayList<>();
    private double pace = 1;

    /** Plays movements {@code factor} times as fast; 1 (the default) is the speed of the game. */
    public void setPace(double factor) {
        pace = factor;
    }

    private int paced(int millis) {
        return (int) (millis / pace);
    }

    private void track(Timer timer) {
        moving.removeIf(t -> !t.isRunning());
        if (timer != null) {
            moving.add(timer);
        }
    }

    /** @return {@code true} while a piece is moving */
    public boolean animating() {
        return moving.stream().anyMatch(Timer::isRunning);
    }

    /** Stops every movement at once; the pieces are drawn where the model has them, and no callback runs. */
    public void cancelAnimations() {
        moving.forEach(Timer::stop);
        moving.clear();
        overrides.clear();
        free.clear();
        ripples.clear();
        foam.clear();
        rocking.clear();
        bursts.clear();
        headings.clear();
        swimming.clear();
        updatePulse();
        repaint();
    }

    /** How long a dust ring lasts (ms). */
    static final int RIPPLE_MILLIS = 420;

    /** A dust ring at {@code at} (cell units); {@code strength} 1 for a landing, less for a passing touch. */
    private record Ripple(double x, double y, long start, double strength, Color color) {
    }

    private void ripple(Point2D.Double at, double strength, Color color) {
        if (Animations.instant || Animations.reducedMotion || at == null) {
            return;                                           // B9: no dust rings in reduced motion
        }
        ripples.add(new Ripple(at.x, at.y, System.currentTimeMillis(), strength, color));
        updatePulse();
    }

    /** For tests: the dust rings still showing (faded ones are dropped first). */
    int rippleCount() {
        long now = System.currentTimeMillis();
        ripples.removeIf(r -> now - r.start() > RIPPLE_MILLIS);
        return ripples.size();
    }

    // ------------------------------------------------------------------ painting

    /** Thickness of the board's 3D edge, in cells (seen below and to the right of the top surface). */
    private static final double EDGE = 0.24;

    private void layoutBoard() {
        n = state.board().size();
        double avail = Math.min(getWidth(), getHeight());
        cell = (avail - 10) / (n + 0.35 + EDGE);
        double footprint = cell * (n + EDGE);
        ox = (getWidth() - footprint) / 2.0;
        oy = (getHeight() - footprint) / 2.0;
    }

    private double px(double col) {
        return ox + col * cell;
    }

    private double py(double row) {
        return oy + row * cell;
    }

    @Override
    protected void paintComponent(Graphics g) {
        if (state == null || getWidth() < 50 || getHeight() < 50) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        layoutBoard();
        double scale = Math.max(1.0, g2.getTransform().getScaleX());
        int w = getWidth();
        int h = getHeight();
        if (cache == null || cacheW != w || cacheH != h || cacheScale != scale) {
            cache = new BufferedImage((int) Math.ceil(w * scale), (int) Math.ceil(h * scale), BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D cg = cache.createGraphics();
            Theme.antialias(cg);
            cg.scale(scale, scale);
            paintStatic(cg);
            cg.dispose();
            cacheW = w;
            cacheH = h;
            cacheScale = scale;
        }
        OceanBoard.blit(g2, cache, 0, 0);
        paintDynamic(g2);
        g2.dispose();
    }

    private void paintStatic(Graphics2D g) {
        Board b = state.board();
        double side = n * cell;
        double arc = cell * 0.9;
        // Soft 3D, lit from the top left: a blurred shadow on the table, then the board's edge (its thickness),
        // seen below and to the right of the top surface. Both are symmetric in x and y, so the board stays square.
        double depth = cell * EDGE;
        double footprint = side + depth;
        for (int i = 6; i >= 1; i--) {
            double grow = i * 1.1;
            g.setColor(new Color(0, 0, 0, 13));
            g.fill(new RoundRectangle2D.Double(ox + depth * 0.3 - grow, oy + depth * 0.3 - grow, footprint + grow * 2,
                    footprint + grow * 2, arc + i * 2, arc + i * 2));
        }
        RoundRectangle2D edge = new RoundRectangle2D.Double(ox + depth, oy + depth, side, side, arc, arc);
        g.setPaint(new GradientPaint((float) ox, (float) oy, new Color(0xA7AFC6),
                (float) (ox + footprint), (float) (oy + footprint), new Color(0x646E8A)));
        g.fill(edge);
        for (double d = depth * 0.25; d < depth; d += depth * 0.25) {
            g.fill(new RoundRectangle2D.Double(ox + d, oy + d, side, side, arc, arc));
        }
        RoundRectangle2D outline = new RoundRectangle2D.Double(ox, oy, side, side, arc, arc);
        boolean ocean = OceanBoard.active();
        g.setColor(Color.WHITE);
        g.fill(outline);
        if (ocean) {
            OceanBoard.paintSea(g, state.difficulty(), outline.getBounds2D(), outline);
        }
        Shape oldClip = g.getClip();
        g.clip(outline);
        BasicStroke grid = new BasicStroke((float) Math.max(1.0, cell * 0.045));
        for (Square s : b.squares()) {
            drawSquare(g, s, grid);
        }
        for (Board.Corner corner : Board.Corner.values()) {
            drawCastle(g, b.colorAt(corner));
        }
        drawCenter(g);
        g.setClip(oldClip);
        if (ocean) {
            OceanBoard.paintRim(g, outline, outline.getBounds2D(), cell);
        } else {
            g.setColor(Theme.BOARD_LINE);
            g.setStroke(new BasicStroke((float) Math.max(2.0, cell * 0.09)));
            g.draw(outline);
        }
    }

    private void drawSquare(Graphics2D g, Square s, BasicStroke grid) {
        Cell c = s.cell();
        Rectangle2D r = new Rectangle2D.Double(px(c.col()), py(c.row()), cell, cell);
        Color fill = Color.WHITE;
        switch (s.type()) {
            case HOME_PATH, START -> fill = Theme.player(s.owner());
            case QUESTION -> fill = Theme.levelLight(s.questionLevel());
            default -> {
                if (s.isTinted()) {
                    fill = Theme.player(s.owner());
                }
            }
        }
        if (OceanBoard.active()) {
            OceanBoard.paintTile(g, r, Color.WHITE.equals(fill) ? null : fill, c.row() * 31 + c.col());
        } else {
            g.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), Theme.mix(fill, Color.WHITE, 0.18),
                    (float) r.getX(), (float) r.getMaxY(), Theme.mix(fill, Color.BLACK, 0.06)));
            g.fill(r);
            bevel(g, r);
            g.setColor(Theme.BOARD_LINE);
            g.setStroke(grid);
            g.draw(r);
        }
        double cx = r.getCenterX();
        double cy = r.getCenterY();
        switch (s.type()) {
            case START -> {
                Shape hash = Icons.glyph("#", Theme.font(Font.BOLD, 40f), cx, cy, cell * 0.58);
                g.setColor(Theme.alpha(Theme.playerDark(s.owner()), 150));
                g.setStroke(new BasicStroke((float) (cell * 0.07)));
                g.draw(hash);
                g.setColor(Color.WHITE);
                g.fill(hash);
            }
            case ARROW -> drawArrow(g, cx, cy, s.arrowDirection(), Theme.player(s.owner()));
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
                g.setColor(Theme.level(s.questionLevel()));
                g.fill(Icons.glyph("?", Theme.font(Font.BOLD, 40f), cx, cy, cell * 0.6));
            }
            case SURPRISE -> Icons.gift(g, r.getX() + cell * 0.17, r.getY() + cell * 0.13, cell * 0.66, Theme.SURPRISE);
            default -> {
                // plain square
            }
        }
    }

    /** Raised-tile look: a light top and left edge, a shaded bottom and right edge. */
    private void bevel(Graphics2D g, Rectangle2D r) {
        double b = Math.max(1.0, cell * 0.07);
        g.setStroke(new BasicStroke((float) b, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER));
        g.setColor(new Color(255, 255, 255, 120));
        g.draw(new Line2D.Double(r.getX() + b, r.getY() + b / 2, r.getMaxX() - b, r.getY() + b / 2));
        g.draw(new Line2D.Double(r.getX() + b / 2, r.getY() + b, r.getX() + b / 2, r.getMaxY() - b));
        g.setColor(new Color(0, 0, 0, 30));
        g.draw(new Line2D.Double(r.getX() + b, r.getMaxY() - b / 2, r.getMaxX() - b, r.getMaxY() - b / 2));
        g.draw(new Line2D.Double(r.getMaxX() - b / 2, r.getY() + b, r.getMaxX() - b / 2, r.getMaxY() - b));
    }

    private void drawArrow(Graphics2D g, double cx, double cy, Direction dir, Color color) {
        Path2D arrow = new Path2D.Double();
        arrow.moveTo(-0.32, -0.08);
        arrow.lineTo(0.06, -0.08);
        arrow.lineTo(0.06, -0.24);
        arrow.lineTo(0.34, 0.0);
        arrow.lineTo(0.06, 0.24);
        arrow.lineTo(0.06, 0.08);
        arrow.lineTo(-0.32, 0.08);
        arrow.closePath();
        double angle = switch (dir) {
            case EAST -> 0;
            case SOUTH -> Math.PI / 2;
            case WEST -> Math.PI;
            case NORTH -> -Math.PI / 2;
        };
        AffineTransform at = new AffineTransform();
        at.translate(cx, cy);
        at.rotate(angle);
        at.scale(cell, cell);
        g.setColor(color);
        g.fill(at.createTransformedShape(arrow));
    }

    private Rectangle2D castleRect(PlayerColor color) {
        int[] origin = castleOrigin(color);
        return new Rectangle2D.Double(px(origin[1]), py(origin[0]), cell * 6, cell * 6);
    }

    private void drawCastle(Graphics2D g, PlayerColor color) {
        Rectangle2D r = castleRect(color);
        Player player = state.playerOf(color);
        boolean playing = player != null;
        Color base = Theme.player(color);
        Color dark = Theme.playerDark(color);
        if (!playing) {
            base = Theme.mix(base, new Color(0xC9CED9), 0.55);
            dark = Theme.mix(dark, new Color(0x8C93A8), 0.55);
        }
        if (OceanBoard.active()) {
            OceanBoard.paintHarbour(g, r, cell, color, playing);
            drawCastleName(g, color, r, playing ? player.name() : "Not playing", Color.WHITE);
            return;
        }
        double inset = cell * 0.08;
        RoundRectangle2D outer = new RoundRectangle2D.Double(r.getX() + inset, r.getY() + inset,
                r.getWidth() - inset * 2, r.getHeight() - inset * 2, cell * 0.8, cell * 0.8);
        g.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), Theme.mix(base, Color.WHITE, 0.14),
                (float) r.getMaxX(), (float) r.getMaxY(), base));
        g.fill(outer);
        g.setColor(dark);
        g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.05)));
        g.draw(outer);
        RoundRectangle2D inner = new RoundRectangle2D.Double(r.getX() + cell, r.getY() + cell, cell * 4, cell * 4,
                cell * 0.45, cell * 0.45);
        // The yard is a raised white platform: a shadow under it, then its top.
        g.setColor(Theme.alpha(dark, 70));
        g.fill(new RoundRectangle2D.Double(inner.getX() + cell * 0.04, inner.getY() + cell * 0.12, inner.getWidth(),
                inner.getHeight(), cell * 0.45, cell * 0.45));
        g.setPaint(new GradientPaint((float) inner.getX(), (float) inner.getY(), Color.WHITE,
                (float) inner.getX(), (float) inner.getMaxY(), new Color(0xEDF0F6)));
        g.fill(inner);
        g.setColor(dark);
        g.setStroke(new BasicStroke((float) Math.max(1.2, cell * 0.08)));
        g.draw(inner);
        Color spotFill = playing ? Theme.playerLight(color) : new Color(0xEEF0F4);
        for (int[] spot : SPOTS) {
            double sx = r.getX() + spot[0] * cell;
            double sy = r.getY() + spot[1] * cell;
            double sr = cell * 0.62;
            // Recessed well: darker at the top where the rim casts its shadow.
            g.setPaint(new GradientPaint((float) sx, (float) (sy - sr), Theme.mix(spotFill, Color.BLACK, 0.12),
                    (float) sx, (float) (sy + sr), Theme.mix(spotFill, Color.WHITE, 0.35)));
            g.fill(new Ellipse2D.Double(sx - sr, sy - sr, sr * 2, sr * 2));
            g.setColor(Theme.alpha(dark, 90));
            g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.04)));
            g.draw(new Ellipse2D.Double(sx - sr, sy - sr, sr * 2, sr * 2));
        }
        String label = playing ? player.name() : "Not playing";
        drawCastleName(g, color, r, label, playing ? Theme.textOn(color) : new Color(0x5E6784));
    }

    /** The player's name on the outer edge of the home. */
    private void drawCastleName(Graphics2D g, PlayerColor color, Rectangle2D r, String label, Color text) {
        float size = (float) Math.max(12, Math.min(20, cell * 0.5));
        Font font = Theme.font(Font.BOLD, size);
        FontMetrics fm = g.getFontMetrics(font);
        while (fm.stringWidth(label) > cell * 5.5 && size > 12) {
            size -= 0.5f;
            font = Theme.font(Font.BOLD, size);
            fm = g.getFontMetrics(font);
        }
        boolean top = state.board().corner(color) == Board.Corner.TOP_LEFT
                || state.board().corner(color) == Board.Corner.TOP_RIGHT;
        double bandCenter = top ? r.getY() + cell * 0.54 : r.getMaxY() - cell * 0.54;
        if (OceanBoard.active()) {
            double wide = fm.stringWidth(label) + cell * 0.8;
            double tall = fm.getHeight() + cell * 0.08;
            RoundRectangle2D plaque = new RoundRectangle2D.Double(r.getCenterX() - wide / 2, bandCenter - tall / 2,
                    wide, tall, tall, tall);
            g.setPaint(new GradientPaint(0, (float) plaque.getY(), new Color(20, 52, 86, 240), 0,
                    (float) plaque.getMaxY(), new Color(3, 14, 30, 240)));
            g.fill(plaque);
            g.setColor(new Color(0xD9B24E));
            g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.06)));
            g.draw(plaque);
        }
        g.setFont(font);
        g.setColor(text);
        g.drawString(label, (float) (r.getCenterX() - fm.stringWidth(label) / 2.0),
                (float) (bandCenter + (fm.getAscent() - fm.getDescent()) / 2.0));
    }

    private void drawCenter(Graphics2D g) {
        Board b = state.board();
        int o = b.offset();
        double x0 = px(o + 6);
        double y0 = py(o + 6);
        double x1 = px(o + 9);
        double y1 = py(o + 9);
        double cx = (x0 + x1) / 2;
        double cy = (y0 + y1) / 2;
        triangle(g, b.colorAt(Board.Corner.TOP_LEFT), x0, y0, x0, y1, cx, cy);
        triangle(g, b.colorAt(Board.Corner.TOP_RIGHT), x0, y0, x1, y0, cx, cy);
        triangle(g, b.colorAt(Board.Corner.BOTTOM_RIGHT), x1, y0, x1, y1, cx, cy);
        triangle(g, b.colorAt(Board.Corner.BOTTOM_LEFT), x0, y1, x1, y1, cx, cy);
        g.setColor(Theme.BOARD_LINE);
        g.setStroke(new BasicStroke((float) Math.max(1.2, cell * 0.06)));
        g.draw(new Rectangle2D.Double(x0, y0, x1 - x0, y1 - y0));
        if (OceanBoard.active()) {
            OceanBoard.paintFinishFrame(g, new Rectangle2D.Double(x0, y0, x1 - x0, y1 - y0), cell);
            OceanBoard.paintGoal(g, new Rectangle2D.Double(x0, y0, x1 - x0, y1 - y0), cell);
        }
    }

    private void triangle(Graphics2D g, PlayerColor color, double ax, double ay, double bx, double by, double cx,
                          double cy) {
        Path2D t = new Path2D.Double();
        t.moveTo(ax, ay);
        t.lineTo(bx, by);
        t.lineTo(cx, cy);
        t.closePath();
        // Lighter at the outer edge, deeper towards the centre: the finish looks like a shallow pyramid.
        double mx = (ax + bx) / 2;
        double my = (ay + by) / 2;
        g.setPaint(new GradientPaint((float) mx, (float) my, Theme.mix(Theme.player(color), Color.WHITE, 0.2),
                (float) cx, (float) cy, Theme.mix(Theme.player(color), Theme.playerDark(color), 0.45)));
        g.fill(t);
        g.setColor(Theme.BOARD_LINE);
        g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.045)));
        g.draw(t);
    }

    private void paintDynamic(Graphics2D g) {
        if (showActiveGlow && !state.isGameOver()) {
            PlayerColor active = state.currentPlayer().color();
            Rectangle2D r = castleRect(active);
            double a = 0.55 + 0.35 * Math.sin(pulsePhase);
            RoundRectangle2D ring = new RoundRectangle2D.Double(r.getX() + cell * 0.06, r.getY() + cell * 0.06,
                    r.getWidth() - cell * 0.12, r.getHeight() - cell * 0.12, cell * 0.8, cell * 0.8);
            g.setColor(Theme.alpha(Color.WHITE, (int) (150 * a)));
            g.setStroke(new BasicStroke((float) (cell * 0.22)));
            g.draw(ring);
            g.setColor(Theme.alpha(Theme.playerDark(active), (int) (255 * a)));
            g.setStroke(new BasicStroke((float) (cell * 0.09)));
            g.draw(ring);
        }
        if (hovered != null && targets.containsKey(hovered)) {
            drawPreview(g, hovered, targets.get(hovered));
        }
        drawWeather(g);
        drawMoorings(g);
        drawBlocks(g);
        drawRipples(g);
        drawWater(g);
        drawPieces(g);
        drawBursts(g);
        drawBanner(g);
    }

    private void drawPreview(Graphics2D g, Piece piece, int target) {
        Board b = state.board();
        Color color = Theme.playerDark(piece.color());
        Point2D.Double dest = target >= b.finishIndex() ? finishSpot(piece) : cellCenter(b.cellAt(piece.color(), target));
        if (piece.inCastle()) {
            Point2D.Double from = castleSpot(piece);
            g.setColor(Theme.alpha(color, 170));
            g.setStroke(new BasicStroke((float) (cell * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    new float[] {(float) (cell * 0.18), (float) (cell * 0.14)}, 0f));
            g.draw(new Line2D.Double(px(from.x), py(from.y), px(dest.x), py(dest.y)));
        } else {
            for (int i = piece.progress() + 1; i < target; i++) {
                Point2D.Double p = cellCenter(b.cellAt(piece.color(), i));
                double r = cell * 0.11;
                g.setColor(Theme.alpha(color, 175));
                g.fill(new Ellipse2D.Double(px(p.x) - r, py(p.y) - r, r * 2, r * 2));
            }
        }
        double rr = cell * 0.44;
        g.setColor(Theme.alpha(Theme.player(piece.color()), 70));
        g.fill(new Ellipse2D.Double(px(dest.x) - rr, py(dest.y) - rr, rr * 2, rr * 2));
        g.setColor(color);
        g.setStroke(new BasicStroke((float) (cell * 0.07), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                new float[] {(float) (cell * 0.16), (float) (cell * 0.1)}, (float) (pulsePhase * cell * 0.1)));
        g.draw(new Ellipse2D.Double(px(dest.x) - rr, py(dest.y) - rr, rr * 2, rr * 2));

        int steps = piece.inCastle() ? 0 : target - piece.progress();
        String label = piece.inCastle() ? "Start" : "+" + steps;
        Font font = Theme.font(Font.BOLD, (float) Math.max(12, cell * 0.38));
        FontMetrics fm = g.getFontMetrics(font);
        double w = fm.stringWidth(label) + cell * 0.4;
        double h = fm.getHeight() + 2;
        double lx = Math.max(ox, Math.min(ox + n * cell - w, px(dest.x) - w / 2));
        double ly = Math.max(oy, py(dest.y) - rr - h - 2);
        g.setColor(Theme.playerDark(piece.color()));
        g.fill(new RoundRectangle2D.Double(lx, ly, w, h, h, h));
        g.setColor(Color.WHITE);
        g.setFont(font);
        g.drawString(label, (float) (lx + (w - fm.stringWidth(label)) / 2), (float) (ly + (h + fm.getAscent() - fm.getDescent()) / 2));
    }

    private void drawRipples(Graphics2D g) {
        long now = System.currentTimeMillis();
        for (Ripple r : ripples) {
            double age = (now - r.start()) / (double) RIPPLE_MILLIS;
            if (age < 0 || age >= 1) {
                continue;
            }
            double w = cell * (0.55 + 0.75 * age) * (0.6 + 0.4 * r.strength());
            double h = w * 0.42;                                   // flat: it lies on the board
            double x = px(r.x());
            double y = py(r.y()) + cell * 0.16;
            int alpha = (int) (170 * r.strength() * Math.pow(1 - age, 2));
            g.setColor(Theme.alpha(Theme.mix(r.color(), Color.WHITE, 0.55), alpha));
            g.setStroke(new BasicStroke((float) (cell * 0.07 * (1 - age * 0.6))));
            g.draw(new Ellipse2D.Double(x - w / 2, y - h / 2, w, h));
        }
    }

    private void drawPieces(Graphics2D g) {
        Board b = state.board();
        Map<Cell, List<Piece>> byCell = new HashMap<>();
        List<Piece> all = new ArrayList<>();
        for (Player p : state.players()) {
            for (Piece piece : p.pieces()) {
                all.add(piece);
                if (piece.onBoard() && !overrides.containsKey(piece)) {
                    byCell.computeIfAbsent(b.cellAt(piece.color(), piece.progress()), k -> new ArrayList<>()).add(piece);
                }
            }
        }
        all.sort((x, y) -> Integer.compare(order(x), order(y)));
        for (Piece piece : all) {
            Point2D.Double pos;
            double scale = 1.0;
            if (overrides.containsKey(piece)) {
                pos = overrides.get(piece);
            } else if (piece.inCastle()) {
                pos = castleSpot(piece);
            } else if (piece.finished()) {
                pos = finishSpot(piece);
                scale = 0.58;
            } else {
                List<Piece> group = byCell.get(b.cellAt(piece.color(), piece.progress()));
                pos = cellCenter(b.cellAt(piece.color(), piece.progress()));
                if (group != null && group.size() > 1) {
                    double[] off = groupOffset(group.indexOf(piece), group.size());
                    pos = new Point2D.Double(pos.x + off[0], pos.y + off[1]);
                    scale = 0.72;
                }
            }
            boolean legal = targets.containsKey(piece);
            double bob = legal ? Math.sin(pulsePhase * 1.3) * 0.05 : 0;
            double x = px(pos.x);
            double y = py(pos.y - bob);
            double r = cell * 0.4 * scale * (piece == hovered ? 1.12 : 1.0);
            if (free.containsKey(piece)) {
                paintPiece(g, x, y, r, piece, 0);
                continue;
            }
            if (legal) {
                double gr = r * 1.32 + Math.sin(pulsePhase) * cell * 0.04;
                g.setColor(Theme.alpha(Color.WHITE, 230));
                g.setStroke(new BasicStroke((float) (cell * 0.1)));
                g.draw(new Ellipse2D.Double(x - gr, y - gr - r * 0.12, gr * 2, gr * 2));
                g.setColor(Theme.playerDark(piece.color()));
                g.setStroke(new BasicStroke((float) (cell * 0.055)));
                g.draw(new Ellipse2D.Double(x - gr, y - gr - r * 0.12, gr * 2, gr * 2));
            }
            paintPiece(g, x, y, r, piece, 0);
            if (legal && interactive) {
                paintNumber(g, x + r * 0.8, y + r * 0.55, piece);
            }
        }
    }

    /** The key that chooses a movable piece, on a small white disc at its lower right. */
    private void paintNumber(Graphics2D g, double x, double y, Piece piece) {
        double r = Math.max(6, cell * 0.19);
        Ellipse2D disc = new Ellipse2D.Double(x - r, y - r, r * 2, r * 2);
        g.setColor(Color.WHITE);
        g.fill(disc);
        g.setColor(Theme.playerDark(piece.color()));
        g.setStroke(new BasicStroke((float) Math.max(1, r * 0.18)));
        g.draw(disc);
        g.fill(Icons.glyph(String.valueOf(piece.index() + 1), Theme.font(Font.BOLD, 30f), x, y, r * 1.2));
    }

    // ------------------------------------------------------------------ water effects (decoration only)

    private static final int WAKE_MILLIS = 450;
    private static final int SPLASH_MILLIS = 650;
    private static final int ROCK_MILLIS = 1100;

    /** A bubble of foam behind a swimming shark, or one drop of a splash, in cell units. */
    private record Foam(double x, double y, double dx, double dy, long start, int millis, double size) {
    }

    private final java.util.List<Foam> foam = new java.util.ArrayList<>();
    private final Map<PlayerColor, Long> rocking = new HashMap<>();
    private final Map<Piece, Double> headings = new HashMap<>();
    private final Map<Piece, Double> swimming = new HashMap<>();

    /** A short flourish on one spot: a shark reaches the finish, or comes to rest under protection. */
    private record Burst(double x, double y, long start, boolean finish, Color color) {
    }

    private static final int BURST_MILLIS = 800;
    private final java.util.List<Burst> bursts = new java.util.ArrayList<>();

    private void burst(Point2D.Double at, boolean finish, PlayerColor color) {
        if (effects()) {
            bursts.add(new Burst(at.x, at.y, System.currentTimeMillis(), finish, Theme.player(color)));
            updatePulse();
        }
    }

    /** A landing under protection (FR-27) shows the shield that now covers the piece. */
    private void landedOn(Piece piece, Cell cell) {
        Square square = state.board().squareAt(cell);
        if (square != null && square.type().isProtected()) {
            VisualEvents.fire(VisualEvents.Type.SHARK_PROTECTED);
            burst(cellCenter(cell), false, piece.color());
        }
    }

    private void drawBursts(Graphics2D g) {
        long now = System.currentTimeMillis();
        for (Burst b : bursts) {
            double age = (now - b.start()) / (double) BURST_MILLIS;
            if (age < 0 || age >= 1) {
                continue;
            }
            double x = px(b.x());
            double y = py(b.y());
            double grow = Animations.easeOut(age);
            int alpha = (int) (235 * (1 - age));
            Color light = b.finish() ? new Color(255, 214, 90) : new Color(150, 226, 255);
            g.setColor(Theme.alpha(light, alpha));
            g.setStroke(new BasicStroke((float) (cell * 0.12 * (1 - age) + 1), BasicStroke.CAP_ROUND,
                    BasicStroke.JOIN_ROUND));
            if (b.finish()) {
                for (int i = 0; i < 12; i++) {
                    double a = Math.PI * i / 6;
                    g.draw(new Line2D.Double(x + Math.cos(a) * cell * (0.4 + grow), y + Math.sin(a) * cell
                            * (0.4 + grow), x + Math.cos(a) * cell * (0.7 + 1.7 * grow),
                            y + Math.sin(a) * cell * (0.7 + 1.7 * grow)));
                }
                double r = cell * (0.4 + 1.3 * grow);
                g.draw(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
            } else {
                double r = cell * (0.55 + 0.35 * grow);
                Path2D shield = new Path2D.Double();
                shield.moveTo(x, y - r);
                shield.lineTo(x + r * 0.86, y - r * 0.55);
                shield.curveTo(x + r * 0.8, y + r * 0.35, x + r * 0.45, y + r * 0.75, x, y + r);
                shield.curveTo(x - r * 0.45, y + r * 0.75, x - r * 0.8, y + r * 0.35, x - r * 0.86, y - r * 0.55);
                shield.closePath();
                g.setColor(Theme.alpha(Theme.NAVY, alpha));
                g.setStroke(new BasicStroke((float) (cell * 0.24 * (1 - age) + 2), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.draw(shield);
                g.setColor(Theme.alpha(light, alpha));
                g.setStroke(new BasicStroke((float) (cell * 0.12 * (1 - age) + 1), BasicStroke.CAP_ROUND,
                        BasicStroke.JOIN_ROUND));
                g.draw(shield);
                g.setColor(Theme.alpha(light, alpha / 4));
                g.fill(shield);
            }
        }
    }

    /**
     * A chain ring round a Double Block (FR-28): two or more sharks of one colour on one square of the shared
     * route. It follows the positions, exactly as the rule does.
     */
    private void drawBlocks(Graphics2D g) {
        if (!OceanBoard.active()) {
            return;
        }
        for (Player player : state.players()) {
            Map<Cell, Integer> count = new HashMap<>();
            for (Piece piece : player.pieces()) {
                if (piece.onBoard() && !overrides.containsKey(piece)
                        && piece.progress() < state.board().homeStartIndex()) {
                    count.merge(state.board().cellAt(piece.color(), piece.progress()), 1, Integer::sum);
                }
            }
            count.forEach((at, pieces) -> {
                if (pieces < 2) {
                    return;
                }
                Point2D.Double c = cellCenter(at);
                double r = cell * 0.68;
                Ellipse2D ring = new Ellipse2D.Double(px(c.x) - r, py(c.y) - r, 2 * r, 2 * r);
                g.setColor(Theme.playerDark(player.color()));
                g.setStroke(new BasicStroke((float) (cell * 0.2)));
                g.draw(ring);
                g.setColor(new Color(255, 226, 130));
                g.setStroke(new BasicStroke((float) (cell * 0.09), BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                        new float[] {(float) (cell * 0.28), (float) (cell * 0.18)}, 0f));
                g.draw(ring);
            });
        }
    }

    private boolean atmosphere;

    /** Lets the level's weather move in the water: for the live game; a replay board stays still. */
    public void setAtmosphere(boolean atmosphere) {
        this.atmosphere = atmosphere;
        updatePulse();
    }

    /** Whether the water should keep moving: on screen, with effects allowed. */
    private boolean ambient() {
        return atmosphere && state != null && effects() && isShowing();
    }

    /** Sparkles, glints or rain in the water of the homes; never over a tile. */
    private void drawWeather(Graphics2D g) {
        if (!ambient()) {
            return;
        }
        java.awt.geom.Area water = new java.awt.geom.Area();
        for (Board.Corner corner : Board.Corner.values()) {
            Rectangle2D r = castleRect(state.board().colorAt(corner));
            water.add(new java.awt.geom.Area(new RoundRectangle2D.Double(r.getX() + cell * 0.2,
                    r.getY() + cell * 0.2, r.getWidth() - cell * 0.4, r.getHeight() - cell * 0.4, cell * 0.8,
                    cell * 0.8)));
        }
        OceanWeather.paintLive(g, state.difficulty(), water, cell, System.currentTimeMillis());
    }

    private static boolean effects() {
        return !Animations.instant && !Animations.reducedMotion && OceanBoard.active();
    }

    private void wake(Point2D.Double at, double heading) {
        if (effects()) {
            double side = (Math.random() - 0.5) * 0.35;
            foam.add(new Foam(at.x - Math.cos(heading) * 0.45 - Math.sin(heading) * side,
                    at.y - Math.sin(heading) * 0.45 + Math.cos(heading) * side, 0, 0, System.currentTimeMillis(),
                    WAKE_MILLIS, 0.1 + Math.random() * 0.1));
        }
    }

    private void splash(Point2D.Double at) {
        if (effects()) {
            for (int i = 0; i < 26; i++) {
                double angle = Math.PI * 2 * i / 26 + Math.random() * 0.3;
                double speed = 0.5 + Math.random() * 1.1;
                foam.add(new Foam(at.x, at.y, Math.cos(angle) * speed, Math.sin(angle) * speed,
                        System.currentTimeMillis(), SPLASH_MILLIS, 0.1 + Math.random() * 0.16));
            }
            updatePulse();
        }
    }

    private void rock(PlayerColor color) {
        if (effects()) {
            rocking.put(color, System.currentTimeMillis());
            updatePulse();
        }
    }

    /** Drops what has faded. @return whether any water is still moving */
    private boolean waterMoving() {
        long now = System.currentTimeMillis();
        foam.removeIf(f -> now - f.start() >= f.millis());
        rocking.values().removeIf(start -> now - start >= ROCK_MILLIS);
        bursts.removeIf(b -> now - b.start() >= BURST_MILLIS);
        return !foam.isEmpty() || !rocking.isEmpty() || !bursts.isEmpty();
    }

    private void drawMoorings(Graphics2D g) {
        if (!OceanBoard.active()) {
            return;
        }
        long now = System.currentTimeMillis();
        for (Board.Corner corner : Board.Corner.values()) {
            PlayerColor color = state.board().colorAt(corner);
            double roll = 0;
            Long start = rocking.get(color);
            if (start != null) {
                double age = Math.min(1, (now - start) / (double) ROCK_MILLIS);
                roll = Math.sin(age * Math.PI * 5) * (1 - age) * 0.11;
            }
            Rectangle2D home = castleRect(color);
            boolean playing = state.playerOf(color) != null;
            if (roll != 0) {
                OceanBoard.paintMooring(g, home, cell, color, playing, SPOTS, roll);
            } else {
                double angle = roll;
                OceanBoard.stamp(g, "mooring " + color + " " + cell + " " + playing, home,
                        into -> OceanBoard.paintMooring(into, home, cell, color, playing, SPOTS, angle));
            }
        }
    }

    private void drawWater(Graphics2D g) {
        long now = System.currentTimeMillis();
        for (Foam f : foam) {
            double age = (now - f.start()) / (double) f.millis();
            if (age < 0 || age >= 1) {
                continue;
            }
            double travel = Animations.easeOut(age);
            double size = cell * f.size() * (1 + age);
            g.setColor(new Color(235, 250, 255, (int) (210 * (1 - age) * (1 - age))));
            g.fill(new Ellipse2D.Double(px(f.x() + f.dx() * travel) - size / 2,
                    py(f.y() + f.dy() * travel) - size / 2, size, size));
        }
    }

    private void paintPiece(Graphics2D g, double x, double y, double r, Piece piece, double lift) {
        if (OceanBoard.active()) {
            Double turned = headings.get(piece);
            Double swim = swimming.get(piece);
            double look = turned != null ? turned : heading(piece);
            looks.put(piece, look);
            if (lift == 0 && swim == null && turned == null) {
                OceanBoard.stamp(g, "piece " + piece.color() + " " + r + " " + look,
                        new Rectangle2D.Double(x - r * 1.8, y - r * 1.8, r * 3.6, r * 3.6),
                        into -> OceanBoard.paintPiece(into, x, y, r, piece.color(), 0, look, Double.NaN, 0));
            } else {
                OceanBoard.paintPiece(g, x, y, r, piece.color(), lift, look, swim != null ? swim : Double.NaN,
                        free.getOrDefault(piece, 0.0));
            }
        } else {
            paintPawn(g, x, y, r, piece.color(), lift);
        }
    }

    private static double direction(Point2D.Double from, Point2D.Double to) {
        return Math.atan2(to.y - from.y, to.x - from.x);
    }

    /** Towards the next square of its route; at home and in the middle the shark looks up. */
    private double heading(Piece piece) {
        Board b = state.board();
        if (!piece.onBoard() || piece.progress() + 1 >= b.finishIndex()) {
            return -Math.PI / 2;
        }
        Cell here = b.cellAt(piece.color(), piece.progress());
        Cell next = b.cellAt(piece.color(), piece.progress() + 1);
        return Math.atan2(next.row() - here.row(), next.col() - here.col());
    }

    private int order(Piece p) {
        if (overrides.containsKey(p)) {
            return 3;
        }
        if (p == hovered) {
            return 2;
        }
        return targets.containsKey(p) ? 1 : 0;
    }

    private static double[] groupOffset(int index, int size) {
        if (size == 2) {
            return new double[] {index == 0 ? -0.19 : 0.19, 0};
        }
        if (size == 3) {
            double[][] o = {{-0.19, -0.14}, {0.19, -0.14}, {0, 0.18}};
            return o[Math.min(index, 2)];
        }
        double[][] o = {{-0.19, -0.16}, {0.19, -0.16}, {-0.19, 0.18}, {0.19, 0.18}};
        return o[index % 4];
    }

    /** Small pawn icon for player lists and cards. */
    public static javax.swing.Icon pawnIcon(PlayerColor color, int size) {
        return new javax.swing.Icon() {
            @Override
            public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                if (OceanBoard.active()) {
                    Brand.paintMedallion(g2, color, x + size / 2.0, y + size / 2.0, size * 0.45);
                } else {
                    paintPawn(g2, x + size / 2.0, y + size * 0.55, size * 0.46, color);
                }
                g2.dispose();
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

    /** Pawn in the style of the official diagrams: coloured base, white stem, glossy head. */
    public static void paintPawn(Graphics2D g, double cx, double cy, double r, PlayerColor color) {
        paintPawn(g, cx, cy, r, color, 0);
    }

    /**
     * Soft 3D pawn. Its shadow stays on the board at {@code cy}; the pawn itself is drawn {@code lift} pixels
     * higher, and the shadow grows softer and smaller the higher it is lifted.
     */
    private static void paintPawn(Graphics2D g, double cx, double cy, double r, PlayerColor color, double lift) {
        Color base = Theme.player(color);
        Color dark = Theme.playerDark(color);
        Color light = Theme.mix(base, Color.WHITE, 0.5);
        double ground = cy + r * 0.12;
        double away = Math.min(1.0, lift / (r * 3));
        double sw = r * (1.8 - away * 0.5);
        double sh = r * (0.56 - away * 0.16);
        g.setPaint(new RadialGradientPaint((float) cx, (float) (ground + r * 0.66), (float) (sw / 2),
                new float[] {0f, 1f}, new Color[] {new Color(0, 0, 0, (int) (95 - away * 45)), new Color(0, 0, 0, 0)}));
        g.fill(new Ellipse2D.Double(cx - sw / 2, ground + r * 0.66 - sh / 2, sw, sh));
        double y = ground - lift;
        Ellipse2D disk = new Ellipse2D.Double(cx - r * 0.82, y - r * 0.02, r * 1.64, r * 0.86);
        // The base's rim, a little lower and darker: it gives the disk its thickness.
        g.setColor(dark);
        g.fill(new Ellipse2D.Double(cx - r * 0.82, y + r * 0.1, r * 1.64, r * 0.86));
        g.setPaint(new GradientPaint((float) cx, (float) (y - r * 0.02), light, (float) cx, (float) (y + r * 0.84), dark));
        g.fill(disk);
        g.setColor(dark);
        g.setStroke(new BasicStroke((float) Math.max(1.0, r * 0.1)));
        g.draw(disk);
        RoundRectangle2D stem = new RoundRectangle2D.Double(cx - r * 0.27, y - r * 0.5, r * 0.54, r * 0.86, r * 0.3, r * 0.3);
        // A round stem: light on the left, shaded on the right.
        g.setPaint(new GradientPaint((float) (cx - r * 0.27), (float) y, Color.WHITE,
                (float) (cx + r * 0.27), (float) y, new Color(0xCDD3E0)));
        g.fill(stem);
        g.setColor(Theme.alpha(dark, 170));
        g.setStroke(new BasicStroke((float) Math.max(0.8, r * 0.07)));
        g.draw(stem);
        Ellipse2D head = new Ellipse2D.Double(cx - r * 0.55, y - r * 1.16, r * 1.1, r * 1.1);
        g.setPaint(new RadialGradientPaint((float) (cx - r * 0.2), (float) (y - r * 0.85), (float) (r * 0.85),
                new float[] {0f, 0.55f, 1f}, new Color[] {light, base, dark}));
        g.fill(head);
        g.setColor(dark);
        g.setStroke(new BasicStroke((float) Math.max(1.0, r * 0.09)));
        g.draw(head);
        // Specular highlight with a soft edge, and a faint rim light on the shaded side.
        g.setPaint(new RadialGradientPaint((float) (cx - r * 0.17), (float) (y - r * 0.9), (float) (r * 0.24),
                new float[] {0f, 1f}, new Color[] {new Color(255, 255, 255, 230), new Color(255, 255, 255, 0)}));
        g.fill(new Ellipse2D.Double(cx - r * 0.41, y - r * 1.14, r * 0.48, r * 0.48));
        g.setColor(new Color(255, 255, 255, 60));
        g.setStroke(new BasicStroke((float) Math.max(0.8, r * 0.06)));
        g.draw(new java.awt.geom.Arc2D.Double(cx - r * 0.47, y - r * 1.08, r * 0.94, r * 0.94, 280, 70,
                java.awt.geom.Arc2D.OPEN));
        // B9: each colour also has its own shape, so players who confuse colours can still tell pieces apart.
        Theme.paintMark(g, color, cx, y - r * 0.61, r * 0.6);
    }

    /** How long a banner stays (ms). */
    private static final int BANNER_MILLIS = 2300;

    private void drawBanner(Graphics2D g) {
        if (bannerText == null) {
            return;
        }
        double alpha = 1.0;
        if (!Animations.instant) {
            long t = System.currentTimeMillis() - bannerStart;
            if (t > BANNER_MILLIS) {
                bannerText = null;
                return;
            }
            alpha = t < 140 ? t / 140.0 : t > 1900 ? (2300 - t) / 400.0 : 1.0;
        }
        Font font = Theme.font(Font.BOLD, (float) Math.max(16, Math.min(24, cell * 0.62)));
        FontMetrics fm = g.getFontMetrics(font);
        double w = fm.stringWidth(bannerText) + 44;
        double h = fm.getHeight() + 18;
        double x = getWidth() / 2.0 - w / 2;
        double y = oy + n * cell * 0.5 - h / 2;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.max(0, Math.min(1, alpha))));
        g2.setColor(new Color(0, 0, 0, 70));
        g2.fill(new RoundRectangle2D.Double(x + 2, y + 5, w, h, h, h));
        g2.setColor(bannerColor);
        g2.fill(new RoundRectangle2D.Double(x, y, w, h, h, h));
        g2.setColor(OceanBoard.active() ? new Color(0xF2CC55) : Color.WHITE);
        g2.setStroke(new BasicStroke(2.5f));
        g2.draw(new RoundRectangle2D.Double(x, y, w, h, h, h));
        g2.setFont(font);
        boolean lightFill = (bannerColor.getRed() * 299 + bannerColor.getGreen() * 587 + bannerColor.getBlue() * 114) / 1000 > 170;
        g2.setColor(lightFill ? Theme.TEXT : Color.WHITE);
        g2.drawString(bannerText, (float) (x + 22), (float) (y + (h + fm.getAscent() - fm.getDescent()) / 2));
        g2.dispose();
    }

    // ------------------------------------------------------------------ hit testing

    /** The piece drawn under a point, preferring highlighted pieces. */
    public Piece pieceAt(Point p) {
        if (state == null) {
            return null;
        }
        layoutBoard();
        Piece best = null;
        double bestDist = Double.MAX_VALUE;
        for (Player player : state.players()) {
            for (Piece piece : player.pieces()) {
                Point2D.Double pos = overrides.getOrDefault(piece, restingPosition(piece));
                double dist = p.distance(px(pos.x), py(pos.y) - cell * 0.1);
                double radius = cell * (targets.containsKey(piece) ? 0.55 : 0.42);
                if (dist <= radius && (best == null || targets.containsKey(piece) && !targets.containsKey(best)
                        || dist < bestDist && targets.containsKey(piece) == targets.containsKey(best))) {
                    best = piece;
                    bestDist = dist;
                }
            }
        }
        return best;
    }

    /** Screen position of a piece (used by tests to click it). */
    public Point screenPosition(Piece piece) {
        layoutBoard();
        Point2D.Double pos = restingPosition(piece);
        return new Point((int) Math.round(px(pos.x)), (int) Math.round(py(pos.y) - cell * 0.1));
    }

    /**
     * Bonus B11: where a point given in cells (as {@link #castleSpot} returns it) is drawn, in pixels of this
     * component, at its current size. Read-only; needs a game ({@link #setGame}).
     *
     * @param cellPoint a point in cell units
     * @return the same point in pixels
     */
    public Point2D.Double toScreen(Point2D.Double cellPoint) {
        layoutBoard();
        return new Point2D.Double(px(cellPoint.x), py(cellPoint.y));
    }

    /**
     * Bonus B11: the side of one cell, in pixels, at the current size. Read-only; needs a game ({@link #setGame}).
     *
     * @return the cell size in pixels
     */
    public double cellPixels() {
        layoutBoard();
        return cell;
    }
}
