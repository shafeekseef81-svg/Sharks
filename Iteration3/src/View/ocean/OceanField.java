package View.ocean;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.text.JTextComponent;

import View.components.Icons;
import View.components.StyledTextField;
import View.components.Theme;

/**
 * TEMPORARY ADAPTER over {@link StyledTextField}: the same fields (length limit, error mark, size) on dark glass.
 * The two classes differ only in what they extend.
 */
public final class OceanField {

    private OceanField() {
    }

    /** A text field. */
    public static class Text extends StyledTextField {
        private final String hint;
        private final Icon icon;

        public Text(String hint, Icons.Type icon) {
            this(hint, icon(icon));
        }

        private Text(String hint, Icon icon) {
            super(null, icon);
            this.hint = hint;
            this.icon = icon;
            setUp(this);
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintBox(g, this, hasError(), isFocusOwner());
            paintText(g, this);
            paintHint(g, this, hint, icon);
        }
    }

    /** A password field. */
    public static class Password extends StyledTextField.Password {
        private final String hint;
        private final Icon icon;
        private boolean error;

        public Password(String hint, Icons.Type icon) {
            this(hint, icon(icon));
        }

        private Password(String hint, Icon icon) {
            super(null, icon);
            this.hint = hint;
            this.icon = icon;
            setUp(this);
        }

        @Override
        public void setError(boolean error) {
            this.error = error;
            super.setError(error);
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintBox(g, this, error, isFocusOwner());
            paintText(g, this);
            paintHint(g, this, hint, icon);
        }
    }

    private static Icon icon(Icons.Type type) {
        return type == null ? null : Icons.get(type, 17, OceanStyle.AQUA);
    }

    /** Colours for typing on dark glass; also used for the question's text area. */
    public static void setUp(JTextComponent field) {
        field.setForeground(OceanStyle.TEXT);
        field.setDisabledTextColor(Theme.alpha(OceanStyle.MUTED, 150));
        field.setCaretColor(OceanStyle.GOLD);
        field.setSelectionColor(new Color(0x2E6FA8));
        field.setSelectedTextColor(Color.WHITE);
    }

    /** The field's box: gold and thicker with the focus, red and thicker with an error. */
    public static void paintBox(Graphics g, JComponent c, boolean error, boolean focused) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        RoundRectangle2D shape = new RoundRectangle2D.Double(1, 1, c.getWidth() - 2, c.getHeight() - 2, 10, 10);
        g2.setColor(c.isEnabled() ? new Color(2, 10, 26, 220) : new Color(30, 45, 68, 160));
        g2.fill(shape);
        g2.setColor(error ? OceanStyle.PROBLEM : focused ? OceanStyle.GOLD : new Color(150, 195, 230, 135));
        g2.setStroke(new BasicStroke(error || focused ? 2f : 1.2f));
        g2.draw(shape);
        g2.dispose();
    }

    /** The text and caret. The UI narrows the clip of its graphics, so it gets a copy. */
    private static void paintText(Graphics g, JTextComponent field) {
        Graphics copy = g.create();
        field.getUI().update(copy, field);
        copy.dispose();
    }

    private static void paintHint(Graphics g, JTextComponent field, String hint, Icon icon) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int h = field.getHeight();
        if (icon != null) {
            icon.paintIcon(field, g2, 13, (h - icon.getIconHeight()) / 2);
        }
        if (hint != null && field.getDocument().getLength() == 0) {
            g2.setFont(field.getFont());
            g2.setColor(new Color(0x8FA6BF));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString(hint, field.getInsets().left + 1, (h + fm.getAscent() - fm.getDescent()) / 2f);
        }
        g2.dispose();
    }
}
