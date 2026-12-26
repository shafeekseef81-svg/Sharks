package View.ocean;

import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.RadialGradientPaint;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;

import javax.swing.JPanel;

import View.components.Theme;

/**
 * The background of a secondary screen: the realistic underwater picture under a navy veil that keeps the text
 * readable. The scaled picture is kept until the size changes, so repaints are cheap. If the picture is not
 * available, light rays in deep water are drawn instead.
 */
public class OceanBackdrop extends JPanel {

    /** What the background shows. */
    public enum Scene {
        /** Deep water with light rays, evenly veiled: for tables and long texts. */
        DEEP,
        /** The great white of the main menu on the right, plain navy on the left. */
        SHARK
    }

    private final Scene scene;
    private BufferedImage scaled;

    public OceanBackdrop(LayoutManager layout, Scene scene) {
        super(layout);
        this.scene = scene;
        setOpaque(true);
        setBackground(OceanStyle.ABYSS);
    }

    @Override
    protected void paintComponent(Graphics g) {
        int w = getWidth();
        int h = getHeight();
        if (w <= 0 || h <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        // Drawn at the screen's real resolution, so the picture stays sharp with Windows display scaling.
        double scale = Math.max(1, Math.min(3, g2.getTransform().getScaleX()));
        int pw = (int) Math.ceil(w * scale);
        int ph = (int) Math.ceil(h * scale);
        if (scaled == null || scaled.getWidth() != pw || scaled.getHeight() != ph) {
            scaled = render(pw, ph);
        }
        g2.drawImage(scaled, 0, 0, w, h, null);
        g2.dispose();
    }

    private BufferedImage render(int w, int h) {
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        Theme.antialias(g);
        BufferedImage art = OceanArtwork.get(scene == Scene.SHARK ? OceanArtwork.Art.SHARK : OceanArtwork.Art.DEEP);
        if (art != null) {
            OceanStyle.cover(g, art, w, h, scene == Scene.SHARK ? 1 : 0.5, 0);
        } else {
            drawWater(g, w, h);
        }
        if (scene == Scene.SHARK) {
            g.setPaint(new GradientPaint(w * 0.2f, 0, Theme.alpha(OceanStyle.ABYSS, 170), w * 0.62f, 0,
                    Theme.alpha(OceanStyle.ABYSS, 0)));
            g.fillRect(0, 0, w, h);
            g.setPaint(new GradientPaint(0, 0, Theme.alpha(OceanStyle.ABYSS, 190), 0, h * 0.2f,
                    Theme.alpha(OceanStyle.ABYSS, 0)));
            g.fillRect(0, 0, w, h);
        } else {
            g.setColor(Theme.alpha(new Color(0x03112B), 120));
            g.fillRect(0, 0, w, h);
            g.setPaint(new GradientPaint(0, 0, Theme.alpha(OceanStyle.ABYSS, 200), w * 0.6f, 0,
                    Theme.alpha(OceanStyle.ABYSS, 30)));
            g.fillRect(0, 0, w, h);
        }
        g.dispose();
        return out;
    }

    private static void drawWater(Graphics2D g, int w, int h) {
        g.setPaint(new GradientPaint(0, 0, new Color(0x0F5C78), 0, h * 0.8f, OceanStyle.ABYSS));
        g.fillRect(0, 0, w, h);
        for (int i = 0; i < 9; i++) {
            double top = w * (0.3 + i * 0.05);
            double foot = w * (-0.15 + i * 0.16);
            Path2D ray = new Path2D.Double();
            ray.moveTo(top, 0);
            ray.lineTo(top + w * 0.025, 0);
            ray.lineTo(foot + w * 0.1, h);
            ray.lineTo(foot, h);
            ray.closePath();
            g.setPaint(new GradientPaint(0, 0, new Color(150, 225, 240, i % 2 == 0 ? 44 : 26), 0, h * 0.85f,
                    new Color(150, 225, 240, 0)));
            g.fill(ray);
        }
        g.setPaint(new RadialGradientPaint(w / 2f, 0, Math.max(w, h) * 0.45f, new float[] {0f, 1f},
                new Color[] {new Color(170, 235, 245, 90), new Color(170, 235, 245, 0)}));
        g.fillRect(0, 0, w, h);
    }
}
