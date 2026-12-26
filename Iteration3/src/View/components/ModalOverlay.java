package View.components;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.beans.PropertyChangeListener;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.JLayeredPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

/**
 * In-window modal dialog: a dimmed layer over the whole window with a centred card.
 * Blocks mouse input to the screen below and keeps keyboard focus inside the card.
 */
public final class ModalOverlay extends JPanel {

    /** Fade-in of a card (ms); the card is fully visible after it (NFR-05 counts it). */
    public static final int FADE_MILLIS = 140;

    private static final List<ModalOverlay> OPEN = new ArrayList<>();

    private final JLayeredPane host;
    private final JComponent card;
    /** Holds the card; its scroll bar shows only when the card is taller than the window (T3-06, NFR-23). */
    private final JScrollPane scroller;
    /** Scrolls the field that gets the keyboard focus into view, so Tab never moves into hidden content. */
    private final PropertyChangeListener focusFollower = e -> {
        if (e.getNewValue() instanceof Component c && SwingUtilities.isDescendingFrom(c, this)) {
            revealFocused(c);
        }
    };
    private final ComponentAdapter resizer;
    private float alpha = 1f;
    private Runnable onEscape;
    private Runnable onClose;
    /** What had the keyboard focus when this card was shown, to give it back to a card underneath. */
    private Component opener;

    private ModalOverlay(JLayeredPane host, JComponent card) {
        super(null);
        this.host = host;
        this.card = card;
        setOpaque(false);
        scroller = new JScrollPane(card, JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED,
                JScrollPane.HORIZONTAL_SCROLLBAR_NEVER);
        scroller.setBorder(null);
        scroller.setViewportBorder(null);
        scroller.setOpaque(false);
        scroller.getViewport().setOpaque(false);
        SlimScrollBarUI.apply(scroller.getVerticalScrollBar());
        scroller.getVerticalScrollBar().setUnitIncrement(24);
        add(scroller);
        MouseAdapter blocker = new MouseAdapter() { };
        addMouseListener(blocker);
        addMouseMotionListener(blocker);
        addMouseWheelListener(e -> { });
        setFocusCycleRoot(true);
        resizer = new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                setBounds(0, 0, host.getWidth(), host.getHeight());
                revalidate();
            }
        };
        getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "escape");
        getActionMap().put("escape", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                if (onEscape != null && top() == ModalOverlay.this) {
                    onEscape.run();
                }
            }
        });
    }

    /** Shows {@code card} centred over the window. */
    public static ModalOverlay show(JLayeredPane host, JComponent card) {
        ModalOverlay overlay = new ModalOverlay(host, card);
        overlay.opener = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        overlay.setBounds(0, 0, host.getWidth(), host.getHeight());
        host.add(overlay, Integer.valueOf(JLayeredPane.MODAL_LAYER + OPEN.size()));
        host.addComponentListener(overlay.resizer);
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .addPropertyChangeListener("permanentFocusOwner", overlay.focusFollower);
        OPEN.add(overlay);
        host.revalidate();
        host.repaint();
        if (!Animations.instant) {
            overlay.alpha = 0f;
            Animations.animate(FADE_MILLIS, t -> {
                overlay.alpha = (float) Animations.easeOut(t);
                overlay.repaint();
            }, null);
        }
        SwingUtilities.invokeLater(() -> {
            Component first = overlay.getFocusTraversalPolicy().getDefaultComponent(overlay);
            if (first != null) {
                first.requestFocusInWindow();
            }
        });
        return overlay;
    }

    /**
     * Centres the card at its preferred size. A card taller than the window keeps its full height and scrolls
     * (a long question entered by the administrator, T3-06) instead of being squeezed and cut off.
     */
    @Override
    public void doLayout() {
        java.awt.Dimension pref = card.getPreferredSize();
        int maxHeight = getHeight() - 24;
        int bar = pref.height > maxHeight ? scroller.getVerticalScrollBar().getPreferredSize().width : 0;
        int w = Math.min(pref.width + bar, getWidth() - 24);
        int h = Math.min(pref.height, maxHeight);
        scroller.setBounds((getWidth() - w) / 2, (getHeight() - h) / 2, w, h);
        scroller.revalidate();
    }

    /**
     * Lays the overlay of {@code card} out again after the card has changed its height. The card sits in a scroll
     * pane, which keeps its own revalidation to itself, so without this a grown card hid part of itself.
     */
    public static void fit(Component card) {
        java.awt.Container overlay = SwingUtilities.getAncestorOfClass(ModalOverlay.class, card);
        if (overlay != null) {
            overlay.revalidate();
        }
    }

    /** Scrolls {@code c}, a part of an open card, fully into view (used when it gets the keyboard focus). */
    public static void revealFocused(Component c) {
        if (c instanceof JComponent jc) {
            jc.scrollRectToVisible(new Rectangle(0, 0, jc.getWidth(), jc.getHeight()));
        }
    }

    /** Action for the Escape key (e.g. Cancel); null disables it. */
    public void setOnEscape(Runnable onEscape) {
        this.onEscape = onEscape;
    }

    /** Runs after the overlay has been closed. */
    public void setOnClose(Runnable onClose) {
        this.onClose = onClose;
    }

    public JComponent card() {
        return card;
    }

    public void close() {
        boolean wasTop = top() == this;
        if (!OPEN.remove(this)) {
            return;
        }
        host.removeComponentListener(resizer);
        KeyboardFocusManager.getCurrentKeyboardFocusManager()
                .removePropertyChangeListener("permanentFocusOwner", focusFollower);
        host.remove(this);
        host.revalidate();
        host.repaint();
        if (onClose != null) {
            onClose.run();
        }
        if (wasTop && top() != null) {
            top().takeBackFocus(opener);
        }
    }

    /**
     * Gives the focus back after a card above this one closed (WCAG 2.4.3); without it nothing has the focus and
     * Tab does nothing. It goes to the control that opened the other card, or else to this card's first control.
     */
    private void takeBackFocus(Component opener) {
        SwingUtilities.invokeLater(() -> {
            if (top() != this) {
                return;
            }
            Component target = opener != null && SwingUtilities.isDescendingFrom(opener, this) && opener.isShowing()
                    && opener.isEnabled() && opener.isFocusable()
                    ? opener : getFocusTraversalPolicy().getDefaultComponent(this);
            if (target != null) {
                target.requestFocusInWindow();
            }
        });
    }

    public static int openCount() {
        return OPEN.size();
    }

    /** The top-most open overlay, or null. */
    public static ModalOverlay top() {
        return OPEN.isEmpty() ? null : OPEN.get(OPEN.size() - 1);
    }

    /** Closes everything (used when the screen changes). */
    public static void closeAll() {
        for (ModalOverlay o : List.copyOf(OPEN)) {
            o.close();
        }
    }

    @Override
    public void paint(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, alpha))));
        g2.setColor(new Color(6, 10, 28, 150));
        g2.fillRect(0, 0, getWidth(), getHeight());
        super.paint(g2);
        g2.dispose();
    }
}
