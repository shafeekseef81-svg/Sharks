package View.components;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.RenderingHints;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JScrollBar;
import javax.swing.plaf.basic.BasicScrollBarUI;

/**
 * A thin, rounded scroll bar without arrow buttons, in the style of the cards (T3-06). The track is
 * transparent, so the bar sits on the dimmed window instead of a grey strip.
 */
public final class SlimScrollBarUI extends BasicScrollBarUI {

    /** Width of the bar, in pixels. */
    public static final int WIDTH = 12;

    private static final Color THUMB = new Color(255, 255, 255, 150);
    private static final Color THUMB_ACTIVE = new Color(255, 255, 255, 220);

    /** Gives {@code bar} the slim look. */
    public static void apply(JScrollBar bar) {
        bar.setUI(new SlimScrollBarUI());
        bar.setOpaque(false);
        bar.setPreferredSize(new Dimension(WIDTH, WIDTH));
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
        // transparent: the window shows through
    }

    @Override
    protected void paintThumb(Graphics g, JComponent c, Rectangle thumb) {
        if (thumb.isEmpty() || !scrollbar.isEnabled()) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(isDragging || isThumbRollover() ? THUMB_ACTIVE : THUMB);
        int inset = 3;
        g2.fillRoundRect(thumb.x + inset, thumb.y + inset, thumb.width - inset * 2, thumb.height - inset * 2,
                WIDTH - inset * 2, WIDTH - inset * 2);
        g2.dispose();
    }

    private static JButton noButton() {
        JButton b = new JButton();
        b.setPreferredSize(new Dimension(0, 0));
        b.setMinimumSize(new Dimension(0, 0));
        b.setMaximumSize(new Dimension(0, 0));
        return b;
    }
}
