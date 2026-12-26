package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.font.TextAttribute;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import View.components.Assets;
import View.components.Brand;
import View.components.CustomButton;
import View.components.Icons;
import View.components.OceanBackground;
import View.components.Theme;
import View.components.UiKit;
import Model.GameModel;

/**
 * Screen 1: main menu (FR-01, FR-02), Premium Ocean Edition.
 *
 * <p>The menu column stands on the left over the calm, dark side of the picture; the shark fills the rest.
 * The column always keeps its preferred width, so nothing is cut off on a small window or with large system
 * fonts (NFR-23, NFR-24).
 */
public class MainMenuView extends OceanBackground implements ScreenView {

    private static final int BUTTON_WIDTH = 390;

    private final CustomButton newGame;
    private final CustomButton history;
    private final CustomButton questions;
    private final CustomButton howToPlay;
    private final CustomButton exit;

    /** @param previewGame not shown any more; kept so that the controller stays as it is */
    public MainMenuView(GameModel previewGame) {
        super("menu", new BorderLayout());
        setFocus(0, 0.3);
        setBorder(BorderFactory.createEmptyBorder(22, 48, 18, 48));

        newGame = menuButton("New Game", Icons.Type.PLAY, CustomButton.Variant.HERO, "menu.newGame");
        newGame.setFont(Theme.brand(24f));
        howToPlay = menuButton("How to Play", Icons.Type.INFO, CustomButton.Variant.MENU, "menu.howToPlay");
        history = menuButton("Game History", Icons.Type.HISTORY, CustomButton.Variant.MENU, "menu.history");
        questions = menuButton("Question Management", Icons.Type.LOCK, CustomButton.Variant.MENU,
                "menu.questions");
        exit = menuButton("Exit", Icons.Type.EXIT, CustomButton.Variant.MENU, "menu.exit");
        // Every option opens its screen (FR-01, FR-02): Game History (T3-05), Question Management (T3-03, T3-04).
        history.setToolTipText("Completed games, newest first, with a level filter.");
        questions.setToolTipText("Administrator login: add, edit and delete the questions of the game.");
        // Bonus B12 (Rakan): the rules, the squares, the dice and the keys on one screen.
        howToPlay.setToolTipText("The goal, a turn, every square, the dice of each level and the keys.");

        JPanel holder = new JPanel(new GridBagLayout());
        holder.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.weightx = 1;
        c.weighty = 1;
        c.anchor = GridBagConstraints.WEST;
        holder.add(menuColumn(), c);
        add(holder, BorderLayout.CENTER);
        Assets.preload("setup", "level-easy", "level-medium", "level-hard", "portrait-hammerhead",
                "portrait-whale", "portrait-tiger", "portrait-white", "sea-easy", "sea-medium", "sea-hard", "yacht",
                "compass", "top-hammerhead", "top-whale", "top-tiger", "top-white", "tail-splash");
    }

    @Override
    protected void paintShade(Graphics2D g, int width, int height) {
        fade(g, height, 0, 235, (int) (width * 0.24), 215);
        fade(g, height, (int) (width * 0.24), 215, (int) (width * 0.52), 0);
    }

    private JComponent menuColumn() {
        // The width of this column is its minimum as well: the title, the subtitle and the option labels
        // must never be cut off or shortened to "...", however small the window is (FR-01).
        JPanel col = new JPanel() {
            @Override
            public Dimension getMinimumSize() {
                return new Dimension(getPreferredSize().width, super.getMinimumSize().height);
            }
        };
        col.setName("menu.column");
        col.setOpaque(false);
        col.setLayout(new BoxLayout(col, BoxLayout.Y_AXIS));
        col.add(left(new Logo()));
        col.add(gap(8));
        Font eyebrowFont = Theme.font(Font.BOLD, 13f).deriveFont(Map.of(TextAttribute.TRACKING, 0.18f));
        JLabel eyebrow = UiKit.label("PREMIUM OCEAN EDITION", eyebrowFont, new Color(0x9FD8EE));
        eyebrow.setName("menu.eyebrow");
        col.add(left(eyebrow));
        col.add(gap(4));
        JLabel subtitle = UiKit.label("Learn Software Engineering While Playing", Theme.font(Font.PLAIN, 17f),
                Theme.TEXT_ON_DARK_MUTED);
        subtitle.setName("menu.subtitle");
        col.add(left(subtitle));
        col.add(gap(22));
        col.add(sized(newGame, 60));
        col.add(gap(14));
        for (JButton b : new JButton[] {howToPlay, history, questions}) {
            col.add(sized(b, 52));
            col.add(gap(4));
        }
        col.add(gap(14));
        col.add(sized(exit, 54));
        return col;
    }

    private static JComponent sized(JButton b, int height) {
        b.setAlignmentX(Component.LEFT_ALIGNMENT);
        b.setMaximumSize(new Dimension(BUTTON_WIDTH, height));
        b.setPreferredSize(new Dimension(BUTTON_WIDTH, height));
        return b;
    }

    /**
     * Vertical space that may be squeezed when the window is short. A rigid area would keep its height and
     * push the Exit button past the bottom edge; this one gives its space up before the buttons shrink.
     */
    private static Component gap(int height) {
        return new Box.Filler(new Dimension(0, 0), new Dimension(0, height), new Dimension(0, height));
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static CustomButton menuButton(String text, Icons.Type icon, CustomButton.Variant variant, String name) {
        boolean main = variant == CustomButton.Variant.HERO;
        CustomButton b = new CustomButton(text, Icons.get(icon, 22, main ? Theme.NAVY : Color.WHITE), variant);
        b.setName(name);
        b.setFont(Theme.font(Font.BOLD, 17f));
        b.setIconTextGap(14);
        b.setHorizontalAlignment(SwingConstants.LEFT);
        b.setBorder(BorderFactory.createEmptyBorder(8, main ? 30 : 16, 8, 16));
        return b;
    }

    public void setActions(Runnable onNewGame, Runnable onHistory, Runnable onQuestions, Runnable onExit) {
        newGame.addActionListener(e -> onNewGame.run());
        history.addActionListener(e -> onHistory.run());
        questions.addActionListener(e -> onQuestions.run());
        exit.addActionListener(e -> onExit.run());
    }

    /** @param onHowToPlay what the How to Play option does (bonus B12) */
    public void setHowToPlayAction(Runnable onHowToPlay) {
        howToPlay.addActionListener(e -> onHowToPlay.run());
    }

    @Override
    public JButton defaultButton() {
        return newGame;
    }

    /** The SHARKS logo; its size is also its minimum, so it is never cut off (FR-01, NFR-23). */
    private static final class Logo extends JLabel {
        private static final Dimension SIZE = new Dimension(430, 150);

        Logo() {
            setName("menu.title");
            setPreferredSize(SIZE);
            setMinimumSize(SIZE);
            setMaximumSize(SIZE);
            getAccessibleContext().setAccessibleName("SHARKS Educational Ludo");
        }

        @Override
        protected void paintComponent(Graphics g) {
            Brand.paintLogo((Graphics2D) g, 330, getHeight(), "EDUCATIONAL LUDO");
        }
    }
}
