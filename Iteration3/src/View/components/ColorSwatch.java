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

    public PlayerColor playerColor() {
        return color;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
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
