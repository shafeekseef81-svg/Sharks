package View.ocean;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Shape;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.RoundRectangle2D;

import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.JComponent;
import javax.swing.KeyStroke;

import View.components.CustomButton;
import View.components.Icons;
import View.components.Theme;

/**
 * TEMPORARY ADAPTER over {@link CustomButton}: the same button (type, size rules, listeners) painted in the
 * Premium Ocean look. When CustomButton has these looks itself, {@code new OceanButton(text, icon, kind)} becomes
 * {@code new CustomButton(text, icon, variant)} with the variant named at each {@link Kind}.
 */
public class OceanButton extends CustomButton {

    /** The looks. */
    public enum Kind {
        /** The one main action of a screen: metallic gold ({@code PRIMARY}). */
        GOLD(Variant.PRIMARY, OceanStyle.NAVY),
        /** Every other action: dark glass ({@code LIGHT}). */
        GLASS(Variant.LIGHT, Color.WHITE),
        /** Confirms something that cannot be undone ({@code DANGER}). */
        DANGER(Variant.DANGER, Color.WHITE);

        private final Variant base;
        private final Color ink;

        Kind(Variant base, Color ink) {
            this.base = base;
            this.ink = ink;
        }
    }

    private final Kind kind;

    /** @param icon null for a button without an icon */
    public OceanButton(String text, Icons.Type icon, Kind kind) {
        super(text, icon == null ? null : Icons.get(icon, 17, kind.ink), kind.base);
        this.kind = kind;
        if (kind == Kind.GOLD) {
            setFont(OceanStyle.title(15f));
        }
        pressOnEnter(this);
    }

    /** Enter presses the button that has the focus, on every look and feel, as Space does. */
    static void pressOnEnter(AbstractButton button) {
        button.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "press.enter");
        button.getActionMap().put("press.enter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                button.doClick();
            }
        });
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        int w = getWidth();
        int h = getHeight();
        boolean pressed = getModel().isArmed() && getModel().isPressed();
        boolean hover = getModel().isRollover() && !pressed;
        if (!isEnabled()) {
            g2.setComposite(AlphaComposite.SrcOver.derive(0.45f));
        }
        Shape shape = kind == Kind.GOLD ? OceanStyle.cutCorners(1.5, 1.5, w - 3, h - 3, 9)
                : new RoundRectangle2D.Double(1.5, 1.5, w - 3, h - 3, 10, 10);
        switch (kind) {
            case GOLD -> {
                g2.setPaint(OceanStyle.gold(h, hover));
                g2.fill(shape);
                g2.setColor(Theme.alpha(OceanStyle.NAVY, 120));
                g2.setStroke(new BasicStroke(1f));
                g2.draw(OceanStyle.cutCorners(5, 5, w - 10, h - 10, 7));
            }
            case GLASS -> {
                g2.setColor(hover ? new Color(38, 78, 118, 225) : new Color(10, 32, 62, 205));
                g2.fill(shape);
                g2.setColor(hover ? OceanStyle.GOLD : new Color(170, 210, 240, 120));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
            }
            case DANGER -> {
                g2.setColor(hover ? new Color(0xD8434A) : new Color(0xBE2F38));
                g2.fill(shape);
                g2.setColor(new Color(255, 190, 185, 130));
                g2.setStroke(new BasicStroke(1.2f));
                g2.draw(shape);
            }
        }
        if (pressed) {
            g2.setColor(new Color(0, 0, 0, 50));
            g2.fill(shape);
        }
        if (isFocusOwner() && isEnabled()) {
            Theme.paintFocusRing(g2, new RoundRectangle2D.Double(4, 4, w - 8, h - 8, 7, 7));
        }
        g2.setFont(getFont());
        FontMetrics fm = g2.getFontMetrics();
        Icon icon = getIcon();
        int iconW = icon == null ? 0 : icon.getIconWidth() + getIconTextGap();
        float x = (w - iconW - fm.stringWidth(getText())) / 2f;
        if (icon != null) {
            icon.paintIcon(this, g2, Math.round(x), (h - icon.getIconHeight()) / 2 + 1);
        }
        g2.setColor(kind.ink);
        g2.drawString(getText(), x + iconW, (h + fm.getAscent() - fm.getDescent()) / 2f);
        g2.dispose();
    }
}
