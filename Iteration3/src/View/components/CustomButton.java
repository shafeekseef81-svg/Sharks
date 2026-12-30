package View.components;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Insets;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.Icon;
import javax.swing.JButton;
import javax.swing.SwingConstants;
import javax.swing.Timer;

/** Rounded button with hover/press animation, painted entirely by hand so it looks the same everywhere. */
public class CustomButton extends JButton {

    /** Visual styles. */
    public enum Variant {
        /** Main call to action (orange gradient, or an accent colour). */
        PRIMARY,
        /** White button for light cards. */
        SECONDARY,
        /** Translucent button on the dark background. */
        LIGHT,
        /** Text-like button with a subtle outline. */
        GHOST,
        /** Destructive action. */
        DANGER,
        /** Small dashed button (unused since the prototype demo panel was removed; T01 may delete it). */
        DEMO,
        /** Premium Ocean: the slanted yellow main action. */
        HERO,
        /** Premium Ocean: a slanted outline beside the main action. */
        OUTLINE,
        /** Premium Ocean: a row of the main menu, icon and text from the left with a line under it. */
        MENU,
        /** An opaque dark button for the ocean cards: an answer of a question. */
        ANSWER
    }

    private final Variant variant;
    private Color accent;
    /** B18: how this answer turned out; null while the button is an ordinary button. */
    private Boolean verdict;
    private float hover;
    private float hoverTarget;
    private final Timer hoverTimer;
    private int radius = 14;
    /** Widest a label line may be, in pixels; 0 keeps the label on one line (every button except the answers). */
    private int wrapWidth;

    public CustomButton(String text, Variant variant) {
        this(text, null, variant);
    }

    public CustomButton(String text, Icon icon, Variant variant) {
        super(text, icon);
        this.variant = variant;
        setContentAreaFilled(false);
        setBorderPainted(false);
        setFocusPainted(false);
        setOpaque(false);
        setRolloverEnabled(true);
        setFont(Theme.font(Font.BOLD, variant == Variant.DEMO ? 13f : 15f));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        setIconTextGap(9);
        setHorizontalAlignment(SwingConstants.CENTER);
        setBorder(variant == Variant.DEMO
                ? BorderFactory.createEmptyBorder(6, 10, 6, 10)
                : BorderFactory.createEmptyBorder(10, 20, 10, 20));
        hoverTimer = new Timer(15, e -> {
            float step = 0.12f;
            if (Math.abs(hover - hoverTarget) <= step) {
                hover = hoverTarget;
                ((Timer) e.getSource()).stop();
            } else {
                hover += hover < hoverTarget ? step : -step;
            }
            repaint();
        });
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hoverTarget = 1f;
                hoverTimer.start();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hoverTarget = 0f;
                hoverTimer.start();
            }
        });
    }

    /** Uses a custom colour for a PRIMARY button (e.g. the active player's colour). */
    public Variant variant() {
        return variant;
    }

    public void setAccent(Color accent) {
        this.accent = accent;
        repaint();
    }

    /**
     * B18: shows this button as a right or wrong answer: a green or red fill with white text and a check or
     * cross, also while the button is disabled.
     *
     * @param right true for a right answer, false for a wrong one
     */
    public void setVerdict(boolean right) {
        this.verdict = right;
        repaint();
    }

    /** B18: true for the orange button in its own colour, whose label is dark ink so that it can be read. */
    private boolean inkOnOrange() {
        return variant == Variant.PRIMARY && accent == null && verdict == null && isEnabled();
    }

    public void setRadius(int radius) {
        this.radius = radius;
    }

    /**
     * Lets a long label break at spaces into lines no wider than {@code width} pixels, instead of being painted
     * on one line that runs past the button's edge. The button then grows in height, not in width. A label that
     * fits stays on one line and is painted exactly as before. 0 (the default) never breaks the label.
     *
     * @param width the widest a line may be, in pixels, not counting the button's insets; 0 for one line
     */
    public void setWrapWidth(int width) {
        wrapWidth = Math.max(0, width);
        revalidate();
        repaint();
    }

    /**
     * @return the lines the label is painted in: the whole label as one line, unless a wrap width is set and
     *         the label is wider than it. A single word wider than the wrap width keeps a line of its own.
     */
    public List<String> lines() {
        String label = getText() == null ? "" : getText();
        if (wrapWidth == 0) {
            return List.of(label);
        }
        FontMetrics fm = getFontMetrics(getFont());
        if (fm.stringWidth(label) <= wrapWidth) {
            return List.of(label);
        }
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : label.split(" ")) {
            if (word.isEmpty()) {
                line.append(' '); // keeps the double space after "A." on the line it belongs to
                continue;
            }
            String longer = line.isEmpty() ? word : line + " " + word;
            if (!line.isEmpty() && fm.stringWidth(longer) > wrapWidth) {
                lines.add(line.toString());
                line.setLength(0);
                line.append(word);
            } else {
                line.setLength(0);
                line.append(longer);
            }
        }
        lines.add(line.toString());
        return lines;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        int minHeight = variant == Variant.DEMO ? 32 : 42;
        List<String> lines = lines();
        if (lines.size() == 1) {
            return new Dimension(d.width, Math.max(d.height, minHeight));
        }
        FontMetrics fm = getFontMetrics(getFont());
        Insets in = getInsets();
        int widest = 0;
        for (String line : lines) {
            widest = Math.max(widest, fm.stringWidth(line));
        }
        Icon icon = getIcon();
        int iconW = icon == null ? 0 : icon.getIconWidth() + getIconTextGap();
        return new Dimension(in.left + iconW + widest + in.right,
                Math.max(in.top + lines.size() * fm.getHeight() + in.bottom, minHeight));
    }

    private Color fillColor() {
        return switch (variant) {
            case PRIMARY -> accent != null ? accent : Theme.PRIMARY;
            case SECONDARY -> Color.WHITE;
            case LIGHT -> new Color(255, 255, 255, 34);
            case GHOST -> new Color(255, 255, 255, 0);
            case DANGER -> Theme.DANGER;
            case DEMO -> new Color(255, 255, 255, 14);
            case HERO -> Theme.SHARK_YELLOW;
            case OUTLINE -> Theme.alpha(Theme.NAVY, 170);
            case MENU -> new Color(255, 255, 255, 0);
            case ANSWER -> new Color(0x12305A);
        };
    }

    private Color textColor() {
        return switch (variant) {
            case PRIMARY -> accent == null || isLight(accent) ? Theme.TEXT : Color.WHITE;
            case SECONDARY -> Theme.TEXT;
            case GHOST -> getForeground() != null && !(getForeground() instanceof javax.swing.plaf.UIResource)
                    ? getForeground() : Theme.TEXT_ON_DARK;
            case DEMO -> new Color(0xD7DEF5);
            default -> Color.WHITE;
        };
    }

    private static boolean isLight(Color c) {
        return (c.getRed() * 299 + c.getGreen() * 587 + c.getBlue() * 114) / 1000 > 170;
    }

    /** The three Premium Ocean styles; one line of text each. */
    private void paintOcean(Graphics2D g2) {
        int w = getWidth();
        int h = getHeight();
        boolean pressed = getModel().isArmed() && getModel().isPressed();
        double slant = h * 0.24;
        java.awt.geom.Path2D.Double shape = new java.awt.geom.Path2D.Double();
        if (variant == Variant.MENU) {
            shape.append(new RoundRectangle2D.Double(1.5, 1.5, w - 3, h - 4, 8, 8), false);
        } else {
            shape.moveTo(slant + 1.5, 1.5);
            shape.lineTo(w - 1.5, 1.5);
            shape.lineTo(w - 1.5 - slant, h - 2.5);
            shape.lineTo(1.5, h - 2.5);
            shape.closePath();
        }
        Color fill = fillColor();
        if (variant == Variant.MENU) {
            fill = Theme.alpha(Color.WHITE, (int) (34 * hover) + (pressed ? 30 : 0));
        } else if (!isEnabled()) {
            fill = new Color(0x8E97B3);
        } else {
            fill = Theme.mix(fill, pressed ? Color.BLACK : Color.WHITE, pressed ? 0.12 : 0.28 * hover);
        }
        g2.setColor(fill);
        g2.fill(shape);
        if (variant == Variant.OUTLINE) {
            g2.setColor(Theme.SHARK_YELLOW);
            g2.setStroke(new BasicStroke(1.8f));
            g2.draw(shape);
        } else if (variant == Variant.MENU) {
            g2.setColor(new Color(255, 255, 255, 80));
            g2.fillRect(10, h - 1, w - 20, 1);
        }
        if (isFocusOwner() && isEnabled()) {
            Theme.paintFocusRing(g2, new RoundRectangle2D.Double(slant / 2 + 4, 4.5, w - slant - 8, h - 10, 8, 8));
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        Icon icon = getIcon();
        int iconW = icon == null ? 0 : icon.getIconWidth() + getIconTextGap();
        int x = getHorizontalAlignment() == SwingConstants.LEFT ? getInsets().left
                : (w - iconW - fm.stringWidth(getText())) / 2;
        if (icon != null) {
            icon.paintIcon(this, g2, x, (h - icon.getIconHeight()) / 2);
        }
        g2.setColor(variant == Variant.HERO ? Theme.NAVY : Color.WHITE);
        g2.drawString(getText(), x + iconW, (h + fm.getAscent() - fm.getDescent()) / 2f);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        if (variant == Variant.HERO || variant == Variant.OUTLINE || variant == Variant.MENU) {
            paintOcean(g2);
            g2.dispose();
            return;
        }
        int w = getWidth();
        int h = getHeight();
        boolean enabled = isEnabled();
        boolean pressed = getModel().isArmed() && getModel().isPressed();
        double inset = 1.5;
        double shadow = (variant == Variant.PRIMARY || variant == Variant.SECONDARY || variant == Variant.DANGER)
                && enabled ? 3 : 0;
        RoundRectangle2D shape = new RoundRectangle2D.Double(inset, inset + (pressed ? 1 : 0),
                w - inset * 2, h - inset * 2 - shadow, radius, radius);

        Color fill = fillColor();
        if (!enabled) {
            fill = switch (variant) {
                case PRIMARY, DANGER -> new Color(0x8E97B3);
                case SECONDARY -> new Color(0xE9ECF3);
                case ANSWER -> new Color(0x0D2142);
                default -> new Color(255, 255, 255, 12);
            };
        }
        if (verdict != null) {
            fill = verdict ? Theme.SUCCESS_STRONG : Theme.DANGER_STRONG;
            shadow = 0;
            shape = new RoundRectangle2D.Double(inset, inset, w - inset * 2, h - inset * 2, radius, radius);
        }
        if (shadow > 0) {
            g2.setColor(new Color(0, 0, 0, 45));
            g2.fill(new RoundRectangle2D.Double(inset, inset + shadow, w - inset * 2, h - inset * 2 - shadow,
                    radius, radius));
        }
        if (enabled && hover > 0) {
            fill = fill.getAlpha() < 255
                    ? Theme.alpha(Color.WHITE, fill.getAlpha() + (int) (34 * hover))
                    : Theme.mix(fill, Color.WHITE, 0.12 * hover);
        }
        if (pressed) {
            fill = fill.getAlpha() < 255 ? Theme.alpha(Color.WHITE, fill.getAlpha() + 30)
                    : Theme.mix(fill, Color.BLACK, 0.1);
        }
        if (variant == Variant.PRIMARY && enabled) {
            Color top = Theme.mix(fill, Color.WHITE, 0.16);
            Color bottom = accent != null ? Theme.mix(fill, Color.BLACK, 0.08) : Theme.mix(fill, Theme.PRIMARY_DARK, 0.65);
            g2.setPaint(new GradientPaint(0, 0, top, 0, h, bottom));
        } else {
            g2.setColor(fill);
        }
        g2.fill(shape);

        if (variant == Variant.SECONDARY && verdict == null) {
            g2.setColor(Theme.BORDER);
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(shape);
        } else if (variant == Variant.ANSWER && verdict == null) {
            g2.setColor(new Color(150, 200, 240, 90 + (int) (100 * hover)));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(shape);
        } else if (variant == Variant.LIGHT || variant == Variant.GHOST) {
            g2.setColor(new Color(255, 255, 255, variant == Variant.GHOST ? 40 + (int) (40 * hover) : 60));
            g2.setStroke(new BasicStroke(1.2f));
            g2.draw(shape);
        } else if (variant == Variant.DEMO) {
            g2.setColor(new Color(255, 255, 255, 90 + (int) (60 * hover)));
            g2.setStroke(new BasicStroke(1.2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    new float[] {4f, 3f}, 0f));
            g2.draw(shape);
        }
        if (isFocusOwner() && enabled) {
            Theme.paintFocusRing(g2, new RoundRectangle2D.Double(inset + 2.5, inset + 2.5 + (pressed ? 1 : 0),
                    w - inset * 2 - 5, h - inset * 2 - shadow - 5, radius - 3, radius - 3));
        }

        Color text = textColor();
        if (!enabled) {
            text = variant == Variant.SECONDARY ? new Color(0x9AA3BC) : new Color(255, 255, 255, 150);
        }
        if (verdict != null) {
            text = Color.WHITE;
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        Icon icon = getIcon();
        List<String> lines = lines();
        int textW = 0;
        for (String line : lines) {
            textW = Math.max(textW, fm.stringWidth(line));
        }
        int iconW = icon == null ? 0 : icon.getIconWidth();
        int gap = icon != null && getText() != null && !getText().isEmpty() ? getIconTextGap() : 0;
        int total = iconW + gap + textW;
        Insets in = getInsets();
        int x = getHorizontalAlignment() == SwingConstants.LEFT ? in.left : (w - total) / 2;
        double centerY = (h - shadow) / 2.0 + (pressed ? 1 : 0);
        if (icon != null) {
            int y = (int) Math.round(centerY - icon.getIconHeight() / 2.0);
            if (inkOnOrange()) {
                paintTinted(g2, icon, x, y, Theme.TEXT);
            } else {
                icon.paintIcon(this, g2, x, y);
            }
        }
        if (verdict != null) {
            // In the right-hand padding, so a long wrapped answer never runs under the mark.
            Icons.paint(g2, verdict ? Icons.Type.CHECK : Icons.Type.CROSS, w - 18, centerY - 7, 14, Color.WHITE);
        }
        g2.setColor(text);
        // One line: the baseline centres the text as before. More lines: the block of lines is centred.
        double baseline = centerY + (fm.getAscent() - fm.getDescent()) / 2.0
                - (lines.size() - 1) * fm.getHeight() / 2.0;
        for (String line : lines) {
            g2.drawString(line, x + iconW + gap, (float) baseline);
            baseline += fm.getHeight();
        }
        g2.dispose();
    }

    /** Paints a one-colour icon in another colour, keeping its shape. */
    private void paintTinted(Graphics2D g2, Icon icon, int x, int y, Color colour) {
        double scale = Math.max(1, g2.getTransform().getScaleX());   // stays sharp on a scaled display
        BufferedImage image = new BufferedImage((int) Math.ceil(icon.getIconWidth() * scale),
                (int) Math.ceil(icon.getIconHeight() * scale), BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.scale(scale, scale);
        icon.paintIcon(this, g, 0, 0);
        g.setComposite(AlphaComposite.SrcIn);
        g.setColor(colour);
        g.fillRect(0, 0, icon.getIconWidth(), icon.getIconHeight());
        g.dispose();
        g2.drawImage(image, x, y, icon.getIconWidth(), icon.getIconHeight(), null);
    }
}
