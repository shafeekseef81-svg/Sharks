package View.ocean;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JPanel;

import View.components.Theme;

/** A dark glass panel with a fine light edge; it can show a veiled picture or carry the gold edge of a dialog. */
public class GlassPanel extends JPanel {

    private static final int RADIUS = 14;
    private final boolean dialog;
    private OceanArtwork.Art picture;
    private Color accent;

    /** @param dialog true for a card over a dimmed screen: nearly solid, with a gold top edge */
    public GlassPanel(LayoutManager layout, boolean dialog) {
        super(layout);
        this.dialog = dialog;
        setOpaque(false);
    }

    public final void setPadding(int top, int left, int bottom, int right) {
        setBorder(BorderFactory.createEmptyBorder(top, left, bottom, right));
    }

    /** Shows {@code art} inside the panel, veiled so that white text on its left stays readable. */
    public final void setPicture(OceanArtwork.Art art) {
        picture = art;
    }

    /** A coloured bar along the left edge, for example the colour of a level. */
    public final void setAccent(Color color) {
        accent = color;
    }

    @Override
    protected void paintComponent(Graphics g) {
        paintGlass(g, this, dialog, picture, accent);
    }

    /** Paints the glass over the whole of {@code c}. */
    public static void paintGlass(Graphics g, JComponent c, boolean dialog, OceanArtwork.Art picture, Color accent) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = c.getWidth();
        int h = c.getHeight();
        RoundRectangle2D shape = new RoundRectangle2D.Double(0.5, 0.5, w - 1, h - 1, RADIUS, RADIUS);
        BufferedImage image = picture == null ? null : OceanArtwork.get(picture);
        int alpha = dialog ? 248 : 206;
        g2.setPaint(new GradientPaint(0, 0, new Color(12, 36, 68, alpha), 0, h, new Color(4, 15, 36, alpha)));
        g2.fill(shape);
        if (image != null) {
            Graphics2D inside = (Graphics2D) g2.create();
            inside.clip(shape);
            OceanStyle.cover(inside, image, w, h, 1, 0.12);
            inside.setPaint(new GradientPaint(0, 0, new Color(3, 13, 32, 236), w, 0, new Color(3, 13, 32, 150)));
            inside.fillRect(0, 0, w, h);
            inside.dispose();
        }
        if (accent != null || dialog) {
            Graphics2D edge = (Graphics2D) g2.create();
            edge.clip(shape);
            if (dialog) {
                edge.setPaint(new GradientPaint(0, 0, OceanStyle.GOLD, w * 0.7f, 0, Theme.alpha(OceanStyle.GOLD, 0)));
                edge.fillRect(0, 0, w, 3);
            } else {
                edge.setColor(accent);
                edge.fillRect(0, 0, 4, h);
            }
            edge.dispose();
        }
        g2.setStroke(new BasicStroke(1f));
        g2.setPaint(new GradientPaint(0, 0, new Color(190, 225, 250, 105), 0, h, new Color(150, 195, 230, 42)));
        g2.draw(shape);
        g2.dispose();
    }
}
