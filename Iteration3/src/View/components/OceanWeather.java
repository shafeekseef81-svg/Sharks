package View.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RadialGradientPaint;
import java.awt.Shape;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;
import java.awt.geom.Path2D;
import java.awt.geom.Rectangle2D;
import java.util.Random;

import Model.Difficulty;

/**
 * The atmosphere of each level: a sunny lagoon (Easy), a golden sunset (Medium) and a night storm (Hard).
 * Decoration only. The still part is painted into the screen's backdrop; the moving part is kept to the water of
 * the homes, so no tile is ever covered.
 */
public final class OceanWeather {

    /**
     * Time between two flashes of lightning; far slower than anything that could be called flashing, and slow
     * enough that the thunder after each one does not become a constant noise.
     */
    static final int LIGHTNING_EVERY = 24_000;
    private static final int LIGHTNING_MILLIS = 600;

    private OceanWeather() {
    }

    /** The light over the sea of the level, over a panel of the given size. */
    public static void paintSky(Graphics2D g, Difficulty level, int width, int height) {
        Random random = new Random(level.ordinal() + 11);
        float w = width;
        float h = height;
        switch (level) {
            case EASY -> {
                g.setPaint(new GradientPaint(0, 0, new Color(20, 150, 170, 70), 0, h, new Color(3, 52, 84, 150)));
                g.fillRect(0, 0, width, height);
                g.setPaint(new RadialGradientPaint(w * 0.18f, -h * 0.05f, w * 0.75f, new float[] {0f, 0.35f, 1f},
                        new Color[] {new Color(255, 244, 190, 170), new Color(255, 232, 160, 55),
                                new Color(255, 232, 160, 0)}));
                g.fillRect(0, 0, width, height);
                for (int i = 0; i < 5; i++) {
                    Path2D ray = new Path2D.Double();
                    double foot = w * (0.05 + i * 0.22);
                    ray.moveTo(w * 0.14, 0);
                    ray.lineTo(w * 0.17, 0);
                    ray.lineTo(foot + w * 0.09, h);
                    ray.lineTo(foot, h);
                    ray.closePath();
                    g.setPaint(new GradientPaint(0, 0, new Color(255, 250, 215, 34), 0, h,
                            new Color(255, 250, 215, 0)));
                    g.fill(ray);
                }
            }
            case MEDIUM -> {
                g.setPaint(new LinearGradientPaint(0, 0, 0, Math.max(1, h), new float[] {0f, 0.32f, 0.62f, 1f},
                        new Color[] {new Color(255, 128, 52, 150), new Color(168, 62, 82, 145),
                                new Color(48, 24, 72, 190), new Color(6, 12, 36, 215)}));
                g.fillRect(0, 0, width, height);
                g.setPaint(new RadialGradientPaint(w * 0.85f, h * 0.06f, w * 0.5f, new float[] {0f, 0.12f, 1f},
                        new Color[] {new Color(255, 226, 150, 210), new Color(255, 168, 70, 90),
                                new Color(255, 140, 60, 0)}));
                g.fillRect(0, 0, width, height);
                for (int i = 0; i < 150; i++) {
                    double depth = random.nextDouble();
                    double y = h * (0.12 + 0.88 * depth);
                    double x = w * 0.85 + (random.nextDouble() - 0.5) * w * (0.2 + depth * 0.9);
                    double length = 6 + depth * 26 * random.nextDouble();
                    g.setColor(new Color(255, 196, 96, (int) (95 * (1 - depth * 0.6))));
                    g.fill(new Ellipse2D.Double(x - length / 2, y, length, 1.6));
                }
            }
            case HARD -> {
                g.setPaint(new GradientPaint(0, 0, new Color(20, 30, 50, 205), 0, h, new Color(2, 8, 20, 190)));
                g.fillRect(0, 0, width, height);
                for (int i = 0; i < 26; i++) {
                    float r = w * (0.08f + random.nextFloat() * 0.14f);
                    float x = random.nextFloat() * w;
                    float y = random.nextFloat() * h * 0.3f - h * 0.05f;
                    g.setPaint(new RadialGradientPaint(x, y, r, new float[] {0f, 1f},
                            new Color[] {new Color(96, 110, 138, 62), new Color(96, 110, 138, 0)}));
                    g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r));
                }
                g.setStroke(new BasicStroke(1.1f));
                for (int i = 0; i < 260; i++) {
                    double x = random.nextDouble() * w * 1.15;
                    double y = random.nextDouble() * h;
                    double length = 10 + random.nextDouble() * 20;
                    g.setColor(new Color(185, 208, 240, 26 + random.nextInt(40)));
                    g.draw(new Line2D.Double(x, y, x - length * 0.32, y + length));
                }
            }
        }
    }

    /**
     * One moment of the water inside {@code water}: sun sparkles, gold glints, or rain with a rare flash of
     * lightning.
     *
     * @param millis any steadily growing time
     */
    /** @return the number of the flash showing at {@code millis}, or -1 when there is none */
    static long flashAt(Difficulty level, long millis) {
        return level == Difficulty.HARD && millis % LIGHTNING_EVERY < LIGHTNING_MILLIS
                ? millis / LIGHTNING_EVERY : -1;
    }

    static void paintLive(Graphics2D g, Difficulty level, Shape water, double cell, long millis) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.clip(water);
        Rectangle2D area = water.getBounds2D();
        Random random = new Random(29);
        int count = level == Difficulty.HARD ? 70 : 34;
        for (int i = 0; i < count; i++) {
            double x = area.getX() + random.nextDouble() * area.getWidth();
            double y = area.getY() + random.nextDouble() * area.getHeight();
            double beat = (millis / (level == Difficulty.HARD ? 620.0 : 1900.0) + random.nextDouble()) % 1;
            double glow = Math.sin(beat * Math.PI);
            if (!water.contains(x, y)) {
                continue;
            }
            switch (level) {
                case EASY -> {
                    double r = cell * 0.2 * glow;
                    g2.setColor(new Color(255, 252, 225, (int) (200 * glow)));
                    g2.setStroke(new BasicStroke(1.2f));
                    g2.draw(new Line2D.Double(x - r, y, x + r, y));
                    g2.draw(new Line2D.Double(x, y - r, x, y + r));
                }
                case MEDIUM -> {
                    double r = cell * (0.16 + 0.3 * glow);
                    g2.setColor(new Color(255, 200, 100, (int) (165 * glow)));
                    g2.fill(new Ellipse2D.Double(x - r, y, 2 * r, Math.max(1.4, cell * 0.07)));
                }
                case HARD -> {
                    g2.setStroke(new BasicStroke(1f));
                    g2.setColor(new Color(200, 220, 250, (int) (130 * (1 - beat))));
                    if (i % 3 == 0) {
                        double r = cell * 0.34 * beat;          // a drop landing
                        g2.draw(new Ellipse2D.Double(x - r, y - r * 0.5, 2 * r, r));
                    } else {
                        double fall = cell * 1.4 * beat;
                        g2.draw(new Line2D.Double(x - fall * 0.3, y + fall, x - fall * 0.3 - cell * 0.12,
                                y + fall + cell * 0.4));
                    }
                }
            }
        }
        long since = millis % LIGHTNING_EVERY;
        if (level == Difficulty.HARD && since < LIGHTNING_MILLIS) {
            double fade = 1 - since / (double) LIGHTNING_MILLIS;
            g2.setColor(new Color(214, 228, 255, (int) (80 * fade * fade)));
            g2.fill(area);
        }
        g2.dispose();
    }
}
