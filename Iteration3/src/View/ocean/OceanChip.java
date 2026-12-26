package View.ocean;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import Model.Difficulty;
import View.components.Theme;
import View.components.ToggleChip;

/** TEMPORARY ADAPTER over {@link ToggleChip}: gold when selected, with a dot in the colour of its level. */
public class OceanChip extends ToggleChip {

    private static final int DOT = 9;
    private static final int GAP = 8;
    private final Difficulty level;

    /** @param level the level the chip stands for, or null for a chip without a dot */
    public OceanChip(String text, Difficulty level) {
        super(text, true);
        this.level = level;
        OceanButton.pressOnEnter(this);
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(d.width + (level == null ? 0 : DOT + GAP), d.height);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        int h = getHeight();
        boolean hover = getModel().isRollover();
        RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, w - 2, h - 2, h - 2, h - 2);
        if (isSelected()) {
            g2.setPaint(OceanStyle.gold(h, hover));
            g2.fill(shape);
        } else {
            g2.setColor(hover ? new Color(38, 78, 118, 225) : new Color(10, 32, 62, 205));
            g2.fill(shape);
            g2.setColor(hover ? OceanStyle.GOLD : new Color(170, 210, 240, 120));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(shape);
        }
        if (isFocusOwner()) {
            Theme.paintFocusRing(g2, new RoundRectangle2D.Double(3.5, 3.5, w - 7, h - 7, h - 7, h - 7));
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        int dot = level == null ? 0 : DOT + GAP;
        float x = (w - dot - fm.stringWidth(getText())) / 2f;
        if (level != null) {
            Ellipse2D mark = new Ellipse2D.Double(x, (h - DOT) / 2.0, DOT, DOT);
            g2.setColor(isSelected() ? Theme.mix(Theme.level(level), Color.BLACK, 0.25) : OceanStyle.level(level));
            g2.fill(mark);
            if (isSelected()) {
                g2.setColor(OceanStyle.NAVY);
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(mark);
            }
        }
        g2.setColor(isSelected() ? OceanStyle.NAVY : Color.WHITE);
        g2.drawString(getText(), x + dot, (h + fm.getAscent() - fm.getDescent()) / 2f);
        g2.dispose();
    }
}
