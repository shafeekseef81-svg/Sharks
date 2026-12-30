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

import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.OverlayLayout;
import javax.swing.SwingConstants;

import View.components.Animations;
import View.components.Brand;
import View.components.Confetti;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.OceanBackground;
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
    /** The winner's scene; the results stand on its calm right half. */
    private final OceanBackground content = new OceanBackground(null, new BorderLayout()) {
        @Override
        protected void paintShade(Graphics2D g, int width, int height) {
            int from = (int) (width * 0.47);
            int to = (int) (width * 0.57);
            fade(g, height, from, 0, to, 205);
            fade(g, height, to, 205, width, 205);
            g.translate(24, 8);
            Brand.paintLogo(g, 190, 84, "EDUCATIONAL LUDO");
            g.translate(-24, -8);
        }
    };
    private final JLabel title = UiKit.label("Game Completed!", Theme.brand(40f), Color.WHITE);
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
            CustomButton.Variant.OUTLINE);
    private final CustomButton menu = new CustomButton("Main Menu", Icons.get(Icons.Type.BACK, 18, Color.WHITE),
            CustomButton.Variant.OUTLINE);
    private final CustomButton watch = new CustomButton("Watch Replay", Icons.get(Icons.Type.EYE, 18, Theme.NAVY),
            CustomButton.Variant.HERO);
    /** B17: true when the screen is shown again after the replay. */
    private boolean keep;

    public GameResultsView() {
        setLayout(new OverlayLayout(this));
        content.setFocus(0, 0.3);
        content.setBorder(new javax.swing.border.EmptyBorder(16, 0, 16, 0) {
            @Override
            public java.awt.Insets getBorderInsets(java.awt.Component c) {
                return new java.awt.Insets(16, (int) (c.getWidth() * 0.50), 16, 24);
            }

            @Override
            public java.awt.Insets getBorderInsets(java.awt.Component c, java.awt.Insets insets) {
                insets.set(16, (int) (c.getWidth() * 0.50), 16, 24);
                return insets;
            }
        });

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(center(UiKit.label("VICTORY", Theme.brand(20f), Theme.SHARK_YELLOW)));
        top.add(UiKit.vgap(2));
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
        JPanel buttons = new JPanel(new java.awt.GridBagLayout());
        buttons.setOpaque(false);
        playAgain.setName("results.playAgain");
        menu.setName("results.menu");
        playAgain.setPreferredSize(new Dimension(194, 46));
        menu.setPreferredSize(new Dimension(194, 46));
        watch.setFont(Theme.brand(20f));
        watch.setName("results.replay");
        watch.setPreferredSize(new Dimension(400, 52));
        watch.setVisible(false);
        watch.getInputMap(WHEN_FOCUSED).put(javax.swing.KeyStroke.getKeyStroke("ENTER"), "press.enter");
        watch.getActionMap().put("press.enter", new javax.swing.AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                watch.doClick();
            }
        });
        // Watch Replay has the upper line to itself; the order of the three stays the keyboard order.
        java.awt.GridBagConstraints g = new java.awt.GridBagConstraints();
        g.gridy = 1;
        g.gridx = 0;
        g.insets = new java.awt.Insets(10, 0, 0, 12);
        buttons.add(playAgain, g);
        g.gridy = 0;
        g.gridwidth = 2;
        g.insets = new java.awt.Insets(0, 0, 0, 0);
        buttons.add(watch, g);
        g.gridy = 1;
        g.gridx = 1;
        g.gridwidth = 1;
        g.insets = new java.awt.Insets(10, 0, 0, 0);
        buttons.add(menu, g);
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
        if (!ranking.isEmpty()) {
            showWinner(ranking.get(0));
        }
        extraPlaces.removeAll();
        for (int i = 3; i < ranking.size(); i++) {
            Player p = ranking.get(i);
            CustomPanel card = new CustomPanel(new BorderLayout(12, 0), CustomPanel.Style.GLASS);
            card.setPadding(5, 10, 5, 22);
            card.setOutline(new Color(0x8FA2BC));
            card.add(new JLabel(new MedallionIcon(p.color(), 44)), BorderLayout.WEST);
            card.add(UiKit.label(UiKit.ltr((i + 1) + "th place  •  " + p.name() + "  (" + p.color().label() + ")"),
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

    /** The winner's shark fills the screen and the title names them; a long name gets smaller letters. */
    private void showWinner(Player winner) {
        content.setImage("win-" + Brand.shark(winner.color()));
        String text = winner.name() + " wins!";
        float wide = title.getFontMetrics(Theme.brand(40f)).stringWidth(text);
        title.setFont(Theme.brandFor(text, Math.min(40f, 40f * 420 / Math.max(1, wide))));
        title.setText(UiKit.ltr(text));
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
        View.components.VisualEvents.fire(View.components.VisualEvents.Type.MATCH_WON);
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

    /** A shark medallion as the icon of a label. */
    private record MedallionIcon(Model.PlayerColor color, int size) implements javax.swing.Icon {
        @Override
        public void paintIcon(java.awt.Component c, Graphics g, int x, int y) {
            Brand.paintMedallion((Graphics2D) g, color, x + size / 2.0, y + size / 2.0, size / 2.0 - 3);
        }

        @Override
        public int getIconWidth() {
            return size;
        }

        @Override
        public int getIconHeight() {
            return size;
        }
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

        /** How far the shark of {@code rank} has dropped onto its pedestal at {@code t}: 0 (not shown) to 1 (landed). */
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
            int[] heights = {128, 98, 78};
            double colW = 196;
            double gap = 16;
            // Scaled down (never up) to the space the window gives, standing on the bottom edge, so the columns,
            // the sharks and the crown stay whole at the minimum window too (review of #177).
            double scale = Math.min(1, Math.min(getWidth() / (double) DESIGN_WIDTH,
                    getHeight() / (double) DESIGN_HEIGHT));
            g2.translate((getWidth() - DESIGN_WIDTH * scale) / 2, getHeight() - DESIGN_HEIGHT * scale);
            g2.scale(scale, scale);
            double startX = (DESIGN_WIDTH - (colW * 3 + gap * 2)) / 2;
            double base = DESIGN_HEIGHT - 30;       // the room under it holds the reflections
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
                paintPedestal(g2, rank, x, top, colW, base);

                double landed = landing(rank, t);
                if (landed <= 0) {
                    continue;
                }
                // The shark drops onto its pedestal (accelerating, like a dropped piece) and its name fades in.
                // The drop is never higher than the room above it, so it does not start outside the podium.
                double r = rank == 0 ? 55 : 43;
                double rest = top - r - 8;
                double fall = (1 - landed * landed) * Math.min(70, Math.max(0, rest - r - MARGIN - 3));
                java.awt.Composite before = g2.getComposite();
                g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.min(1, landed * 2.5)));
                Brand.paintMedallion(g2, p.color(), x + colW / 2, rest - fall, r);
                if (rank == 0 && crown(t) > 0) {
                    double k = crown(t);
                    double crownY = rest - r - 36;
                    double drop = (1 - k) * (1 - k) * Math.max(0, crownY - MARGIN);
                    g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) Math.min(1, k * 3)));
                    Icons.paint(g2, Icons.Type.CROWN, x + colW / 2 - 18, crownY - drop, 36, Theme.GOLD);
                }
                g2.setComposite(java.awt.AlphaComposite.SrcOver.derive((float) landed));
                // The medal turns face up as its shark lands.
                double turn = Math.max(0.05, Math.abs(Math.cos((1 - window(t, RISE[rank][1], RISE[rank][1] + 0.22))
                        * Math.PI * 1.5)));
                Graphics2D medal = (Graphics2D) g2.create();
                medal.translate(x + 24, 0);
                medal.scale(turn, 1);
                paintRankMedal(medal, rank, 0, top - 26);        // above the block, clear of the name
                medal.dispose();
                paintSplash(g2, x + colW / 2, top, r, window(t, RISE[rank][1] + 0.08, RISE[rank][1] + 0.34));
                if (rank == 0) {
                    paintGleam(g2, x, top, colW, base, window(t, 0.76, 1.0));
                }
                g2.setFont(nameFont(g2, p.name(), rank == 0 ? 22f : 19f, colW - 14));
                drawCentred(g2, p.name(), x + colW / 2, top + 32, Theme.NAVY);
                g2.setFont(Theme.font(Font.BOLD, 17f));
                drawCentred(g2, placeLabel(rank) + "  •  " + p.color().label(), x + colW / 2, top + 54, Theme.NAVY);
                g2.setComposite(before);
            }
            g2.dispose();
        }

        /** Water thrown up where a shark lands on its pedestal; gone again at the end of its window. */
        private static void paintSplash(Graphics2D g2, double cx, double y, double r, double age) {
            if (age <= 0 || age >= 1) {
                return;
            }
            for (int i = 0; i < 22; i++) {
                double side = (i - 10.5) / 10.5;
                double reach = r * (0.9 + 0.5 * ((i * 7) % 5) / 4.0);
                double x = cx + side * (r * 0.7 + reach * age);
                double up = Math.sin(age * Math.PI) * reach * (1 - 0.6 * Math.abs(side));
                double size = 3 + (i * 3) % 4;
                g2.setColor(new Color(225, 244, 255, (int) (220 * (1 - age))));
                g2.fill(new java.awt.geom.Ellipse2D.Double(x - size / 2, y - up - size / 2, size, size));
            }
        }

        /** A band of light that crosses the winner's pedestal once. */
        private static void paintGleam(Graphics2D g2, double x, double top, double width, double base, double age) {
            if (age <= 0 || age >= 1) {
                return;
            }
            Graphics2D g = (Graphics2D) g2.create();
            g.clip(new RoundRectangle2D.Double(x, top, width, base - top, 10, 10));
            double at = x - 50 + (width + 100) * age;
            g.setPaint(new java.awt.LinearGradientPaint((float) at - 30, 0, (float) at + 30, 0,
                    new float[] {0f, 0.5f, 1f}, new Color[] {new Color(255, 255, 255, 0),
                            new Color(255, 255, 255, 170), new Color(255, 255, 255, 0)}));
            g.fill(new java.awt.geom.Rectangle2D.Double(at - 30, top, 60, base - top));
            g.dispose();
        }

        /** The name's font, made smaller until the name fits its block. */
        static Font nameFont(Graphics2D g, String name, float size, double room) {
            while (size > 11f && g.getFontMetrics(Theme.brandFor(name, size)).stringWidth(name) > room) {
                size -= 0.5f;
            }
            return Theme.brandFor(name, size);
        }

        private static void drawCentred(Graphics2D g2, String text, double cx, double baseline, Color color) {
            FontMetrics fm = g2.getFontMetrics();
            g2.setColor(color);
            g2.drawString(text, (float) (cx - fm.stringWidth(text) / 2.0), (float) baseline);
        }

        /** Gold, silver and bronze: light, middle and shadow of each metal. */
        private static final Color[][] METAL = {
            {new Color(0xFFF1B8), new Color(0xE9B93F), new Color(0xA97B16)},
            {new Color(0xF4F8FD), new Color(0xB9C6D6), new Color(0x7C8CA2)},
            {new Color(0xFFD9B5), new Color(0xD58F55), new Color(0x93572B)},
        };

        /** A brushed metal block with a bright top edge, standing on wet deck that mirrors it. */
        private static void paintPedestal(Graphics2D g2, int rank, double x, double top, double width, double base) {
            Color[] m = METAL[rank];
            float[] at = {0f, 0.18f, 0.45f, 0.78f, 1f};
            Color[] brushed = {m[2], m[0], m[1], m[0], m[2]};
            java.awt.LinearGradientPaint metal = new java.awt.LinearGradientPaint((float) x, 0,
                    (float) (x + width), 0, at, brushed);
            RoundRectangle2D block = new RoundRectangle2D.Double(x, top, width, base - top, 10, 10);
            g2.setPaint(metal);
            g2.fill(block);
            g2.setPaint(new GradientPaint(0, (float) top, new Color(255, 255, 255, 40), 0, (float) base,
                    new Color(4, 18, 38, 110)));
            g2.fill(block);
            g2.setColor(new Color(255, 255, 255, 220));
            g2.fill(new RoundRectangle2D.Double(x + 4, top + 1.5, width - 8, 3, 3, 3));
            g2.setPaint(new GradientPaint(0, (float) base, Theme.alpha(m[1], 95), 0, (float) base + 26,
                    Theme.alpha(m[1], 0)));
            g2.fill(new java.awt.geom.Rectangle2D.Double(x + 3, base + 2, width - 6, 26));
        }

        /** A round medal with the rank, on a short ribbon. */
        private static void paintRankMedal(Graphics2D g2, int rank, double cx, double cy) {
            Color[] m = METAL[Math.min(rank, 2)];
            java.awt.geom.Path2D.Double ribbon = new java.awt.geom.Path2D.Double();
            ribbon.moveTo(cx - 10, cy);
            ribbon.lineTo(cx + 10, cy);
            ribbon.lineTo(cx + 12, cy + 27);
            ribbon.lineTo(cx, cy + 20);
            ribbon.lineTo(cx - 12, cy + 27);
            ribbon.closePath();
            g2.setColor(Theme.NAVY);
            g2.fill(ribbon);
            g2.setPaint(new GradientPaint((float) cx - 16, (float) cy - 16, m[0], (float) cx + 16, (float) cy + 16,
                    m[2]));
            g2.fill(new java.awt.geom.Ellipse2D.Double(cx - 16, cy - 16, 32, 32));
            g2.setColor(Theme.NAVY);
            g2.setStroke(new java.awt.BasicStroke(1.4f));
            g2.draw(new java.awt.geom.Ellipse2D.Double(cx - 12, cy - 12, 24, 24));
            g2.setFont(Theme.brand(19f));
            drawCentred(g2, String.valueOf(rank + 1), cx - 1, cy + 7, Theme.NAVY);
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
