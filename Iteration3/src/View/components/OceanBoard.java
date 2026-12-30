package View.components;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Composite;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.LinearGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.geom.AffineTransform;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Rectangle2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.function.Consumer;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import Model.Difficulty;
import Model.PlayerColor;

/**
 * The Premium Ocean drawing of the board: the sea of the level, stone tiles, a yacht for each home and a shark
 * for each piece. {@link BoardComponent} keeps the geometry and every rule-related mark; this class only paints.
 * Start the game with {@code -Dsharks.skin=classic} to get the earlier drawing back.
 */
final class OceanBoard {

    private static final Color STONE_LIGHT = new Color(0xF4EFE4);
    private static final Color STONE_DARK = new Color(0xD3CBB9);
    /** The thin gap between tiles lets the sea show. */
    private static final Color GROUT = new Color(8, 30, 52, 110);
    private static final Map<String, BufferedImage> SPRITES = new ConcurrentHashMap<>();

    private OceanBoard() {
    }

    /** @return whether the ocean drawing is used: not switched off, and its pictures are in the build */
    static boolean active() {
        return !"classic".equals(System.getProperty("sharks.skin")) && Assets.image("yacht") != null
                && Assets.image("top-white") != null;
    }

    /** The water the tiles lie on, filling {@code shape}. */
    static void paintSea(Graphics2D g, Difficulty level, Rectangle2D area, Shape shape) {
        BufferedImage sea = Assets.image("sea-" + level.name().toLowerCase());
        Graphics2D g2 = (Graphics2D) g.create();
        g2.clip(shape);
        if (sea != null) {
            int side = Math.min(sea.getWidth(), sea.getHeight());
            int x = (sea.getWidth() - side) / 2;
            int y = (sea.getHeight() - side) / 2;
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(sea, (int) area.getX(), (int) area.getY(), (int) Math.ceil(area.getMaxX()),
                    (int) Math.ceil(area.getMaxY()), x, y, x + side, y + side, null);
        } else {
            g2.setColor(Theme.NAVY);
            g2.fill(area);
        }
        g2.setColor(switch (level) {
            case EASY -> new Color(40, 190, 196, 62);
            case MEDIUM -> new Color(214, 96, 46, 92);
            case HARD -> new Color(6, 14, 34, 118);
        });
        g2.fill(area);
        g2.dispose();
    }

    /** The bright metal rim around the board. */
    static void paintRim(Graphics2D g, Shape outline, Rectangle2D area, double cell) {
        g.setPaint(new LinearGradientPaint((float) area.getX(), (float) area.getY(), (float) area.getMaxX(),
                (float) area.getMaxY(), new float[] {0f, 0.3f, 0.55f, 0.8f, 1f}, new Color[] {
                        new Color(0xFFF1B8), new Color(0xC99A34), new Color(0x7A5A14), new Color(0xE9C469),
                        new Color(0x8C6A1C)}));
        g.setStroke(new BasicStroke((float) Math.max(3.0, cell * 0.16)));
        g.draw(outline);
    }

    /**
     * One stone tile. A tile that belongs to a colour or a question level is glazed with {@code glaze}; the
     * others are plain stone.
     */
    static void paintTile(Graphics2D g, Rectangle2D r, Color glaze, int seed) {
        double gap = Math.max(0.8, r.getWidth() * 0.06);
        double arc = r.getWidth() * 0.22;
        RoundRectangle2D tile = new RoundRectangle2D.Double(r.getX() + gap, r.getY() + gap, r.getWidth() - 2 * gap,
                r.getHeight() - 2 * gap, arc, arc);
        g.setColor(GROUT);
        g.fill(r);
        Color top = glaze == null ? STONE_LIGHT : Theme.mix(glaze, Color.WHITE, 0.22);
        Color bottom = glaze == null ? STONE_DARK : Theme.mix(glaze, Color.BLACK, 0.14);
        g.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), top, (float) r.getMaxX(),
                (float) r.getMaxY(), bottom));
        g.fill(tile);
        // A few flecks in the stone, the same ones every time for the same square.
        java.util.Random grain = new java.util.Random(seed);
        g.setColor(new Color(60, 50, 40, glaze == null ? 28 : 18));
        double fleck = Math.max(0.8, r.getWidth() * 0.045);
        for (int i = 0; i < 5; i++) {
            g.fill(new Ellipse2D.Double(r.getX() + r.getWidth() * (0.15 + 0.7 * grain.nextDouble()),
                    r.getY() + r.getHeight() * (0.15 + 0.7 * grain.nextDouble()), fleck, fleck));
        }
        g.setStroke(new BasicStroke((float) Math.max(0.8, r.getWidth() * 0.04)));
        g.setColor(new Color(255, 255, 255, 110));
        g.draw(new java.awt.geom.Line2D.Double(tile.getX() + arc / 2, tile.getY() + 1, tile.getMaxX() - arc / 2,
                tile.getY() + 1));
    }

    /**
     * A home: a harbour framed in the player's colour. Its yacht and berths are painted by
     * {@link #paintMooring}, which can rock them.
     */
    static void paintHarbour(Graphics2D g, Rectangle2D r, double cell, PlayerColor color, boolean playing) {
        double inset = cell * 0.12;
        RoundRectangle2D outer = new RoundRectangle2D.Double(r.getX() + inset, r.getY() + inset,
                r.getWidth() - 2 * inset, r.getHeight() - 2 * inset, cell * 0.9, cell * 0.9);
        Color main = playing ? Theme.player(color) : Theme.mix(Theme.player(color), new Color(0x7D8A99), 0.7);
        g.setPaint(new GradientPaint((float) r.getX(), (float) r.getY(), Theme.alpha(Theme.mix(main, Theme.NAVY, 0.45),
                120), (float) r.getMaxX(), (float) r.getMaxY(), Theme.alpha(Theme.mix(main, Theme.NAVY, 0.7), 165)));
        g.fill(outer);
        g.setColor(main);
        g.setStroke(new BasicStroke((float) Math.max(2.0, cell * 0.14)));
        g.draw(outer);
    }

    /**
     * The yacht of a home and the four berths for its pieces.
     *
     * @param spots the berths, in cells from the home's corner
     * @param roll  how far the yacht leans just now, in radians; 0 at rest
     */
    static void paintMooring(Graphics2D g, Rectangle2D r, double cell, PlayerColor color, boolean playing,
                             int[][] spots, double roll) {
        Color main = playing ? Theme.player(color) : Theme.mix(Theme.player(color), new Color(0x7D8A99), 0.7);
        BufferedImage yacht = sprite("yacht", (int) Math.round(cell * 3.9));
        if (yacht != null) {
            // Rings of disturbed water around the hull, then its soft shadow on the sea.
            for (int i = 1; i <= 3; i++) {
                double wide = cell * (1.25 + i * 0.42);
                double tall = cell * (4.0 + i * 0.36);
                g.setColor(new Color(225, 245, 255, 58 - i * 14));
                g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.06)));
                g.draw(new Ellipse2D.Double(r.getCenterX() - wide / 2, r.getCenterY() - tall / 2, wide, tall));
            }
            BufferedImage shade = silhouette("yacht", yacht, new Color(0, 8, 20));
            Graphics2D cast = (Graphics2D) g.create();
            cast.setComposite(AlphaComposite.SrcOver.derive(playing ? 0.13f : 0.07f));
            for (int i = 1; i <= 3; i++) {
                cast.drawImage(shade, (int) Math.round(r.getCenterX() - yacht.getWidth() / 2.0 + cell * 0.09 * i),
                        (int) Math.round(r.getCenterY() - yacht.getHeight() / 2.0 + cell * 0.11 * i), null);
            }
            cast.dispose();
            Graphics2D g2 = (Graphics2D) g.create();
            if (!playing) {
                g2.setComposite(AlphaComposite.SrcOver.derive(0.45f));
            }
            AffineTransform at = AffineTransform.getTranslateInstance(r.getCenterX(), r.getCenterY());
            at.rotate(roll);
            at.translate(-yacht.getWidth() / 2.0, -yacht.getHeight() / 2.0);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g2.drawImage(yacht, at, null);
            g2.dispose();
        }
        for (int[] spot : spots) {
            double sx = r.getX() + spot[0] * cell;
            double sy = r.getY() + spot[1] * cell;
            double sr = cell * 0.64;
            g.setColor(new Color(3, 16, 34, 70));
            g.fill(new Ellipse2D.Double(sx - sr, sy - sr, sr * 2, sr * 2));
            g.setColor(Theme.alpha(Theme.mix(main, Color.WHITE, 0.35), 210));
            g.setStroke(new BasicStroke((float) Math.max(1.2, cell * 0.07)));
            g.draw(new Ellipse2D.Double(sx - sr, sy - sr, sr * 2, sr * 2));
        }
    }

    /** Drawings of things at rest, at screen resolution, least recently used first. */
    private static final Map<String, BufferedImage> STAMPS = new LinkedHashMap<>(64, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(Map.Entry<String, BufferedImage> eldest) {
            return size() > 200;
        }
    };

    /**
     * Paints something that does not change from frame to frame: it is drawn once at the screen's resolution
     * and then copied pixel for pixel. The board repaints many times a second, and rotating and resampling every
     * resting piece each time made those repaints slow.
     *
     * @param key     everything the drawing depends on, apart from its position
     * @param area    where the drawing is, in the coordinates of {@code g}
     * @param painter draws in those same coordinates
     */
    static void stamp(Graphics2D g, String key, Rectangle2D area, Consumer<Graphics2D> painter) {
        AffineTransform t = g.getTransform();
        double scale = t.getScaleX();
        if (scale <= 0 || t.getShearX() != 0 || t.getShearY() != 0 || Math.abs(scale - t.getScaleY()) > 1e-6) {
            painter.accept(g);          // squashed or stretched in mid-move: draw it live
            return;
        }
        BufferedImage image = STAMPS.computeIfAbsent(key + "@" + scale, k -> {
            BufferedImage out = new BufferedImage((int) Math.ceil(area.getWidth() * scale) + 1,
                    (int) Math.ceil(area.getHeight() * scale) + 1, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D into = out.createGraphics();
            Theme.antialias(into);
            into.scale(scale, scale);
            into.translate(-area.getX(), -area.getY());
            painter.accept(into);
            into.dispose();
            return out;
        });
        blit(g, image, area.getX(), area.getY());
    }

    /** Copies a screen-resolution image onto whole device pixels, with its corner at (x, y) of {@code g}. */
    static void blit(Graphics2D g, BufferedImage image, double x, double y) {
        AffineTransform t = g.getTransform();
        g.setTransform(AffineTransform.getTranslateInstance(Math.round(t.getTranslateX() + x * t.getScaleX()),
                Math.round(t.getTranslateY() + y * t.getScaleY())));
        g.drawImage(image, 0, 0, null);
        g.setTransform(t);
    }

    /** The compass in the middle of the board. */
    static void paintCompass(Graphics2D g, double cx, double cy, double size) {
        BufferedImage compass = sprite("compass", (int) Math.round(size));
        if (compass != null) {
            g.drawImage(compass, (int) Math.round(cx - compass.getWidth() / 2.0),
                    (int) Math.round(cy - compass.getHeight() / 2.0), null);
        }
    }

    /**
     * A piece: a float in the player's colour with that colour's shark swimming on it, and the colour's shape
     * (B9) in a badge. Its shadow stays on the board while the piece is lifted.
     *
     * @param heading where the shark looks, in radians: 0 is right, a quarter turn further is down
     * @param swim    the phase of the tail beat while the shark swims, or {@code NaN} when it rests
     * @param free    how far it has left its ring to swim: 0 the whole ring, 1 none of it
     */
    static void paintPiece(Graphics2D g, double cx, double cy, double r, PlayerColor color, double lift,
                           double heading, double swim, double free) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        double away = Math.min(1.0, lift / (r * 3));
        double shadow = r * (1.05 - away * 0.3);
        g2.setColor(new Color(0, 0, 0, (int) (100 - away * 55)));
        g2.fill(new Ellipse2D.Double(cx - shadow, cy - shadow * 0.55 + r * 0.45, shadow * 2, shadow * 1.1));
        double y = cy - lift - r * 0.08;
        double d = r * 1.08;
        Ellipse2D disc = new Ellipse2D.Double(cx - d, y - d, 2 * d, 2 * d);
        Composite opaque = g2.getComposite();
        g2.setComposite(AlphaComposite.SrcOver.derive((float) (1 - free)));
        // A ring of the player's colour on the water, open enough for the shark to be the piece.
        g2.setPaint(new GradientPaint((float) (cx - r), (float) (y - r), new Color(236, 250, 255, 215),
                (float) (cx + r), (float) (y + r), Theme.alpha(Theme.mix(Theme.player(color), Color.WHITE, 0.45), 205)));
        g2.fill(disc);
        g2.setColor(Theme.player(color));
        g2.setStroke(new BasicStroke((float) Math.max(1.6, r * 0.2)));
        g2.draw(disc);
        g2.setColor(new Color(255, 255, 255, 235));
        g2.setStroke(new BasicStroke((float) Math.max(0.8, r * 0.06)));
        g2.draw(new Ellipse2D.Double(cx - d * 1.1, y - d * 1.1, 2.2 * d, 2.2 * d));
        g2.setComposite(opaque);
        BufferedImage shark = shark(color, (int) Math.round(r * 3.3));
        if (shark != null) {
            AffineTransform at = AffineTransform.getTranslateInstance(cx, y);
            at.rotate(heading);
            at.translate(-shark.getWidth() / 2.0, -shark.getHeight() / 2.0);
            g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            if (Double.isNaN(swim)) {
                g2.drawImage(shark, at, null);
            } else {
                AffineTransform before = g2.getTransform();
                g2.transform(at);
                drawSwimming(g2, shark, swim, free);
                g2.setTransform(before);
            }
        }
        double badge = Math.max(4, r * 0.34);
        double bx = cx + r * 0.68;
        double by = y + r * 0.68;
        g2.setColor(Theme.playerDark(color));
        g2.fill(new Ellipse2D.Double(bx - badge, by - badge, 2 * badge, 2 * badge));
        Theme.paintMark(g2, color, bx, by, badge * 1.25);
        g2.dispose();
    }

    /**
     * The shark of a colour, seen from above: tinted a little towards the colour and edged in its dark shade, so
     * the species' outline reads against any tile.
     */
    private static BufferedImage shark(PlayerColor color, int longest) {
        BufferedImage plain = sprite("top-" + Brand.shark(color), longest);
        if (plain == null) {
            return null;
        }
        String key = "edged " + color + "@" + longest;
        BufferedImage cached = SPRITES.get(key);
        if (cached == null) {
            int edge = Math.max(1, longest / 30);
            BufferedImage out = new BufferedImage(plain.getWidth() + 2 * edge, plain.getHeight() + 2 * edge,
                    BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            BufferedImage rim = silhouette("top-" + color, plain, Theme.mix(Theme.playerDark(color), Color.BLACK, 0.35));
            for (int i = 0; i < 8; i++) {
                double a = i * Math.PI / 4;
                g.drawImage(rim, edge + (int) Math.round(Math.cos(a) * edge),
                        edge + (int) Math.round(Math.sin(a) * edge), null);
            }
            g.drawImage(plain, edge, edge, null);
            g.setComposite(AlphaComposite.SrcAtop.derive(0.16f));
            g.setColor(Theme.player(color));
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            g.dispose();
            SPRITES.put(key, out);
            cached = out;
        }
        return cached;
    }

    /** The shape of a cut-out picture, filled with one colour. */
    private static BufferedImage silhouette(String name, BufferedImage picture, Color color) {
        return SPRITES.computeIfAbsent("shape " + name + " " + picture.getWidth() + "x" + picture.getHeight() + " "
                + color.getRGB(), key -> {
            BufferedImage out = new BufferedImage(picture.getWidth(), picture.getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(picture, 0, 0, null);
            g.setComposite(AlphaComposite.SrcIn);
            g.setColor(color);
            g.fillRect(0, 0, out.getWidth(), out.getHeight());
            g.dispose();
            return out;
        });
    }

    /**
     * The finishing area: a finish line round the middle and, at its heart, the goal of the race, a gold fin in a
     * chequered ring. It stays clear of the places where finished sharks rest.
     */
    static void paintGoal(Graphics2D g, Rectangle2D middle, double cell) {
        double band = cell * 0.24;
        double step = middle.getWidth() / 16;
        for (int i = 0; i < 16; i++) {
            for (int row = 0; row < 2; row++) {
                g.setColor((i + row) % 2 == 0 ? new Color(255, 255, 255, 225) : new Color(8, 20, 40, 225));
                double across = row * band / 2;
                g.fill(new Rectangle2D.Double(middle.getX() + i * step, middle.getY() + across, step, band / 2));
                g.fill(new Rectangle2D.Double(middle.getX() + i * step, middle.getMaxY() - band + across, step,
                        band / 2));
                g.fill(new Rectangle2D.Double(middle.getX() + across, middle.getY() + i * step, band / 2, step));
                g.fill(new Rectangle2D.Double(middle.getMaxX() - band + across, middle.getY() + i * step, band / 2,
                        step));
            }
        }
        double cx = middle.getCenterX();
        double cy = middle.getCenterY();
        double r = cell * 0.66;
        g.setColor(new Color(0, 0, 0, 90));
        g.fill(new Ellipse2D.Double(cx - r + cell * 0.06, cy - r + cell * 0.1, 2 * r, 2 * r));
        for (int i = 0; i < 20; i++) {
            g.setColor(i % 2 == 0 ? Color.WHITE : new Color(8, 20, 40));
            g.fill(new java.awt.geom.Arc2D.Double(cx - r, cy - r, 2 * r, 2 * r, i * 18, 18, java.awt.geom.Arc2D.PIE));
        }
        double in = r * 0.76;
        g.setPaint(new java.awt.RadialGradientPaint((float) cx, (float) (cy - in * 0.3), (float) (in * 1.4),
                new float[] {0f, 1f}, new Color[] {new Color(0x1D6FA8), new Color(0x041226)}));
        g.fill(new Ellipse2D.Double(cx - in, cy - in, 2 * in, 2 * in));
        g.setColor(new Color(0xF2CC55));
        g.setStroke(new BasicStroke((float) Math.max(1.4, cell * 0.08)));
        g.draw(new Ellipse2D.Double(cx - in, cy - in, 2 * in, 2 * in));
        g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
        java.awt.geom.Path2D.Double fin = new java.awt.geom.Path2D.Double();
        fin.moveTo(cx - in * 0.62, cy + in * 0.34);
        fin.curveTo(cx - in * 0.24, cy + in * 0.02, cx - in * 0.1, cy - in * 0.5, cx + in * 0.36, cy - in * 0.66);
        fin.curveTo(cx + in * 0.2, cy - in * 0.24, cx + in * 0.3, cy + in * 0.08, cx + in * 0.56, cy + in * 0.34);
        fin.closePath();
        g.setPaint(new GradientPaint((float) cx, (float) (cy - in * 0.6), new Color(0xFFF4C4), (float) cx,
                (float) (cy + in * 0.4), new Color(0xD79E1C)));
        g.fill(fin);
        g.setColor(new Color(210, 240, 255, 220));
        g.setStroke(new BasicStroke((float) Math.max(1.0, cell * 0.06), BasicStroke.CAP_ROUND,
                BasicStroke.JOIN_ROUND));
        g.draw(new java.awt.geom.QuadCurve2D.Double(cx - in * 0.6, cy + in * 0.56, cx, cy + in * 0.4,
                cx + in * 0.6, cy + in * 0.56));
    }

    /**
     * The shark (head to the right) in thin slices, each pushed sideways by a wave that grows towards the tail:
     * the body bends as it swims while the head stays almost still.
     */
    private static void drawSwimming(Graphics2D g, BufferedImage shark, double phase, double strength) {
        int slices = 20;
        int w = shark.getWidth();
        int h = shark.getHeight();
        AffineTransform straight = g.getTransform();
        for (int i = 0; i < slices; i++) {
            int x0 = w * i / slices;
            int x1 = w * (i + 1) / slices;
            if (x1 == x0) {
                continue;
            }
            // Each slice is slanted to meet the next one, so the outline bends without steps.
            double off = bend(phase, 1 - x0 / (double) w) * h * strength;
            double slope = (bend(phase, 1 - x1 / (double) w) * h * strength - off) / (x1 - x0);
            g.transform(new AffineTransform(1, slope, 0, 1, 0, off - slope * x0));
            int end = Math.min(w, x1 + 1);              // a pixel of overlap hides the seam
            g.drawImage(shark, x0, 0, end, h, x0, 0, end, h, null);
            g.setTransform(straight);
        }
    }

    /**
     * How far the body is pushed sideways at {@code tail} (0 the head, 1 the tail), as a share of its width.
     * The wave runs from the head to the tail, which is what pushes a fish forward.
     */
    private static double bend(double phase, double tail) {
        return Math.sin(phase - tail * 3.2) * tail * (0.25 + 0.75 * tail) * 0.5;
    }

    /** The gold frame around the finishing area in the middle of the board. */
    static void paintFinishFrame(Graphics2D g, Rectangle2D area, double cell) {
        g.setPaint(new LinearGradientPaint((float) area.getX(), (float) area.getY(), (float) area.getMaxX(),
                (float) area.getMaxY(), new float[] {0f, 0.5f, 1f},
                new Color[] {new Color(0xFFF1B8), new Color(0xA9780C), new Color(0xFFD95E)}));
        g.setStroke(new BasicStroke((float) Math.max(2.0, cell * 0.14)));
        g.draw(area);
    }

    /** The cut-out picture scaled once so that its longer side is {@code longest} pixels. */
    private static BufferedImage sprite(String name, int longest) {
        BufferedImage source = Assets.image(name);
        if (source == null || longest < 4) {
            return null;
        }
        return SPRITES.computeIfAbsent(name + "@" + longest, key -> {
            double k = longest / (double) Math.max(source.getWidth(), source.getHeight());
            int w = Math.max(1, (int) Math.round(source.getWidth() * k));
            int h = Math.max(1, (int) Math.round(source.getHeight() * k));
            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = out.createGraphics();
            g.drawImage(source.getScaledInstance(w, h, java.awt.Image.SCALE_AREA_AVERAGING), 0, 0, null);
            g.dispose();
            return out;
        });
    }
}
