package View.ocean;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JPanel;
import javax.swing.JScrollBar;
import javax.swing.JScrollPane;
import javax.swing.plaf.basic.BasicScrollBarUI;

import View.components.Theme;

/** A slim scroll bar for dark glass: a faint track and an aqua thumb that turns gold while it is used. */
public final class OceanScrollBarUI extends BasicScrollBarUI {

    private static final int WIDTH = 12;

    /** Makes the pane see-through and gives its bars the slim look. */
    public static JScrollPane apply(JScrollPane pane) {
        pane.setBorder(BorderFactory.createEmptyBorder());
        pane.setViewportBorder(null);
        pane.setOpaque(false);
        pane.getViewport().setOpaque(false);
        for (JScrollBar bar : new JScrollBar[] {pane.getVerticalScrollBar(), pane.getHorizontalScrollBar()}) {
            bar.setUI(new OceanScrollBarUI());
            bar.setOpaque(false);
            bar.setPreferredSize(new Dimension(WIDTH, WIDTH));
            bar.setUnitIncrement(18);
        }
        JPanel corner = new JPanel();
        corner.setOpaque(false);
        pane.setCorner(JScrollPane.UPPER_RIGHT_CORNER, corner);
        return pane;
    }

    @Override
    protected JButton createDecreaseButton(int orientation) {
        return noButton();
    }

    @Override
    protected JButton createIncreaseButton(int orientation) {
        return noButton();
    }

    @Override
    protected void paintTrack(Graphics g, JComponent c, Rectangle track) {
        pill(g, track, new Color(160, 205, 240, 26));
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumb) {
        if (!thumb.isEmpty() && scrollbar.isEnabled()) {
            pill(g, thumb, isDragging || isThumbRollover() ? OceanStyle.GOLD : Theme.alpha(OceanStyle.AQUA, 170));
        }
    }

    private static void pill(Graphics g, Rectangle r, Color color) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(color);
        g2.fillRoundRect(r.x + 3, r.y + 3, r.width - 6, r.height - 6, WIDTH - 6, WIDTH - 6);
        g2.dispose();
    }

    private static JButton noButton() {
        JButton b = new JButton();
        b.setFocusable(false);   // never an invisible stop for Tab
        Dimension none = new Dimension(0, 0);
        b.setPreferredSize(none);
        b.setMinimumSize(none);
        b.setMaximumSize(none);
        return b;
    }
}
