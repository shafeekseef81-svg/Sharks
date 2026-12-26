package View.components;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.font.TextAttribute;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

import Model.PlayerColor;

/** The SHARKS identity: the fin, the wordmark and the shark that goes with each player colour. */
public final class Brand {

    private Brand() {
    }

    /** @return the shark of a colour, as used in the image names */
    public static String shark(PlayerColor color) {
        return switch (color) {
            case RED -> "hammerhead";
            case GREEN -> "whale";
            case YELLOW -> "tiger";
            case BLUE -> "white";
        };
    }

    /** @return the shark of a colour, as written for players */
    public static String sharkName(PlayerColor color) {
        return switch (color) {
            case RED -> "Hammerhead";
            case GREEN -> "Whale shark";
            case YELLOW -> "Tiger shark";
            case BLUE -> "Great white";
        };
    }

    /** Where the head is in each portrait: centre x, centre y and side, as shares of the picture. */
    private static final double[][] HEAD = {{0.57, 0.37, 0.74}, {0.66, 0.44, 0.66}, {0.68, 0.42, 0.62},
            {0.70, 0.36, 0.62}};
    private static final int HEAD_SIZE = 256;
    private static final Map<PlayerColor, BufferedImage> HEADS = new EnumMap<>(PlayerColor.class);

    /**
     * The shark's head in a round frame: the shark of {@code color}, a metallic ring in that colour and the
     * colour's own shape (B9), so the player is never told apart by colour alone.
     */
    public static void paintMedallion(Graphics2D g, PlayerColor color, double cx, double cy, double radius) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        g2.setColor(new Color(0, 0, 0, 90));
        g2.fill(new Ellipse2D.Double(cx - radius - 1, cy - radius + 3, 2 * radius + 2, 2 * radius + 2));
        BufferedImage head = head(color);
        if (head != null) {
            g2.drawImage(head, (int) Math.round(cx - radius), (int) Math.round(cy - radius),
                    (int) Math.round(2 * radius), (int) Math.round(2 * radius), null);
        } else {
            g2.setColor(Theme.playerDark(color));
            g2.fill(new Ellipse2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius));
        }
        float ring = (float) Math.max(2.5, radius * 0.085);
        Color main = Theme.player(color);
        g2.setPaint(new LinearGradientPaint((float) (cx - radius), (float) (cy - radius), (float) (cx + radius),
                (float) (cy + radius), new float[] {0f, 0.35f, 0.65f, 1f}, new Color[] {
                        Theme.mix(main, Color.WHITE, 0.65), main, Theme.playerDark(color),
                        Theme.mix(main, Color.WHITE, 0.35)}));
        g2.setStroke(new BasicStroke(ring));
        g2.draw(new Ellipse2D.Double(cx - radius, cy - radius, 2 * radius, 2 * radius));
        double badge = Math.max(8, radius * 0.24);
        double bx = cx + radius * 0.71;
        double by = cy + radius * 0.71;
        g2.setColor(Theme.playerDark(color));
        g2.fill(new Ellipse2D.Double(bx - badge, by - badge, 2 * badge, 2 * badge));
        Theme.paintMark(g2, color, bx, by, badge * 1.1);
        g2.dispose();
    }

    private static synchronized BufferedImage head(PlayerColor color) {
        BufferedImage cached = HEADS.get(color);
        if (cached != null) {
            return cached;
        }
        BufferedImage source = Assets.image("portrait-" + shark(color));
        if (source == null) {
            return null;
        }
        double[] h = HEAD[color.ordinal()];
        int side = (int) (source.getWidth() * h[2]);
        int x = Math.max(0, Math.min(source.getWidth() - side, (int) (source.getWidth() * h[0] - side / 2.0)));
        int y = Math.max(0, Math.min(source.getHeight() - side, (int) (source.getHeight() * h[1] - side / 2.0)));
        BufferedImage round = new BufferedImage(HEAD_SIZE, HEAD_SIZE, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = round.createGraphics();
        Theme.antialias(g);
        g.fill(new Ellipse2D.Double(0, 0, HEAD_SIZE, HEAD_SIZE));
        g.setComposite(java.awt.AlphaComposite.SrcIn);
        g.drawImage(source, 0, 0, HEAD_SIZE, HEAD_SIZE, x, y, x + side, y + side, null);
        g.dispose();
        HEADS.put(color, round);
        return round;
    }

    /**
     * Paints the logo (fin over the sea, SHARKS, and a spaced line under it) inside {@code width} x
     * {@code height} with its top left corner at the origin of {@code g}. It scales with the height.
     */
    public static void paintLogo(Graphics2D g, int width, int height, String line) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        double k = height / 150.0;
        g2.scale(k, k);
        Path2D.Double fin = new Path2D.Double();
        fin.moveTo(98, 40);
        fin.curveTo(128, 34, 160, 8, 214, 2);
        fin.curveTo(196, 14, 194, 28, 198, 40);
        fin.closePath();
        g2.setPaint(new java.awt.GradientPaint(120, 0, Color.WHITE, 190, 42, new Color(0x7F93A8)));
        g2.fill(fin);
        g2.setColor(Color.WHITE);
        g2.setStroke(new java.awt.BasicStroke(3f, java.awt.BasicStroke.CAP_ROUND, java.awt.BasicStroke.JOIN_ROUND));
        Path2D.Double wave = new Path2D.Double();
        wave.moveTo(48, 46);
        wave.curveTo(100, 30, 160, 50, 250, 44);
        g2.draw(wave);

        g2.setFont(Theme.brand(82f));
        FontMetrics fm = g2.getFontMetrics();
        int room = (int) (width / k) - 8;
        double squeeze = Math.min(1, room / (double) fm.stringWidth("SHARKS"));
        Graphics2D word = (Graphics2D) g2.create();
        word.scale(squeeze, 1);
        word.setColor(new Color(0, 0, 0, 110));
        word.drawString("SHARKS", 3, 119);
        word.setColor(Color.WHITE);
        word.drawString("SHARKS", 0, 115);
        word.dispose();

        g2.setFont(Theme.brand(17f).deriveFont(Map.of(TextAttribute.TRACKING, 0.42f)));
        g2.setColor(Theme.SHARK_YELLOW);
        g2.drawString(line, 6, 142);
        g2.dispose();
    }
}
