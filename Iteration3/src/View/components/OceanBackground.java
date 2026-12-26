package View.components;

import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.LayoutManager;
import java.awt.image.BufferedImage;

/** A screen background with an ocean picture; without the picture it is the plain {@link GradientBackground}. */
public class OceanBackground extends GradientBackground {

    private final Picture picture = new Picture();
    /** The picture with its veil at screen resolution; animations repaint this area many times a second. */
    private BufferedImage backdrop;
    private String backdropImage;
    private String image;
    private double focusX = 0.5;
    private double focusY = 0.5;

    public OceanBackground(String image, LayoutManager layout) {
        super(layout);
        this.image = image;
        setBackground(Theme.NAVY);
    }

    public void setImage(String image) {
        this.image = image;
        repaint();
    }

    public void setFocus(double x, double y) {
        focusX = x;
        focusY = y;
    }

    /** @return the picture this screen shows */
    public String image() {
        return image;
    }

    @Override
    protected void paintComponent(Graphics g) {
        int width = getWidth();
        int height = getHeight();
        if (image == null || Assets.image(image) == null || width <= 0 || height <= 0) {
            super.paintComponent(g);
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        double device = Math.max(1, Math.abs(g2.getTransform().getScaleX()));
        int w = (int) Math.round(width * device);
        int h = (int) Math.round(height * device);
        if (backdrop == null || backdrop.getWidth() != w || backdrop.getHeight() != h
                || !image.equals(backdropImage)) {
            backdrop = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            backdropImage = image;
            Graphics2D into = backdrop.createGraphics();
            into.scale(device, device);
            picture.paint(into, image, width, height, focusX, focusY);
            Theme.antialias(into);
            paintShade(into, width, height);
            into.dispose();
        }
        OceanBoard.blit(g2, backdrop, 0, 0);
        g2.dispose();
    }

    /** Darkens the parts of the picture that carry text; by default the whole picture, lightly. */
    protected void paintShade(Graphics2D g, int width, int height) {
        g.setColor(Theme.alpha(Theme.NAVY, 60));
        g.fillRect(0, 0, width, height);
    }

    /** A navy veil that is {@code from} opaque at {@code x0} and {@code to} opaque at {@code x1}. */
    protected static void fade(Graphics2D g, int height, int x0, int from, int x1, int to) {
        g.setPaint(new GradientPaint(x0, 0, Theme.alpha(Theme.NAVY, from), x1, 0, Theme.alpha(Theme.NAVY, to)));
        g.fill(new java.awt.Rectangle(Math.min(x0, x1), 0, Math.abs(x1 - x0), height));
    }

}
