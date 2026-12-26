package View.components;

import java.awt.BasicStroke;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Line2D;

import javax.swing.JLabel;

import Model.Emoji;

/**
 * B18, "Sharks eat bugs": the small scene beside the verdict of a question. The team's shark swims to the bug
 * and eats it after a right answer; after a wrong one the bug gets away. Decoration only: the verdict and the
 * movement are written beside it, and with Reduced motion the last frame is shown at once. Owner: Mohamed
 * Zereny.
 */
public class BugHunt extends JLabel {

    private static final int WIDTH = 74;
    private static final int HEIGHT = 28;

    private final boolean caught;
    private double progress;

    public BugHunt(boolean caught) {
        this.caught = caught;
        getAccessibleContext().setAccessibleName(caught ? "The shark ate the bug" : "The bug got away");
        setPreferredSize(new Dimension(WIDTH, HEIGHT));
    }

    /** Plays the scene once. */
    public void play() {
        Animations.animate(caught ? 450 : 350, t -> {
            progress = t;
            repaint();
        }, null);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        double t = Animations.easeInOut(progress);
        if (caught) {
            double left = 1 - Math.max(0, Math.min(1, (t - 0.6) / 0.35));   // how much of the bug is left
            bug(g2, 56, 14, left);
            EmojiIcons.paint(g2, Emoji.SHARK, 36 * t, 0, HEIGHT);
        } else {
            EmojiIcons.paint(g2, Emoji.SHARK, 4 * t, 0, HEIGHT);
            bug(g2, 40 + 24 * t, 14 - 3 * Math.sin(Math.PI * t), 1);
        }
        g2.dispose();
    }

    /** A bug facing right, centred on (x, y); {@code size} runs from 1 (whole) down to 0 (eaten). */
    private static void bug(Graphics2D g, double x, double y, double size) {
        if (size <= 0) {
            return;
        }
        Graphics2D g2 = (Graphics2D) g.create();
        g2.translate(x, y);
        g2.scale(size, size);
        g2.setColor(Theme.TEXT);
        g2.setStroke(new BasicStroke(1.3f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        for (int leg = -1; leg <= 1; leg++) {
            g2.draw(new Line2D.Double(leg * 4, 0, leg * 6, -8));
            g2.draw(new Line2D.Double(leg * 4, 0, leg * 6, 8));
        }
        g2.draw(new Line2D.Double(9, -2, 13, -7));                          // antennae
        g2.draw(new Line2D.Double(9, 2, 13, 7));
        g2.fill(new Ellipse2D.Double(5, -3.5, 7, 7));                       // head
        Ellipse2D.Double body = new Ellipse2D.Double(-8, -5.5, 15, 11);
        g2.setColor(Theme.BUG);
        g2.fill(body);
        g2.setColor(Theme.TEXT);
        g2.draw(body);
        g2.draw(new Line2D.Double(-8, 0, 7, 0));
        g2.dispose();
    }
}
