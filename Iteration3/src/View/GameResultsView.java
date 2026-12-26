package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.OverlayLayout;
import javax.swing.SwingConstants;

import View.components.Animations;
import View.components.BoardComponent;
import View.components.Confetti;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.GradientBackground;
import View.components.Icons;
import View.components.Theme;
import View.components.UiKit;
import Model.CourseNotes;
import Model.Difficulty;
import Model.LearningSummary;
import Model.MatchRecord;
import Model.Player;

/** Results screen (FR-43..FR-47): podium, difficulty, duration, Play Again and Main Menu. */
public class GameResultsView extends JPanel implements ScreenView {

    private final Confetti confetti = new Confetti();
    private final Podium podium = new Podium();
    /** Counts the times the screen was shown, so a late confetti start from an earlier visit is ignored. */
    private int shows;
    /** How many times the winner's moment ({@link #winnerLands}) has happened, for tests. */
    private int winnerMoments;
    private final JPanel chips = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 0));
    private final JPanel extraPlaces = new JPanel(new FlowLayout(FlowLayout.CENTER, 10, 0));
    private final JLabel saved = UiKit.label(" ", Theme.font(Font.PLAIN, 14f), Theme.TEXT_ON_DARK_MUTED);
    /** B18: who answered best, beside the race winner; hidden when the match had no questions. */
    private final JLabel bugHunter = UiKit.label(" ", Theme.font(Font.BOLD, 16f), Theme.BUG);
    /** B18: the topics to review, on a line of their own so that long names never push them off the screen. */
    private final JLabel toReview = UiKit.label(" ", Theme.font(Font.PLAIN, 14f), Theme.BUG);
    private final CustomButton playAgain = new CustomButton("Play Again", Icons.get(Icons.Type.REFRESH, 18, Color.WHITE),
            CustomButton.Variant.PRIMARY);
    private final CustomButton menu = new CustomButton("Main Menu", Icons.get(Icons.Type.BACK, 18, Color.WHITE),
            CustomButton.Variant.LIGHT);
    private final CustomButton watch = new CustomButton("Watch Replay", Icons.get(Icons.Type.EYE, 18, Color.WHITE),
            CustomButton.Variant.LIGHT);
    /** B17: true when the screen is shown again after the replay. */
    private boolean keep;

    public GameResultsView() {
        setLayout(new OverlayLayout(this));
        GradientBackground content = new GradientBackground(new BorderLayout());
        content.setBorder(BorderFactory.createEmptyBorder(30, 40, 26, 40));

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        JLabel trophy = new JLabel(Icons.get(Icons.Type.TROPHY, 52, Theme.GOLD));
        top.add(center(trophy));
        top.add(UiKit.vgap(6));
        JLabel title = UiKit.label("Game Completed!", Theme.display(42f), Color.WHITE);
        title.setName("results.title");
        top.add(center(title));
        top.add(UiKit.vgap(10));
        chips.setOpaque(false);
        top.add(center(chips));
        top.add(UiKit.vgap(8));
        bugHunter.setName("results.bugHunter");
        bugHunter.setVisible(false);
        top.add(center(bugHunter));
        toReview.setName("results.toReview");
        toReview.setVisible(false);
        top.add(center(toReview));
        content.add(top, BorderLayout.NORTH);

        JPanel middle = new JPanel();
        middle.setOpaque(false);
        middle.setLayout(new BoxLayout(middle, BoxLayout.Y_AXIS));
        middle.add(UiKit.vgap(8));
        middle.add(center(podium));
        middle.add(UiKit.vgap(10));
        extraPlaces.setOpaque(false);
        middle.add(center(extraPlaces));
        content.add(middle, BorderLayout.CENTER);

        JPanel bottom = new JPanel();
        bottom.setOpaque(false);
        bottom.setLayout(new BoxLayout(bottom, BoxLayout.Y_AXIS));
        saved.setHorizontalAlignment(SwingConstants.CENTER);
        saved.setName("results.saved");
        bottom.add(center(saved));
        bottom.add(UiKit.vgap(14));
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.CENTER, 14, 0));
        buttons.setOpaque(false);
        playAgain.setName("results.playAgain");
        menu.setName("results.menu");
        playAgain.setPreferredSize(new Dimension(210, 52));
        menu.setPreferredSize(new Dimension(190, 52));
        watch.setName("results.replay");
        watch.setPreferredSize(new Dimension(200, 52));
        watch.setVisible(false);
        watch.getInputMap(WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "press.enter");
        watch.getActionMap().put("press.enter", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                watch.doClick();
            }
        });
        buttons.add(playAgain);
        buttons.add(watch);
        buttons.add(menu);
        bottom.add(center(buttons));
        content.add(bottom, BorderLayout.SOUTH);

        add(confetti);
        add(content);
    }

    private static JComponent center(JComponent c) {
        c.setAlignmentX(Component.CENTER_ALIGNMENT);
        return c;
    }

    @Override
    public boolean isOptimizedDrawingEnabled() {
        return false;
    }

    public void setActions(Runnable onPlayAgain, Runnable onMenu) {
        playAgain.addActionListener(e -> onPlayAgain.run());
        menu.addActionListener(e -> onMenu.run());
    }

    /** B17: what the Watch Replay button does. */
    public void setReplayAction(Runnable onReplay) {
        watch.addActionListener(e -> onReplay.run());
    }

    /** B17: shows the Watch Replay button only when there is a match to replay. */
    public void setReplayAvailable(boolean available) {
        watch.setVisible(available);
    }

    /** B17: the next {@link #onShow} comes back to the same results: no victory sequence, no sound. */
    public void keepOnNextShow() {
        keep = true;
    }

    /**
     * B18: names the Bug Hunter of the finished match and the topics to review. Call it after
     * {@link #showResults}. Nothing is shown for no match, for a match without questions or for a record that
     * cannot be replayed.
     */
    public void setMatch(MatchRecord record) {
        Optional<LearningSummary> summary = Optional.empty();
        if (record != null) {
            try {
                summary = LearningSummary.of(record);
            } catch (IllegalStateException e) {
                System.getLogger(GameResultsView.class.getName())
                        .log(System.Logger.Level.WARNING, "No Bug Hunter for this match", e);
            }
        }
        summary.ifPresent(s -> {
            bugHunter.setText(UiKit.ltr(describe(s)));
            toReview.setText("To review: "
                    + String.join(", ", s.toReview().stream().map(CourseNotes.Topic::label).toList()));
        });
        bugHunter.setVisible(summary.isPresent());
        toReview.setVisible(summary.isPresent() && !summary.get().toReview().isEmpty());
        revalidate();
    }

    private static String describe(LearningSummary summary) {
        return summary.hunters().isEmpty() ? "The bugs all got away"
                : (summary.hunters().size() == 1 ? "Bug Hunter: " : "Bug Hunters: ")
                        + String.join(" and ", summary.hunters()) + " (" + summary.right() + " of " + summary.asked()
                        + " right" + (summary.hunters().size() == 1 ? "" : " each") + ")";
    }

    /**
     * Shows the final results (FR-47).
     *
     * @param ranking      players in finishing order (FR-45)
     * @param difficulty   the game level
     * @param durationText the game duration as HH:MM:SS (FR-46)
     */
    public void showResults(List<Player> ranking, Difficulty difficulty, String durationText) {
        chips.removeAll();
        chips.add(UiKit.pill("Difficulty: " + difficulty.label(), Theme.level(difficulty), Color.WHITE));
        chips.add(UiKit.pill("Duration " + durationText, new Color(255, 255, 255, 40), Color.WHITE));
        chips.add(UiKit.pill(ranking.size() + " players", new Color(255, 255, 255, 40), Color.WHITE));
        podium.setRanking(ranking);
        extraPlaces.removeAll();
        for (int i = 3; i < ranking.size(); i++) {
            Player p = ranking.get(i);
            CustomPanel card = new CustomPanel(new BorderLayout(10, 0), CustomPanel.Style.GLASS);
            card.setPadding(8, 14, 8, 16);
            card.add(new JLabel(BoardComponent.pawnIcon(p.color(), 28)), BorderLayout.WEST);
            card.add(UiKit.label((i + 1) + "th place  •  " + p.name() + "  (" + p.color().label() + ")",
                    Theme.font(Font.BOLD, 15f), Color.WHITE), BorderLayout.CENTER);
            extraPlaces.add(card);
        }
        // Saving to the game history (FR-48) is planned for Iteration 3.
        saved.setText(" ");
        bugHunter.setVisible(false);              // B18: the next setMatch fills these in
        toReview.setVisible(false);
        revalidate();
        repaint();
    }

    @Override
    public void onShow() {
        // B10: the victory sequence - the podium rises from third place to first, each pawn lands on its
        // column, a spotlight finds the winner and the crown comes down; the confetti waits for the winner.
        if (keep) {
            keep = false;
            watch.requestFocusInWindow();
            return;
        }
        int show = ++shows;
        podium.play();
        if (Animations.instant) {
            winnerLands();
        } else {
            Animations.later((int) (Podium.SEQUENCE_MILLIS * Podium.WINNER_LANDS), () -> {
                if (show == shows && isShowing()) {
                    winnerLands();
                }
            });
        }
    }

    /**
     * The winner has landed: the confetti starts (it returns at once in instant mode: nothing falls). This is the
     * one place for everything that belongs to that moment, such as B8's victory sound, so it happens once per
     * showing of the screen, also when the screen is left early or shown again (review of #177).
     */
    private void winnerLands() {
        winnerMoments++;
        confetti.start();
        View.components.Sfx.play(View.components.Sfx.Sound.VICTORY);
    }

    /** For tests: how many times the winner's moment has happened. */
    int winnerMoments() {
        return winnerMoments;
    }

    @Override
    public JButton defaultButton() {
        return playAgain;
    }

    /** For tests: how far the victory sequence has played, from 0 to 1. */
    double sequenceProgress() {
        return podium.progress;
    }

    /** Podium for the first three places (2nd, 1st, 3rd from left to right), with the victory sequence (B10). */
    static final class Podium extends JComponent {
        /** Length of the whole sequence (ms); the buttons work from the first moment. */
        static final int SEQUENCE_MILLIS = 1900;
        /** When (as a share of the sequence) the winner's pawn has landed. */
        static final double WINNER_LANDS = 0.66;
        /** When each place's column starts and finishes rising: third place first, the winner last. */
        private static final double[][] RISE = {{0.26, 0.56}, {0.13, 0.43}, {0.0, 0.30}};

        private List<Player> ranking = new ArrayList<>();
        private double progress = 1.0;
        private javax.swing.Timer running;

        /** The size the podium is designed for; a smaller space draws it scaled down, never cut (review of #177). */
        static final int DESIGN_WIDTH = 660;
        static final int DESIGN_HEIGHT = 312;
        /** How far a pawn of radius 25 reaches above the point it is painted at (head and outline, with 2 px spare). */
        private static final double PAWN_HEAD = 31;
        /** Room kept free above the falling pawn and the crown (px, design size). */
        private static final double MARGIN = 2;

        Podium() {
            setPreferredSize(new Dimension(DESIGN_WIDTH, DESIGN_HEIGHT));
            setMaximumSize(new Dimension(DESIGN_WIDTH, DESIGN_HEIGHT));
        }

        void setRanking(List<Player> ranking) {
            this.ranking = new ArrayList<>(ranking);
            repaint();
        }

        void play() {
            if (running != null) {
                running.stop();
            }
            progress = 0;
            running = Animations.animate(SEQUENCE_MILLIS, t -> {
                progress = t;
                repaint();
            }, () -> running = null);
        }

        /** For tests: shows the frame at {@code t} (0 to 1) of the sequence, without playing it. */
        void showFrame(double t) {
            progress = t;
        }

        /** How far the column of {@code rank} (0 = winner) has risen at {@code t}: 0 to 1, with a small overshoot. */
        static double rise(int rank, double t) {
            double p = window(t, RISE[rank][0], RISE[rank][1]);
            double c = 1.4;                                   // easeOutBack: it settles like a lift stopping
            return p <= 0 ? 0 : 1 + (c + 1) * Math.pow(p - 1, 3) + c * Math.pow(p - 1, 2);
        }

        /** How far the pawn of {@code rank} has dropped onto its column at {@code t}: 0 (not shown) to 1 (landed). */
        static double landing(int rank, double t) {
            return window(t, RISE[rank][1] - 0.02, RISE[rank][1] + 0.12);
        }

        /** The spotlight on the winner, 0 to 1. */
        static double spotlight(double t) {
            return Animations.easeInOut(window(t, 0.55, 0.9));
        }

        /** The crown coming down onto the winner, 0 to 1. */
        static double crown(double t) {
            return window(t, 0.72, 0.92);
        }

        private static double window(double t, double from, double to) {
            return Math.max(0, Math.min(1, (t - from) / (to - from)));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            int[] order = {1, 0, 2};
            int[] heights = {160, 122, 98};
            Color[] colors = {Theme.GOLD, Theme.SILVER, Theme.BRONZE};
            double colW = 190;
            double gap = 20;
            // Scaled down (never up) to the space the window gives, standing on the bottom edge, so the columns,
            // the pawns and the crown stay whole at the minimum window too (review of #177).
            double scale = Math.min(1, Math.min(getWidth() / (double) DESIGN_WIDTH,
                    getHeight() / (double) DESIGN_HEIGHT));
            g2.translate((getWidth() - DESIGN_WIDTH * scale) / 2, getHeight() - DESIGN_HEIGHT * scale);
            g2.scale(scale, scale);
            double startX = (DESIGN_WIDTH - (colW * 3 + gap * 2)) / 2;
            double base = DESIGN_HEIGHT - 4;
            double t = progress;
            if (!ranking.isEmpty() && spotlight(t) > 0) {
                paintSpotlight(g2, startX + colW + gap + colW / 2, base - heights[0], spotlight(t));
            }
            for (int slot = 0; slot < 3; slot++) {
                int rank = order[slot];
                if (rank >= ranking.size()) {
                    continue;
                }
                Player p = ranking.get(rank);
                double x = startX + slot * (colW + gap);
                double risen = rise(rank, t);
                if (risen <= 0) {
                    continue;
                }
                double h = heights[rank] * risen;
                double top = base - h;
                Color c = colors[rank];
                g2.setPaint(new GradientPaint(0, (float) top, Theme.mix(c, Color.WHITE, 0.25), 0, (float) base,
                        Theme.mix(c, Color.BLACK, 0.18)));
                g2.fill(new RoundRectangle2D.Double(x, top, colW, h + 14, 16, 16));
                g2.setFont(Theme.display(rank == 0 ? 46f : 38f));
                FontMetrics fm = g2.getFontMetrics();
                String num = String.valueOf(rank + 1);
                g2.setColor(new Color(255, 255, 255, 220));
                g2.drawString(num, (float) (x + colW / 2 - fm.stringWidth(num) / 2.0),
                        (float) (top + (h - 22) / 2 + fm.getAscent() * 0.36));

                double landed = landing(rank, t);
                if (landed <= 0) {
                    continue;
                }
                // The pawn falls onto its column (accelerating, like a dropped piece) and its name fades in.
                // The drop is never higher than the room above the pawn, so it does not start outside the podium.
                double rest = top - 64;
                double fall = (1 - landed * landed) * Math.min(90, Math.max(0, rest - PAWN_HEAD - MARGIN));
                double pawnY = rest - fall;
                java.awt.Composite before = g2.getComposite();
                g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.min(1, landed * 2.5)));
                BoardComponent.paintPawn(g2, x + colW / 2, pawnY, 25, p.color());
                g2.setComposite(before);
                if (rank == 0 && crown(t) > 0) {
                    double k = crown(t);
                    double crownY = top - 64 - 74;
                    double drop = (1 - k) * (1 - k) * Math.min(60, Math.max(0, crownY - MARGIN));
                    g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.min(1, k * 3)));
                    Icons.paint(g2, Icons.Type.CROWN, x + colW / 2 - 20, crownY - drop, 40, Theme.GOLD);
                    g2.setComposite(before);
                }
                g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) landed));
                g2.setFont(Theme.font(Font.BOLD, 18f));
                fm = g2.getFontMetrics();
                g2.setColor(Color.WHITE);
                String name = p.name();
                g2.drawString(name, (float) (x + colW / 2 - fm.stringWidth(name) / 2.0), (float) (top - 14));
                g2.setFont(Theme.font(Font.PLAIN, 13f));
                fm = g2.getFontMetrics();
                g2.setColor(new Color(30, 34, 60, 220));
                String place = placeLabel(rank) + "  •  " + p.color().label();
                g2.drawString(place, (float) (x + colW / 2 - fm.stringWidth(place) / 2.0), (float) (top + h - 12));
                g2.setComposite(before);
            }
            g2.dispose();
        }

        /**
         * A warm cone of light from above onto the winner's column, and a glow behind the winner. The cone is
         * drawn as several thin layers, widest first, so it is brightest in the middle and has soft edges.
         */
        private void paintSpotlight(Graphics2D g2, double cx, double columnTop, double strength) {
            int layers = 7;
            for (int k = layers; k >= 1; k--) {
                double top = 8 + k * 5;
                double bottom = 30 + k * 15;
                java.awt.geom.Path2D.Double cone = new java.awt.geom.Path2D.Double();
                cone.moveTo(cx - top, 0);
                cone.lineTo(cx + top, 0);
                cone.lineTo(cx + bottom, columnTop + 6);
                cone.lineTo(cx - bottom, columnTop + 6);
                cone.closePath();
                int a = (int) (strength * 16);
                g2.setPaint(new GradientPaint(0, 0, new Color(255, 230, 160, a / 4), 0, (float) columnTop,
                        new Color(255, 214, 120, a)));
                g2.fill(cone);
            }
            float r = 110;
            g2.setPaint(new java.awt.RadialGradientPaint((float) cx, (float) (columnTop - 64), r,
                    new float[] {0f, 0.45f, 1f}, new Color[] {new Color(255, 220, 130, (int) (strength * 120)),
                            new Color(255, 214, 120, (int) (strength * 45)), new Color(255, 214, 120, 0)}));
            g2.fill(new java.awt.geom.Ellipse2D.Double(cx - r, columnTop - 64 - r, 2 * r, 2 * r));
        }

        private static String placeLabel(int rank) {
            return switch (rank) {
                case 0 -> "1st place";
                case 1 -> "2nd place";
                default -> "3rd place";
            };
        }
    }
}
