package View.components;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

import Model.Difficulty;
import Model.PlayerColor;

/** Colours, fonts and rendering settings shared by every screen. Built-in fonts only. */
public final class Theme {

    public static final Color BG_TOP = new Color(0x0F1B40);
    public static final Color BG_BOTTOM = new Color(0x1D2E6B);
    public static final Color SURFACE = Color.WHITE;
    public static final Color SURFACE_ALT = new Color(0xF3F5FA);
    public static final Color BORDER = new Color(0xDCE1EC);
    public static final Color TEXT = new Color(0x1B2240);
    public static final Color TEXT_MUTED = new Color(0x5E6784);
    public static final Color TEXT_ON_DARK = Color.WHITE;
    public static final Color TEXT_ON_DARK_MUTED = new Color(0xB9C3E3);
    public static final Color PRIMARY = new Color(0xFF8A1F);
    public static final Color PRIMARY_DARK = new Color(0xF2561B);
    public static final Color ACCENT = new Color(0x3B6EF5);
    public static final Color SUCCESS = new Color(0x15924F);
    public static final Color DANGER = new Color(0xDD3B43);
    /** B18: darker green and red that keep white text above a 4.5:1 contrast (right and wrong answers). */
    public static final Color SUCCESS_STRONG = new Color(0x0F7A41);
    public static final Color DANGER_STRONG = new Color(0xC42B34);
    /** B18: the green of the bugs, readable on the dark backgrounds only. */
    public static final Color BUG = new Color(0x9BE564);
    public static final Color WARNING = new Color(0xE08A00);
    public static final Color BOARD_LINE = new Color(0x1E2747);
    public static final Color SURPRISE = new Color(0x6A22D2);
    public static final Color STAR = new Color(0x5A6078);
    public static final Color GOLD = new Color(0xF2B705);
    public static final Color SILVER = new Color(0xAEB8C8);
    public static final Color BRONZE = new Color(0xCD8445);
    /** Premium Ocean: the deep water behind text, and the yellow of the main action. */
    public static final Color NAVY = new Color(0x041226);
    public static final Color SHARK_YELLOW = new Color(0xFFD60A);

    private static final String[] BODY_FAMILIES = {"Segoe UI", "Helvetica Neue", "Arial", "SansSerif"};
    private static final String[] DISPLAY_FAMILIES = {"Segoe UI Black", "Arial Black", "Segoe UI", "SansSerif"};
    private static final String[] MONO_FAMILIES = {"Consolas", "Menlo", "Monospaced"};
    private static String bodyFamily;
    private static String displayFamily;
    private static String monoFamily;

    private Theme() {
    }

    // ------------------------------------------------------------------ colours

    public static Color player(PlayerColor c) {
        return switch (c) {
            case RED -> new Color(0xDC4A4E);      // coral
            case GREEN -> new Color(0x0F9472);    // ocean emerald
            case YELLOW -> new Color(0xE9B53C);   // metallic gold
            case BLUE -> new Color(0x1C78C8);     // ocean blue
        };
    }

    public static Color playerDark(PlayerColor c) {
        return switch (c) {
            case RED -> new Color(0x9E2A33);
            case GREEN -> new Color(0x07634C);
            case YELLOW -> new Color(0x9C7218);
            case BLUE -> new Color(0x0F518C);
        };
    }

    public static Color playerLight(PlayerColor c) {
        return switch (c) {
            case RED -> new Color(0xFDE3E3);
            case GREEN -> new Color(0xDCF4E5);
            case YELLOW -> new Color(0xFFF2C2);
            case BLUE -> new Color(0xDCEDFE);
        };
    }

    /** Readable text colour on top of a player colour. */
    public static Color textOn(PlayerColor c) {
        return c == PlayerColor.YELLOW ? TEXT : Color.WHITE;
    }

    /** Question-level colours used on the board: green easy, yellow medium, red hard. */
    public static Color level(Difficulty d) {
        return switch (d) {
            case EASY -> new Color(0x139C47);
            case MEDIUM -> new Color(0xE29A00);
            case HARD -> new Color(0xDD3B43);
        };
    }

    public static Color levelLight(Difficulty d) {
        return switch (d) {
            case EASY -> new Color(0xE0F5E8);
            case MEDIUM -> new Color(0xFFF1BF);
            case HARD -> new Color(0xFDE1E1);
        };
    }

    public static Color mix(Color a, Color b, double t) {
        t = Math.max(0, Math.min(1, t));
        return new Color(
                (int) Math.round(a.getRed() + (b.getRed() - a.getRed()) * t),
                (int) Math.round(a.getGreen() + (b.getGreen() - a.getGreen()) * t),
                (int) Math.round(a.getBlue() + (b.getBlue() - a.getBlue()) * t),
                (int) Math.round(a.getAlpha() + (b.getAlpha() - a.getAlpha()) * t));
    }

    public static Color alpha(Color c, int alpha) {
        return new Color(c.getRed(), c.getGreen(), c.getBlue(), Math.max(0, Math.min(255, alpha)));
    }

    // ------------------------------------------------------------------ fonts

    private static synchronized void initFonts() {
        if (bodyFamily != null) {
            return;
        }
        Set<String> available = new HashSet<>(Arrays.asList(
                GraphicsEnvironment.getLocalGraphicsEnvironment().getAvailableFontFamilyNames()));
        bodyFamily = pick(available, BODY_FAMILIES);
        displayFamily = pick(available, DISPLAY_FAMILIES);
        monoFamily = pick(available, MONO_FAMILIES);
    }

    private static String pick(Set<String> available, String[] wanted) {
        for (String w : wanted) {
            if (available.contains(w)) {
                return w;
            }
        }
        return wanted[wanted.length - 1];
    }

    /** Body font (Segoe UI on Windows, with fallbacks). */
    public static Font font(int style, float size) {
        initFonts();
        return new Font(bodyFamily, style, 12).deriveFont(style, size);
    }

    /** Heavy display font for big titles. */
    public static Font display(float size) {
        initFonts();
        int style = displayFamily.endsWith("Black") ? Font.PLAIN : Font.BOLD;
        return new Font(displayFamily, style, 12).deriveFont(style, size);
    }

    /** The slanted heavy face of the brand: the logo and the main actions. */
    public static Font brand(float size) {
        return display(size).deriveFont(display(size).getStyle() | Font.ITALIC);
    }

    /**
     * The brand font for a player's own words. The display face has no Hebrew or Arabic, so a name it cannot
     * show is set in the body font instead of as empty boxes.
     */
    public static Font brandFor(String text, float size) {
        Font brand = brand(size);
        return brand.canDisplayUpTo(text) < 0 ? brand : font(Font.BOLD, size);   // the italic face has no Hebrew
    }

    /** Monospaced digits for the game clock. */
    public static Font mono(int style, float size) {
        initFonts();
        return new Font(monoFamily, style, 12).deriveFont(style, size);
    }

    // ------------------------------------------------------------------ accessibility (bonus B9)

    /** The focus ring's colour: amber, which stands out on the dark background, white cards and blue buttons. */
    public static final Color FOCUS = new Color(0xFFC83D);
    /** The dark halo around the focus ring, so it also stands out on light and yellow surfaces. */
    public static final Color FOCUS_HALO = new Color(0x0B1033);

    /**
     * Draws the keyboard focus ring around {@code shape}: a bright ring inside a dark halo, so it has strong
     * contrast on every surface of the game (WCAG 2.2, 2.4.7 and 2.4.13).
     */
    /** Width of the dark halo under the focus ring. */
    private static final float FOCUS_HALO_WIDTH = 4.2f;
    /** How far the focus ring's halo reaches beyond the ring's shape, on every side. */
    public static final double FOCUS_RING_OUTSET = FOCUS_HALO_WIDTH / 2;

    public static void paintFocusRing(Graphics2D g, java.awt.Shape shape) {
        Graphics2D g2 = (Graphics2D) g.create();
        antialias(g2);
        g2.setColor(alpha(FOCUS_HALO, 210));
        g2.setStroke(new java.awt.BasicStroke(FOCUS_HALO_WIDTH));
        g2.draw(shape);
        g2.setColor(FOCUS);
        g2.setStroke(new java.awt.BasicStroke(2.2f));
        g2.draw(shape);
        g2.dispose();
    }

    /**
     * The shape that marks {@code color} (red a circle, green a triangle, yellow a square, blue a diamond),
     * centred on ({@code cx}, {@code cy}) and {@code size} across. Colour is never the only cue (WCAG 1.4.1).
     */
    public static java.awt.Shape markShape(PlayerColor color, double cx, double cy, double size) {
        double h = size / 2;
        return switch (color) {
            case RED -> new java.awt.geom.Ellipse2D.Double(cx - h * 0.86, cy - h * 0.86, h * 1.72, h * 1.72);
            case GREEN -> polygon(new double[] {cx, cx + h, cx - h}, new double[] {cy - h, cy + h * 0.8, cy + h * 0.8});
            case YELLOW -> new java.awt.geom.Rectangle2D.Double(cx - h * 0.78, cy - h * 0.78, h * 1.56, h * 1.56);
            case BLUE -> polygon(new double[] {cx, cx + h, cx, cx - h}, new double[] {cy - h, cy, cy + h, cy});
        };
    }

    /** Paints the mark of {@code color} in white with a thin dark edge. */
    public static void paintMark(Graphics2D g, PlayerColor color, double cx, double cy, double size) {
        java.awt.Shape mark = markShape(color, cx, cy, size);
        g.setColor(new Color(255, 255, 255, 235));
        g.fill(mark);
        g.setColor(alpha(playerDark(color), 200));
        g.setStroke(new java.awt.BasicStroke((float) Math.max(0.7, size * 0.09)));
        g.draw(mark);
    }

    private static java.awt.geom.Path2D polygon(double[] xs, double[] ys) {
        java.awt.geom.Path2D.Double p = new java.awt.geom.Path2D.Double();
        p.moveTo(xs[0], ys[0]);
        for (int i = 1; i < xs.length; i++) {
            p.lineTo(xs[i], ys[i]);
        }
        p.closePath();
        return p;
    }

    // ------------------------------------------------------------------ rendering

    public static void antialias(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
    }

    /** System look and feel for standard widgets, with readable defaults (NFR-24: text of at least 12 pt). */
    public static void installLookAndFeel() {
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {
            // the default look and feel is fine as well
        }
        UIManager.put("ToolTip.font", new FontUIResource(font(Font.PLAIN, 13f)));
        UIManager.put("ToolTip.background", new ColorUIResource(new Color(0x1B2240)));
        UIManager.put("ToolTip.foreground", new ColorUIResource(Color.WHITE));
        UIManager.put("ToolTip.border", BorderFactory.createEmptyBorder(6, 9, 6, 9));
        UIManager.put("ScrollBar.width", 12);
    }
}
