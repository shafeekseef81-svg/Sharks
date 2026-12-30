package View.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;

/**
 * The ocean crest along the top of an in-game card: a band of water in the card's accent colour with a gold
 * wave. It stays inside the card's top padding, so it never touches the text.
 */
public final class CardCrest {

    private CardCrest() {
    }

    /**
     * @param card   size of the whole component
     * @param inset  width of the shadow margin beside the card, in pixels
     * @param accent the card's colour: the question's level, the surprise colour or the verdict
     */
    public static void paint(Graphics g0, java.awt.Dimension card, int inset, Color accent) {
        Graphics2D g = (Graphics2D) g0.create();
        Theme.antialias(g);
        double width = card.width - 2.0 * inset;
        g.clip(new RoundRectangle2D.Double(inset, 0, width, card.height - 2.0 * inset, 18, 18));
        g.setPaint(new GradientPaint(inset, 0, Theme.mix(accent, Theme.NAVY, 0.35), (float) (inset + width), 0,
                accent));
        g.fillRect(inset, 0, (int) Math.ceil(width), 13);
        Path2D wave = new Path2D.Double();
        wave.moveTo(inset, 13);
        for (double x = inset; x < inset + width; x += 40) {
            wave.curveTo(x + 10, 8, x + 30, 18, x + 40, 13);
        }
        g.setColor(new Color(0xE9C469));
        g.setStroke(new BasicStroke(2.2f));
        g.draw(wave);
        g.dispose();
    }
}
