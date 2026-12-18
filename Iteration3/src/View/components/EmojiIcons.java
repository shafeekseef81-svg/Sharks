package View.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.geom.Arc2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;

import Model.Emoji;

/**
 * The eight B11 emojis, drawn with Java2D (bonus B11). Java shows emoji characters without colour, or as
 * empty squares, on some systems; these drawings look the same on Windows, macOS and Linux.
 *
 * <p>Each emoji is drawn on a unit square that is scaled to the requested size, like {@link Icons#paint}.
 * Everything stays inside the square.
 *
 * <p>Owner: Shafeek Saif (B11).
 */
public final class EmojiIcons {

    private static final Color FACE = new Color(0xFFC83D);
    private static final Color INK = new Color(0x5A3A00);
    private static final Color TEAR = new Color(0x4AA3FF);
    private static final Color RED = new Color(0xE53950);
    private static final Color RED_DARK = new Color(0x9B1B30);
    private static final Color FIN = new Color(0x4A78C8);
    private static final Color FIN_DARK = new Color(0x253F73);
    private static final Color SEA = new Color(0x2A9DF4);

    private EmojiIcons() {
    }

    /**
     * Paints an emoji into the square (x, y, size, size).
     *
     * @param g    where to paint; it is not changed
     * @param e    the emoji
     * @param x    left edge of the square
     * @param y    top edge of the square
     * @param size side of the square
     */
    public static void paint(Graphics2D g, Emoji e, double x, double y, double size) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        g2.translate(x, y);
        g2.scale(size, size);
        switch (e) {
            case GRIN -> grin(g2);
            case WOW -> wow(g2);
            case LAUGH -> laugh(g2);
            case SAD -> sad(g2);
            case THUMBS_UP -> thumbsUp(g2);
            case PARTY -> party(g2);
            case SHARK -> shark(g2);
            case HEART -> heart(g2);
        }
        g2.dispose();
    }

    /**
     * @param e    the emoji
     * @param size the icon's width and height, in pixels
     * @return an icon that paints the emoji
     */
    public static Icon icon(Emoji e, int size) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                paint((Graphics2D) g, e, x, y, size);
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

    // ------------------------------------------------------------------ faces

    private static void face(Graphics2D g) {
        Shape head = new Ellipse2D.Double(0.06, 0.06, 0.88, 0.88);
        g.setColor(FACE);
        g.fill(head);
        g.setColor(INK);
        g.setStroke(stroke(0.045));
        g.draw(head);
    }

    private static void grin(Graphics2D g) {
        face(g);
        g.setColor(INK);
        g.fill(new Ellipse2D.Double(0.30, 0.28, 0.10, 0.16));
        g.fill(new Ellipse2D.Double(0.60, 0.28, 0.10, 0.16));
        // A wide smile that shows the teeth: a white half-moon in a dark frame, with a line under the top row.
        Shape mouth = new Arc2D.Double(0.22, 0.36, 0.56, 0.46, 180, 180, Arc2D.CHORD);
        g.setColor(Color.WHITE);
        g.fill(mouth);
        g.setColor(INK);
        g.setStroke(stroke(0.04));
        g.draw(mouth);
        g.draw(new Line2D.Double(0.27, 0.66, 0.73, 0.66));
    }

    private static void wow(Graphics2D g) {
        face(g);
        // Wide-open white eyes with small pupils, and a round mouth.
        for (double ex : new double[] {0.24, 0.56}) {
            Shape eye = new Ellipse2D.Double(ex, 0.22, 0.20, 0.22);
            g.setColor(Color.WHITE);
            g.fill(eye);
            g.setColor(INK);
            g.setStroke(stroke(0.03));
            g.draw(eye);
            g.fill(new Ellipse2D.Double(ex + 0.06, 0.29, 0.08, 0.09));
        }
        g.setColor(INK);
        g.fill(new Ellipse2D.Double(0.38, 0.54, 0.24, 0.28));
    }

    private static void laugh(Graphics2D g) {
        face(g);
        g.setColor(INK);
        g.setStroke(stroke(0.05));
        // Eyes squeezed shut: two upturned arcs.
        g.draw(new Arc2D.Double(0.24, 0.28, 0.18, 0.16, 20, 140, Arc2D.OPEN));
        g.draw(new Arc2D.Double(0.58, 0.28, 0.18, 0.16, 20, 140, Arc2D.OPEN));
        // A big open mouth, wider than the grin, dark inside.
        g.fill(new Arc2D.Double(0.20, 0.36, 0.60, 0.48, 180, 180, Arc2D.CHORD));
        // Tears of joy on both sides.
        g.setColor(TEAR);
        g.fill(tear(0.06, 0.40, 0.16, 0.24));
        g.fill(tear(0.78, 0.40, 0.16, 0.24));
    }

    private static void sad(Graphics2D g) {
        face(g);
        g.setColor(INK);
        g.setStroke(stroke(0.045));
        // Eyebrows slanting up towards the middle, eyes, and a frown.
        g.draw(new Line2D.Double(0.26, 0.26, 0.42, 0.20));
        g.draw(new Line2D.Double(0.58, 0.20, 0.74, 0.26));
        g.fill(new Ellipse2D.Double(0.30, 0.32, 0.10, 0.12));
        g.fill(new Ellipse2D.Double(0.60, 0.32, 0.10, 0.12));
        g.setStroke(stroke(0.06));
        g.draw(new Arc2D.Double(0.30, 0.62, 0.40, 0.26, 25, 130, Arc2D.OPEN));
        g.setColor(TEAR);
        g.fill(tear(0.62, 0.46, 0.14, 0.22));
    }

    /** A teardrop with its point at the top, in the box (x, y, w, h). */
    private static Shape tear(double x, double y, double w, double h) {
        Path2D.Double p = new Path2D.Double();
        p.moveTo(x + w / 2, y);
        p.curveTo(x + w, y + h * 0.55, x + w, y + h, x + w / 2, y + h);
        p.curveTo(x, y + h, x, y + h * 0.55, x + w / 2, y);
        p.closePath();
        return p;
    }

    // ------------------------------------------------------------------ the others

    private static void thumbsUp(Graphics2D g) {
        Shape thumb = new RoundRectangle2D.Double(0.36, 0.08, 0.20, 0.46, 0.18, 0.18);
        Shape fist = new RoundRectangle2D.Double(0.22, 0.40, 0.52, 0.48, 0.16, 0.16);
        Shape cuff = new RoundRectangle2D.Double(0.10, 0.44, 0.14, 0.42, 0.06, 0.06);
        g.setColor(FIN);
        g.fill(cuff);
        g.setColor(FACE);
        g.fill(thumb);
        g.fill(fist);
        g.setColor(INK);
        g.setStroke(stroke(0.04));
        g.draw(thumb);
        g.draw(fist);
        // The folded fingers.
        for (double fy : new double[] {0.52, 0.64, 0.76}) {
            g.draw(new Line2D.Double(0.50, fy, 0.70, fy));
        }
    }

    private static void party(Graphics2D g) {
        // A party popper: a striped cone from the bottom left, and confetti flying out to the top right.
        Path2D.Double cone = new Path2D.Double();
        cone.moveTo(0.06, 0.94);
        cone.lineTo(0.22, 0.28);
        cone.lineTo(0.72, 0.78);
        cone.closePath();
        g.setColor(new Color(0xF2661B));
        g.fill(cone);
        g.setColor(new Color(0xFFC83D));
        g.setStroke(stroke(0.07));
        g.draw(new Line2D.Double(0.15, 0.58, 0.45, 0.50));
        g.draw(new Line2D.Double(0.11, 0.77, 0.58, 0.64));
        g.setColor(INK);
        g.setStroke(stroke(0.035));
        g.draw(cone);
        Color[] colors = {new Color(0xE53950), new Color(0x2A9DF4), new Color(0x22B573), new Color(0xB57BFF)};
        double[][] bits = {{0.52, 0.08}, {0.76, 0.16}, {0.64, 0.32}, {0.82, 0.44}, {0.38, 0.12}, {0.84, 0.04}};
        for (int i = 0; i < bits.length; i++) {
            g.setColor(colors[i % colors.length]);
            g.fill(new Rectangle2D.Double(bits[i][0], bits[i][1], 0.12, 0.12));
        }
        g.setColor(new Color(0xE53950));
        g.setStroke(stroke(0.04));
        g.draw(new Arc2D.Double(0.44, 0.24, 0.30, 0.30, 200, 120, Arc2D.OPEN));
    }

    private static void shark(Graphics2D g) {
        // The team's mascot: a fin cutting through a wave.
        Path2D.Double fin = new Path2D.Double();
        fin.moveTo(0.18, 0.66);
        fin.curveTo(0.30, 0.42, 0.44, 0.18, 0.70, 0.08);
        fin.curveTo(0.62, 0.30, 0.66, 0.50, 0.80, 0.66);
        fin.closePath();
        g.setColor(FIN);
        g.fill(fin);
        g.setColor(FIN_DARK);
        g.setStroke(stroke(0.04));
        g.draw(fin);
        Path2D.Double sea = new Path2D.Double();
        sea.moveTo(0.04, 0.66);
        for (int i = 0; i < 4; i++) {
            double x0 = 0.04 + i * 0.23;
            sea.quadTo(x0 + 0.115, 0.56, x0 + 0.23, 0.66);
        }
        sea.lineTo(0.96, 0.92);
        sea.lineTo(0.04, 0.92);
        sea.closePath();
        g.setColor(SEA);
        g.fill(sea);
        g.setColor(Color.WHITE);
        g.setStroke(stroke(0.035));
        g.draw(new Line2D.Double(0.16, 0.78, 0.40, 0.78));
        g.draw(new Line2D.Double(0.56, 0.84, 0.84, 0.84));
    }

    private static void heart(Graphics2D g) {
        Path2D.Double h = new Path2D.Double();
        h.moveTo(0.50, 0.90);
        h.curveTo(0.20, 0.68, 0.06, 0.52, 0.06, 0.34);
        h.curveTo(0.06, 0.16, 0.22, 0.08, 0.34, 0.08);
        h.curveTo(0.42, 0.08, 0.48, 0.14, 0.50, 0.22);
        h.curveTo(0.52, 0.14, 0.58, 0.08, 0.66, 0.08);
        h.curveTo(0.78, 0.08, 0.94, 0.16, 0.94, 0.34);
        h.curveTo(0.94, 0.52, 0.80, 0.68, 0.50, 0.90);
        h.closePath();
        g.setColor(RED);
        g.fill(h);
        g.setColor(RED_DARK);
        g.setStroke(stroke(0.04));
        g.draw(h);
        g.setColor(new Color(255, 255, 255, 150));
        g.fill(new Ellipse2D.Double(0.20, 0.20, 0.16, 0.12));
    }

    private static BasicStroke stroke(double width) {
        return new BasicStroke((float) width, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND);
    }
}
