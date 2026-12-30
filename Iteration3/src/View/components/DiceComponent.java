package View.components;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javax.swing.JComponent;

import Model.DieType;

/**
 * A die drawn as a real cube with Java2D (bonus B6, "Tabletop Reef"): white regular die, orange Boost die,
 * purple UltraBoost die.
 *
 * <p>The cube has an orientation (a unit quaternion). It is projected orthographically, so each visible face
 * is an exact affine image of a square, and its pips are drawn in that face's own plane. The faces are lit by
 * one light from the top left, the same direction as the board's shadows. A roll tumbles the cube around a
 * random axis, with hops that lose height, and it comes to rest showing the rolled value on its front face;
 * the ground shadow shrinks while the die is in the air. In instant mode (tests, reduced motion) it lands at
 * once. The Model decides the value: this class only shows it.
 */
public class DiceComponent extends JComponent {

    private static final int[][][] PIPS = {
            {},
            {{1, 1}},
            {{0, 0}, {2, 2}},
            {{0, 0}, {1, 1}, {2, 2}},
            {{0, 0}, {0, 2}, {2, 0}, {2, 2}},
            {{0, 0}, {0, 2}, {1, 1}, {2, 0}, {2, 2}},
            {{0, 0}, {0, 2}, {1, 0}, {1, 2}, {2, 0}, {2, 2}},
    };

    /**
     * The six faces in the die's own coordinates (x right, y down, z towards the viewer): the normal, and the
     * two edge directions of the face square (a x b = normal). Opposite faces add up to 7, as on a real die.
     */
    private static final double[][][] FACES = {
            null,
            {{0, 0, 1}, {1, 0, 0}, {0, 1, 0}},
            {{0, -1, 0}, {1, 0, 0}, {0, 0, 1}},
            {{1, 0, 0}, {0, 0, -1}, {0, 1, 0}},
            {{-1, 0, 0}, {0, 0, 1}, {0, 1, 0}},
            {{0, 1, 0}, {1, 0, 0}, {0, 0, -1}},
            {{0, 0, -1}, {-1, 0, 0}, {0, 1, 0}},
    };

    /** The one light of the scene: from the top left and in front, as for the board (screen y points down). */
    private static final double[] LIGHT = normalize(new double[] {-0.35, -0.55, 0.76});

    /** The resting view: tipped forward and turned, so the front, the top and the right faces show. */
    private static final Quat REST = Quat.axisAngle(1, 0, 0, -0.42).times(Quat.axisAngle(0, 1, 0, -0.50));

    /** Length of the tumbling animation (ms); NFR-03 allows one second for the result. */
    public static final int ROLL_MILLIS = 620;

    private final Random random = new Random();
    private DieType type;
    private int value;
    private double tilt;
    private double lift;
    private Quat orientation = restingFor(1);
    private boolean dimmed = true;

    public DiceComponent(DieType type, int size) {
        this.type = type;
        setOpaque(false);
        setPreferredSize(new Dimension(size, size));
        setMinimumSize(new Dimension(size, size));
    }

    public void setType(DieType type) {
        this.type = type;
        repaint();
    }

    public DieType getType() {
        return type;
    }

    /** Shows a face; 0 shows an empty die. */
    public void setValue(int value) {
        this.value = value;
        orientation = restingFor(faceShowing(value));
        lift = 0;
        repaint();
    }

    public int getValue() {
        return value;
    }

    /** Static rotation in radians (decorative dice on the main menu). */
    public void setTilt(double radians) {
        this.tilt = radians;
        repaint();
    }

    /** Faded look used before the first roll of a turn. */
    public void setDimmed(boolean dimmed) {
        this.dimmed = dimmed;
        repaint();
    }

    /** Follows the progress of each roll, 0 to 1, so the screen can draw around the die. */
    public void setRollListener(java.util.function.DoubleConsumer listener) {
        rollListener = listener;
    }

    private java.util.function.DoubleConsumer rollListener = t -> {
    };

    /** Tumbles the cube and lands on {@code finalValue} (NFR-03: under one second). */
    public void roll(int finalValue, Runnable onDone) {
        dimmed = false;
        if (type == DieType.REGULAR) {
            Sfx.play(Sfx.Sound.ROLL);   // once per roll: the special die rolls together with this one
            VisualEvents.fire(VisualEvents.Type.DICE_ROLL_STARTED);
        }
        Quat end = restingFor(faceShowing(finalValue));
        double[] axis = tumbleAxis(faceShowing(finalValue), random);
        double turns = Math.PI * 2 * (1.6 + random.nextDouble() * 0.6);
        Animations.animate(ROLL_MILLIS, t -> {
            if (t >= 1.0) {
                orientation = end;
                value = finalValue;
                lift = 0;
                if (type == DieType.REGULAR) {
                    VisualEvents.fire(VisualEvents.Type.DICE_LANDED);
                }
            } else {
                orientation = tumble(end, axis, turns, t);
                value = labelOf(frontFace(orientation));
                lift = hop(t);
            }
            rollListener.accept(t);
            repaint();
        }, onDone);
    }

    /** The orientation at time {@code t} (0-1) of a roll that ends at {@code end}: fast at first, then slower. */
    static Quat tumble(Quat end, double[] axis, double turns, double t) {
        double eased = 1 - Math.pow(1 - t, 3);
        return end.times(Quat.axisAngle(axis[0], axis[1], axis[2], (1 - eased) * turns));
    }

    /**
     * A random axis at right angles to the final face (in the die's own frame), so the result face really
     * rolls into view: around an axis through that face, the die would only spin in place.
     */
    static double[] tumbleAxis(int face, Random random) {
        double[] n = FACES[face][0];
        double[] r = {random.nextGaussian(), random.nextGaussian(), random.nextGaussian()};
        double k = dot(r, n);
        double[] perpendicular = {r[0] - k * n[0], r[1] - k * n[1], r[2] - k * n[2]};
        return dot(perpendicular, perpendicular) < 1e-6 ? FACES[face][1] : normalize(perpendicular);
    }

    /** Height of the die at time {@code t} (0-1), as a share of its size: two hops that lose height. */
    static double hop(double t) {
        return Math.abs(Math.sin(t * Math.PI * 2.0)) * Math.pow(1 - t, 1.4) * 0.32;
    }

    // ------------------------------------------------------------------ geometry

    /** The face (1-6) that shows {@code value} (on a 3-sided die, the first of its two opposite faces). */
    private static int faceShowing(int value) {
        return value <= 0 ? 1 : Math.min(6, value);
    }

    /**
     * The value printed on {@code face}: 1-6, or for the 3-sided Boost and UltraBoost dice 1-3 twice, each
     * value on two opposite faces (1 and 6, 2 and 5, 3 and 4), as on a real d3.
     */
    private int labelOf(int face) {
        int faces = Math.max(1, type.faces());
        return faces >= 6 ? face : Math.min(face, 7 - face);
    }

    /** For tests: shows one frame of a roll. */
    void showFrame(Quat pose, double height) {
        orientation = pose;
        lift = height;
    }

    /** The orientation at rest with {@code face} in front. */
    static Quat restingFor(int face) {
        Quat toFront = switch (face) {
            case 2 -> Quat.axisAngle(1, 0, 0, -Math.PI / 2);
            case 5 -> Quat.axisAngle(1, 0, 0, Math.PI / 2);
            case 3 -> Quat.axisAngle(0, 1, 0, -Math.PI / 2);
            case 4 -> Quat.axisAngle(0, 1, 0, Math.PI / 2);
            case 6 -> Quat.axisAngle(0, 1, 0, Math.PI);
            default -> Quat.IDENTITY;
        };
        return REST.times(toFront);
    }

    /** @return the face whose normal points most towards the viewer */
    static int frontFace(Quat q) {
        int best = 1;
        double bestZ = -2;
        for (int f = 1; f <= 6; f++) {
            double z = q.rotate(FACES[f][0])[2];
            if (z > bestZ) {
                bestZ = z;
                best = f;
            }
        }
        return best;
    }

    /** For tests: the value on the face nearest the viewer at this moment. */
    int frontValue() {
        return labelOf(frontFace(orientation));
    }

    /** For tests: how high the die is in the air, as a share of its size (0 when it rests). */
    double lift() {
        return lift;
    }

    // ------------------------------------------------------------------ painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        double s = Math.min(getWidth(), getHeight()) - 4;
        double cx = getWidth() / 2.0;
        double cy = getHeight() / 2.0 + s * 0.04;
        g2.rotate(tilt, getWidth() / 2.0, getHeight() / 2.0);
        if (dimmed) {
            g2.setComposite(AlphaComposite.SrcOver.derive(0.55f));
        }
        double half = s * 0.30;
        double up = lift * s;
        // Keep the whole flight inside the component, which Swing clips: a turned cube reaches further
        // than a resting one, so shrink it a little if needed and never lift it past the top edge.
        double margin = s * 0.05 + 1.5;
        double minY = 0;
        double maxY = 0;
        double maxX = 0;
        for (int i = 0; i < 8; i++) {
            double[] v = orientation.rotate(new double[] {(i & 1) == 0 ? -1 : 1, (i & 2) == 0 ? -1 : 1,
                    (i & 4) == 0 ? -1 : 1});
            minY = Math.min(minY, v[1]);
            maxY = Math.max(maxY, v[1]);
            maxX = Math.max(maxX, Math.abs(v[0]));
        }
        double fit = Math.min(1, Math.min((cy - margin) / (-minY * half),
                Math.min((getHeight() - margin - cy) / (maxY * half), (getWidth() / 2.0 - margin) / (maxX * half))));
        half *= Math.max(0.5, fit);
        up = Math.max(0, Math.min(up, cy - margin + minY * half));

        // Ground shadow: smaller and fainter while the die is in the air.
        double sw = s * 0.78 * (1 - lift * 0.9);
        double sh = sw * 0.26;
        double shadowY = cy + s * 0.36;
        g2.setColor(new Color(8, 12, 30, Math.max(10, (int) (70 * (1 - lift * 1.6) + 10))));
        g2.fill(new Ellipse2D.Double(cx - sw / 2 + s * 0.03, shadowY - sh / 2, sw, sh));

        Colors c = colors();
        // Silhouette in the edge colour: the faces are inset on it, which reads as rounded, bevelled edges.
        List<Point2D.Double> corners = new ArrayList<>();
        for (int i = 0; i < 8; i++) {
            double[] v = orientation.rotate(new double[] {(i & 1) == 0 ? -half : half,
                    (i & 2) == 0 ? -half : half, (i & 4) == 0 ? -half : half});
            corners.add(new Point2D.Double(cx + v[0], cy - up + v[1]));
        }
        Shape hull = roundedHull(corners, s * 0.05);
        g2.setColor(c.edge());
        g2.fill(hull);

        int front = frontFace(orientation);
        for (int f = 1; f <= 6; f++) {
            double[] n = orientation.rotate(FACES[f][0]);
            if (n[2] <= 0.01) {
                continue;
            }
            double[] a = orientation.rotate(FACES[f][1]);
            double[] b = orientation.rotate(FACES[f][2]);
            // The face's unit square -> screen: its corner is centre - a - b, its sides are 2a and 2b.
            AffineTransform at = new AffineTransform(2 * half * a[0], 2 * half * a[1], 2 * half * b[0],
                    2 * half * b[1], cx + half * (n[0] - a[0] - b[0]), cy - up + half * (n[1] - a[1] - b[1]));
            paintFace(g2, at, f, f == front, n, c);
        }
        g2.setColor(Theme.alpha(c.edge().darker(), 150));
        g2.setStroke(new BasicStroke((float) Math.max(1.0, s * 0.018)));
        g2.draw(hull);
        g2.dispose();
    }

    private void paintFace(Graphics2D g2, AffineTransform at, int face, boolean front, double[] normal, Colors c) {
        double light = Math.max(0, dot(normal, LIGHT));
        double shade = 0.60 + 0.40 * light;
        Shape square = at.createTransformedShape(new RoundRectangle2D.Double(0.06, 0.06, 0.88, 0.88, 0.30, 0.30));
        Point2D p0 = at.transform(new Point2D.Double(0, 0), null);
        Point2D p1 = at.transform(new Point2D.Double(1, 1), null);
        g2.setPaint(new GradientPaint(p0, scale(c.face(), shade * 1.04), p1, scale(c.faceLow(), shade)));
        g2.fill(square);
        // A soft highlight on the face that looks most towards the light.
        double spec = Math.pow(light, 6);
        if (spec > 0.02) {
            g2.setColor(new Color(255, 255, 255, (int) (90 * spec)));
            g2.fill(at.createTransformedShape(new Ellipse2D.Double(0.10, 0.08, 0.55, 0.42)));
        }
        if (value <= 0) {
            if (front) {
                paintQuestionMark(g2, at, Theme.alpha(c.pip(), 130));
            }
            return;
        }
        for (int[] p : PIPS[labelOf(face)]) {
            double px = 0.25 + p[1] * 0.25;
            double py = 0.25 + p[0] * 0.25;
            double r = 0.085;
            // Drilled pip: a light lower rim, then the pip itself.
            g2.setColor(new Color(255, 255, 255, 110));
            g2.fill(at.createTransformedShape(new Ellipse2D.Double(px - r, py - r + 0.025, r * 2, r * 2)));
            g2.setColor(c.pip());
            g2.fill(at.createTransformedShape(new Ellipse2D.Double(px - r, py - r, r * 2, r * 2)));
        }
    }

    private static void paintQuestionMark(Graphics2D g2, AffineTransform at, Color color) {
        Font font = Theme.font(Font.BOLD, 100f);
        GlyphVector glyph = font.createGlyphVector(new FontRenderContext(null, true, true), "?");
        Rectangle2D box = glyph.getVisualBounds();
        AffineTransform toFace = new AffineTransform(at);
        double k = 0.55 / box.getHeight();
        toFace.translate(0.5 - box.getCenterX() * k, 0.5 - box.getCenterY() * k);
        toFace.scale(k, k);
        g2.setColor(color);
        g2.fill(toFace.createTransformedShape(glyph.getOutline()));
    }

    /** Convex hull of the projected corners (monotone chain), with lightly rounded corners. */
    private static Shape roundedHull(List<Point2D.Double> points, double round) {
        List<Point2D.Double> pts = new ArrayList<>(points);
        pts.sort((p, q) -> p.x != q.x ? Double.compare(p.x, q.x) : Double.compare(p.y, q.y));
        List<Point2D.Double> hull = new ArrayList<>();
        for (int pass = 0; pass < 2; pass++) {
            int start = hull.size();
            for (Point2D.Double p : pts) {
                while (hull.size() >= start + 2
                        && cross(hull.get(hull.size() - 2), hull.get(hull.size() - 1), p) <= 0) {
                    hull.remove(hull.size() - 1);
                }
                hull.add(p);
            }
            hull.remove(hull.size() - 1);
            Collections.reverse(pts);
        }
        Path2D.Double path = new Path2D.Double();
        int n = hull.size();
        for (int i = 0; i < n; i++) {
            Point2D.Double cur = hull.get(i);
            Point2D.Double in = toward(cur, hull.get((i + n - 1) % n), round);
            Point2D.Double out = toward(cur, hull.get((i + 1) % n), round);
            if (i == 0) {
                path.moveTo(in.x, in.y);
            } else {
                path.lineTo(in.x, in.y);
            }
            path.quadTo(cur.x, cur.y, out.x, out.y);
        }
        path.closePath();
        return path;
    }

    private static Point2D.Double toward(Point2D.Double from, Point2D.Double to, double distance) {
        double dx = to.x - from.x;
        double dy = to.y - from.y;
        double len = Math.max(1e-9, Math.hypot(dx, dy));
        double d = Math.min(distance, len / 2);
        return new Point2D.Double(from.x + dx / len * d, from.y + dy / len * d);
    }

    private static double cross(Point2D.Double o, Point2D.Double a, Point2D.Double b) {
        return (a.x - o.x) * (b.y - o.y) - (a.y - o.y) * (b.x - o.x);
    }

    private Colors colors() {
        return switch (type) {
            case BOOST -> new Colors(new Color(0xFFB347), new Color(0xF2661B), Color.WHITE, new Color(0xB8440C));
            case ULTRA_BOOST -> new Colors(new Color(0xB57BFF), new Color(0x6A22D2), Color.WHITE, new Color(0x4B1599));
            default -> new Colors(Color.WHITE, new Color(0xE3E8F2), new Color(0x1B2240), new Color(0xA9B2C8));
        };
    }

    private record Colors(Color face, Color faceLow, Color pip, Color edge) {
    }

    private static Color scale(Color c, double k) {
        return new Color(clamp(c.getRed() * k), clamp(c.getGreen() * k), clamp(c.getBlue() * k), c.getAlpha());
    }

    private static int clamp(double v) {
        return (int) Math.max(0, Math.min(255, Math.round(v)));
    }

    private static double dot(double[] a, double[] b) {
        return a[0] * b[0] + a[1] * b[1] + a[2] * b[2];
    }

    private static double[] normalize(double[] v) {
        double len = Math.sqrt(dot(v, v));
        return len < 1e-9 ? new double[] {0, 0, 1} : new double[] {v[0] / len, v[1] / len, v[2] / len};
    }

    /** A unit quaternion: a rotation in 3D. */
    record Quat(double w, double x, double y, double z) {
        static final Quat IDENTITY = new Quat(1, 0, 0, 0);

        static Quat axisAngle(double ax, double ay, double az, double angle) {
            double[] n = normalize(new double[] {ax, ay, az});
            double s = Math.sin(angle / 2);
            return new Quat(Math.cos(angle / 2), n[0] * s, n[1] * s, n[2] * s);
        }

        /** The rotation {@code o} followed by {@code this}. */
        Quat times(Quat o) {
            return new Quat(w * o.w - x * o.x - y * o.y - z * o.z,
                    w * o.x + x * o.w + y * o.z - z * o.y,
                    w * o.y - x * o.z + y * o.w + z * o.x,
                    w * o.z + x * o.y - y * o.x + z * o.w);
        }

        double[] rotate(double[] v) {
            // v' = v + w t + q x t, with t = 2 (q x v)
            double tx = 2 * (y * v[2] - z * v[1]);
            double ty = 2 * (z * v[0] - x * v[2]);
            double tz = 2 * (x * v[1] - y * v[0]);
            return new double[] {v[0] + w * tx + (y * tz - z * ty), v[1] + w * ty + (z * tx - x * tz),
                    v[2] + w * tz + (x * ty - y * tx)};
        }
    }
}
