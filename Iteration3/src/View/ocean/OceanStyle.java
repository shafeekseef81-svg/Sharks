package View.ocean;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagLayout;
import java.awt.LinearGradientPaint;
import java.awt.Paint;
import java.awt.RenderingHints;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import Model.Difficulty;
import View.components.Icons;
import View.components.Theme;
import View.components.UiKit;

/**
 * Colours, paints and small factories of the Premium Ocean look on the secondary screens: deep navy, dark glass
 * and metallic gold, after the approved main menu. Fonts and the focus ring still come from {@link Theme}.
 */
public final class OceanStyle {

    public static final Color ABYSS = new Color(0x020A1C);
    public static final Color NAVY = new Color(0x06152E);
    public static final Color GOLD = new Color(0xFFD21A);
    public static final Color AQUA = new Color(0x9ADCF7);
    public static final Color TEXT = new Color(0xF4F8FC);
    public static final Color MUTED = new Color(0xB4C8DC);
    public static final Color OK = new Color(0x7BE8B0);
    public static final Color PROBLEM = new Color(0xFFABA6);
    /** Thin light edge of the glass panels and fields. */
    public static final Color LINE = new Color(160, 205, 240, 70);

    private OceanStyle() {
    }

    /** The heavy slanted title font of the approved menu. */
    public static Font title(float size) {
        Font f = Theme.display(size);
        return f.deriveFont(f.getStyle() | Font.ITALIC, size);
    }

    /** A slanted heading; slanted letters lean over their measured width, so it has a little room on the right. */
    public static JLabel heading(String text, float size, Color color) {
        JLabel l = UiKit.label(text, title(size), color);
        l.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 5));
        return l;
    }

    /** An arrow as tall as a line of text, so it stands in the middle of the first line. */
    public static Icon bullet(int lineHeight) {
        return new Icon() {
            @Override
            public void paintIcon(Component c, Graphics g, int x, int y) {
                Icons.get(Icons.Type.ARROW_RIGHT, 12, GOLD).paintIcon(c, g, x, y + (lineHeight - 12) / 2 + 1);
            }

            @Override
            public int getIconWidth() {
                return 12;
            }

            @Override
            public int getIconHeight() {
                return lineHeight;
            }
        };
    }

    /** Brushed-gold paint from the top to the bottom of a control. */
    static Paint gold(int height, boolean bright) {
        double t = bright ? 0.25 : 0;
        return new LinearGradientPaint(0, 0, 0, Math.max(2, height), new float[] {0f, 0.48f, 1f}, new Color[] {
                Theme.mix(new Color(0xFFE886), Color.WHITE, t), Theme.mix(GOLD, Color.WHITE, t),
                Theme.mix(new Color(0xE3A008), Color.WHITE, t)});
    }

    /** A rectangle with two cut corners, the outline of the menu's gold button. */
    static Path2D cutCorners(double x, double y, double w, double h, double cut) {
        Path2D p = new Path2D.Double();
        p.moveTo(x + cut, y);
        p.lineTo(x + w, y);
        p.lineTo(x + w, y + h - cut);
        p.lineTo(x + w - cut, y + h);
        p.lineTo(x, y + h);
        p.lineTo(x, y + cut);
        p.closePath();
        return p;
    }

    /** Screen header: back button, gold slash, slanted title with its subtitle, and actions on the right. */
    public static JComponent header(JComponent left, String title, String subtitle, JComponent right) {
        JPanel row = new JPanel(new BorderLayout(20, 0));
        row.setOpaque(false);
        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));
        titles.setBorder(BorderFactory.createEmptyBorder(0, 22, 0, 0));
        JLabel t = UiKit.label(title, title(30f), Color.WHITE);
        t.setName("screen.title");
        t.setBorder(BorderFactory.createEmptyBorder(0, 0, 0, 6));
        titles.add(t);
        titles.add(UiKit.label(subtitle, Theme.font(Font.PLAIN, 14.5f), MUTED));
        JPanel slashed = new JPanel(new BorderLayout()) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                Theme.antialias(g2);
                int h = getHeight() - 8;
                Path2D slash = new Path2D.Double();
                slash.moveTo(8, 6);
                slash.lineTo(13, 6);
                slash.lineTo(5, h);
                slash.lineTo(0, h);
                slash.closePath();
                g2.setPaint(gold(h, false));
                g2.fill(slash);
                g2.dispose();
            }
        };
        slashed.setOpaque(false);
        slashed.add(titles);
        if (left != null) {
            row.add(middle(left), BorderLayout.WEST);
        }
        row.add(slashed, BorderLayout.CENTER);
        if (right != null) {
            row.add(middle(right), BorderLayout.EAST);
        }
        return row;
    }

    private static JComponent middle(JComponent c) {
        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        holder.add(c);
        return holder;
    }

    /** An empty state: the compass emblem over {@code text}; the label keeps its own name and text. */
    public static JComponent emptyState(JLabel text) {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
        JComponent emblem = new Emblem(116);
        emblem.setAlignmentX(Component.CENTER_ALIGNMENT);
        column.add(emblem);
        column.add(UiKit.vgap(14));
        text.setFont(Theme.font(Font.BOLD, 17f));
        text.setForeground(TEXT);
        text.setAlignmentX(Component.CENTER_ALIGNMENT);
        column.add(text);
        return middle(column);
    }

    /** The game sea of a level, used behind its card. */
    public static OceanArtwork.Art sea(Difficulty level) {
        return switch (level) {
            case EASY -> OceanArtwork.Art.SEA_EASY;
            case MEDIUM -> OceanArtwork.Art.SEA_MEDIUM;
            case HARD -> OceanArtwork.Art.SEA_HARD;
        };
    }

    /** A level colour that stays readable on navy. */
    public static Color level(Difficulty level) {
        return switch (level) {
            case EASY -> new Color(0x4FDB8B);
            case MEDIUM -> new Color(0xFFC24A);
            case HARD -> new Color(0xFF8078);
        };
    }

    /**
     * Draws {@code image} so that it covers the box, cropped around ({@code ax}, {@code ay}) (0..1).
     */
    static void cover(Graphics2D g, BufferedImage image, int w, int h, double ax, double ay) {
        double scale = Math.max((double) w / image.getWidth(), (double) h / image.getHeight());
        int iw = (int) Math.ceil(image.getWidth() * scale);
        int ih = (int) Math.ceil(image.getHeight() * scale);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g.drawImage(image, (int) Math.round((w - iw) * ax), (int) Math.round((h - ih) * ay), iw, ih, null);
    }

    /** A framed picture; it takes no room if the picture is not available. */
    public static final class Picture extends JComponent {
        private final BufferedImage image;

        public Picture(OceanArtwork.Art art, int width, int height) {
            image = OceanArtwork.get(art);
            setPreferredSize(image == null ? new Dimension(0, 0) : new Dimension(width, height));
        }

        @Override
        protected void paintComponent(Graphics g) {
            if (image == null) {
                return;
            }
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            RoundRectangle2D frame = new RoundRectangle2D.Double(0.5, 0.5, getWidth() - 1, getHeight() - 1, 12, 12);
            Graphics2D inside = (Graphics2D) g2.create();
            inside.clip(frame);
            cover(inside, image, getWidth(), getHeight(), 0.3, 0.6);
            inside.dispose();
            g2.setColor(Theme.alpha(GOLD, 150));
            g2.draw(frame);
            g2.dispose();
        }
    }

    /** The compass emblem; without the picture, a drawn medallion. */
    public static final class Emblem extends JComponent {
        private final int size;

        public Emblem(int size) {
            this.size = size;
            Dimension d = new Dimension(size, size);
            setPreferredSize(d);
            setMinimumSize(d);
            setMaximumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            BufferedImage image = OceanArtwork.get(OceanArtwork.Art.COMPASS);
            if (image != null) {
                g2.drawImage(image, 0, 0, size, size, null);
            } else {
                g2.setPaint(new GradientPaint(0, 0, new Color(0xC9D6E2), 0, size, new Color(0x5C6F84)));
                g2.fillOval(1, 1, size - 2, size - 2);
                g2.setColor(NAVY);
                g2.fillOval(size / 9, size / 9, size - 2 * (size / 9), size - 2 * (size / 9));
                Icons.paint(g2, Icons.Type.FLAG, size * 0.3, size * 0.3, size * 0.4, GOLD);
            }
            g2.dispose();
        }
    }
}
