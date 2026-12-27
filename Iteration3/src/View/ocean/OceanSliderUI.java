package View.ocean;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.JSlider;
import javax.swing.plaf.basic.BasicSliderUI;

import View.components.Theme;

/** A horizontal slider in the ocean colours: a gold filled track, a round thumb and the common focus ring. */
public final class OceanSliderUI extends BasicSliderUI {

    private static final int THUMB = 18;

    public OceanSliderUI(JSlider slider) {
        super(slider);
    }

    @Override
    protected Dimension getThumbSize() {
        return new Dimension(THUMB, THUMB);
    }

    @Override
    public void paintTrack(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        double y = trackRect.getCenterY() - 3;
        g2.setColor(new Color(170, 210, 240, 60));
        g2.fill(new RoundRectangle2D.Double(trackRect.x, y, trackRect.width, 6, 6, 6));
        g2.setColor(OceanStyle.GOLD);
        g2.fill(new RoundRectangle2D.Double(trackRect.x, y, thumbRect.getCenterX() - trackRect.x, 6, 6, 6));
        g2.dispose();
    }

    @Override
    public void paintThumb(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        Ellipse2D thumb = new Ellipse2D.Double(thumbRect.x + 2, thumbRect.y + 2, THUMB - 4, THUMB - 4);
        g2.setColor(Color.WHITE);
        g2.fill(thumb);
        g2.setColor(OceanStyle.GOLD);
        g2.setStroke(new BasicStroke(2f));
        g2.draw(thumb);
        g2.dispose();
    }

    @Override
    public void paintFocus(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        Theme.paintFocusRing(g2, new RoundRectangle2D.Double(2, 2, slider.getWidth() - 4, slider.getHeight() - 4,
                10, 10));
        g2.dispose();
    }
}
