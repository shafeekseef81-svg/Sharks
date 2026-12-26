package View.ocean;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;

import View.components.Icons;
import View.components.Theme;

/**
 * One line of feedback on a tinted strip. Success, warning and problem differ by icon as well as by colour
 * (WCAG 1.4.1). A blank notice paints nothing but keeps its height, so the screen does not jump.
 */
public class OceanNotice extends JLabel {

    /** What the notice says. */
    public enum Kind {
        OK(OceanStyle.OK, Icons.Type.CHECK),
        WARNING(OceanStyle.GOLD, Icons.Type.WARNING),
        PROBLEM(OceanStyle.PROBLEM, Icons.Type.WARNING);

        private final Color color;
        private final Icons.Type icon;

        Kind(Color color, Icons.Type icon) {
            this.color = color;
            this.icon = icon;
        }
    }

    public OceanNotice(Kind kind, float size) {
        super(" ");
        setFont(Theme.font(Font.BOLD, size));
        setIconTextGap(9);
        setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        setKind(kind);
    }

    public final void setKind(Kind kind) {
        setForeground(kind.color);
        setIcon(Icons.get(kind.icon, 16, kind.color));
    }

    @Override
    public void paint(Graphics g) {
        if (getText() != null && !getText().isBlank()) {
            super.paint(g);
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        g2.setColor(new Color(3, 13, 32, 190));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.setColor(Theme.alpha(getForeground(), 36));
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);
        g2.setColor(Theme.alpha(getForeground(), 120));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);
        g2.dispose();
        super.paintComponent(g);
    }
}
