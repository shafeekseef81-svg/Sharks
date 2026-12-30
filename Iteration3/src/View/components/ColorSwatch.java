package View.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

import javax.swing.JToggleButton;

import Model.PlayerColor;

/** Round colour choice for the setup screen. Disabled when another player already took the colour. */
public class ColorSwatch extends JToggleButton {

    private final PlayerColor color;

    public ColorSwatch(PlayerColor color) {
        this.color = color;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setToolTipText(color.label());
        getAccessibleContext().setAccessibleName(color.label());
        setPreferredSize(new Dimension(38, 38));
        setMinimumSize(new Dimension(38, 38));
    }

    /** Premium Ocean: draws the colour as a shark fin instead of a dot; the behaviour is the same. */
    public void useFinStyle() {
        fin = true;
    }

    private boolean fin;

    public PlayerColor playerColor() {
        return color;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        if (fin) {
            paintFin(g2);
            g2.dispose();
            return;
        }
        double s = Math.min(getWidth(), getHeight());
        double d = s - 10;
        double x = (getWidth() - d) / 2.0;
        double y = (getHeight() - d) / 2.0;
        Color fill = Theme.player(color);
        if (!isEnabled()) {
            fill = Theme.mix(fill, Color.WHITE, 0.65);
        }
        if (isSelected()) {
            g2.setColor(Theme.alpha(Theme.player(color), 70));
            g2.fill(new Ellipse2D.Double(x - 4, y - 4, d + 8, d + 8));
        }
        g2.setColor(fill);
        g2.fill(new Ellipse2D.Double(x, y, d, d));
        g2.setColor(isSelected() ? Theme.playerDark(color) : Theme.alpha(Theme.playerDark(color), 120));
        g2.setStroke(new BasicStroke(isSelected() ? 2.4f : 1.2f));
        g2.draw(new Ellipse2D.Double(x, y, d, d));
        if (isEnabled()) {
            Theme.paintMark(g2, color, x + d / 2, y + d / 2, d * 0.36);   // B9: the colour's shape
            if (isSelected()) {
                // B9 (review of #176): the chosen colour keeps its shape; a check badge says it is chosen.
                java.awt.geom.Point2D b = checkBadgeCentre(getWidth(), getHeight());
                double r = 6;
                g2.setColor(Theme.playerDark(color));
                g2.fill(new Ellipse2D.Double(b.getX() - r, b.getY() - r, 2 * r, 2 * r));
                g2.setColor(Color.WHITE);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(new Ellipse2D.Double(b.getX() - r, b.getY() - r, 2 * r, 2 * r));
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Double(b.getX() - 3, b.getY(), b.getX() - 0.8, b.getY() + 2.3));
                g2.draw(new Line2D.Double(b.getX() - 0.8, b.getY() + 2.3, b.getX() + 3.2, b.getY() - 2.2));
            }
        } else {
            g2.setColor(new Color(0x7A8199));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(x + d * 0.28, y + d * 0.28, x + d * 0.72, y + d * 0.72));
        }
        if (isFocusOwner()) {
            Theme.paintFocusRing(g2, focusRing(getWidth(), getHeight()));
        }
        g2.dispose();
    }

    /**
     * A tile with a fin in the colour and the colour's shape (B9) under it. Chosen: a gold frame and a check.
     * Taken by another player: the fin fades into the water and is crossed out.
     */
    private void paintFin(Graphics2D g2) {
        double w = getWidth();
        double h = getHeight();
        java.awt.geom.RoundRectangle2D tile = new java.awt.geom.RoundRectangle2D.Double(1.5, 1.5, w - 3, h - 3, 9, 9);
        g2.setColor(isSelected() ? Theme.alpha(Theme.player(color), 80) : new Color(255, 255, 255, 14));
        g2.fill(tile);
        g2.setColor(isSelected() ? Theme.SHARK_YELLOW : new Color(255, 255, 255, 55));
        g2.setStroke(new BasicStroke(isSelected() ? 2f : 1f));
        g2.draw(tile);
        java.awt.geom.Path2D.Double shape = new java.awt.geom.Path2D.Double();
        shape.moveTo(w * 0.14, h * 0.66);
        shape.curveTo(w * 0.40, h * 0.54, w * 0.52, h * 0.22, w * 0.82, h * 0.12);
        shape.curveTo(w * 0.70, h * 0.32, w * 0.70, h * 0.50, w * 0.78, h * 0.66);
        shape.closePath();
        Color main = Theme.player(color);
        if (!isEnabled()) {
            main = Theme.mix(main, Theme.NAVY, 0.68);
        }
        g2.setPaint(new java.awt.GradientPaint(0, (float) (h * 0.12), Theme.mix(main, Color.WHITE, 0.3), 0,
                (float) (h * 0.66), main));
        g2.fill(shape);
        if (isEnabled()) {
            Theme.paintMark(g2, color, w * 0.5, h * 0.81, Math.min(w, h) * 0.22);
            if (isSelected()) {
                g2.setColor(Theme.SHARK_YELLOW);
                g2.fill(new Ellipse2D.Double(w - 12, 0, 12, 12));
                g2.setColor(Theme.NAVY);
                g2.setStroke(new BasicStroke(1.7f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.draw(new Line2D.Double(w - 9, 6, w - 6.8, 8.3));
                g2.draw(new Line2D.Double(w - 6.8, 8.3, w - 3, 3.8));
            }
        } else {
            g2.setColor(new Color(255, 255, 255, 120));
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(new Line2D.Double(w * 0.3, h * 0.72, w * 0.7, h * 0.9));
        }
        if (isFocusOwner()) {
            Theme.paintFocusRing(g2, new java.awt.geom.RoundRectangle2D.Double(3.5, 3.5, w - 7, h - 7, 8, 8));
        }
    }

    /** The focus ring of a swatch of this size. */
    static Ellipse2D focusRing(int width, int height) {
        double d = Math.min(width, height) - 10;
        double x = (width - d) / 2.0;
        double y = (height - d) / 2.0;
        return new Ellipse2D.Double(x - 2.5, y - 2.5, d + 5, d + 5);
    }

    /** Centre of the check badge that marks a chosen colour. */
    static java.awt.geom.Point2D checkBadgeCentre(int width, int height) {
        double d = Math.min(width, height) - 10;
        return new java.awt.geom.Point2D.Double((width - d) / 2.0 + d - 1.5, (height - d) / 2.0 + d - 1.5);
    }
}
