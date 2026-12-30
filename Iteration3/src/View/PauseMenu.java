package View;

import View.ocean.OceanButton;
import View.ocean.OceanStyle;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Objects;

import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.Icons;
import View.components.Sfx;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;

/**
 * Bonus B13: the card shown over the board while a game is paused (Esc or the pause button).
 *
 * <p>It offers Resume, How to Play, a Sound switch and Main Menu. The card only reports what was chosen; the
 * game controller stops and restarts the game clock, and leaving the game still asks for a confirmation and
 * saves nothing, like the Main Menu button of the board (FR-03). Resume is the first button and Enter presses
 * it.
 *
 * <p>Bonus B22 adds Sound Settings under How to Play, when the controller gives it an action: the volumes of
 * the music, the ambience and the effects.
 *
 * <p>Owner: Rakan Ziyan (Assignment 7 bonus B13).
 */
public class PauseMenu extends CustomPanel {

    private final CustomButton resume = new OceanButton("Resume", Icons.Type.PLAY, OceanButton.Kind.GOLD);
    private final CustomButton rules = new OceanButton("How to Play", Icons.Type.INFO, OceanButton.Kind.GLASS);
    private final CustomButton leave = new OceanButton("Main Menu", Icons.Type.BACK, OceanButton.Kind.GLASS);
    private final CustomButton soundSettings = new OceanButton("Sound Settings", Icons.Type.LIST,
            OceanButton.Kind.GLASS);
    private Runnable onSoundSettings;
    private final JPanel buttons = new JPanel(new GridLayout(0, 1, 0, 10));
    private final ToggleChip sound = new ToggleChip("Sound", true);
    private final JLabel time = UiKit.label(" ", Theme.font(Font.PLAIN, 14.5f), OceanStyle.MUTED);

    /**
     * @param elapsed the game time when the game was paused, as HH:MM:SS
     * @param onResume   go on playing
     * @param onRules    show the rules over the game
     * @param onLeave    leave the game (the controller asks for a confirmation first)
     */
    public PauseMenu(String elapsed, Runnable onResume, Runnable onRules, Runnable onLeave) {
        super(new BorderLayout(0, 18), Style.CARD);
        setName("pause.card");
        setPadding(24, 26, 22, 26);
        Objects.requireNonNull(onResume, "onResume");
        Objects.requireNonNull(onRules, "onRules");
        Objects.requireNonNull(onLeave, "onLeave");

        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        top.add(new ConfirmDialog.IconBadge(Icons.Type.CLOCK, OceanStyle.GOLD), BorderLayout.WEST);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel title = UiKit.label("Game paused", OceanStyle.title(22f), OceanStyle.TEXT);
        title.setName("pause.title");
        texts.add(title);
        texts.add(UiKit.vgap(6));
        time.setName("pause.time");
        setElapsed(elapsed);
        texts.add(time);
        top.add(texts, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        buttons.setOpaque(false);
        resume.setName("pause.resume");
        rules.setName("pause.rules");
        leave.setName("pause.leave");
        resume.addActionListener(e -> onResume.run());
        rules.addActionListener(e -> onRules.run());
        leave.addActionListener(e -> onLeave.run());
        soundSettings.setName("pause.soundSettings");
        soundSettings.addActionListener(e -> {
            if (onSoundSettings != null) {
                onSoundSettings.run();
            }
        });
        buttons.add(resume);
        buttons.add(rules);
        buttons.add(leave);
        add(buttons, BorderLayout.CENTER);

        JPanel bottom = new JPanel(new BorderLayout(10, 0));
        bottom.setOpaque(false);
        bottom.add(UiKit.label("Esc also resumes the game.", Theme.font(Font.PLAIN, 13f), OceanStyle.MUTED),
                BorderLayout.CENTER);
        // The same switch as the one on the board (B8): it only changes whether the game makes sounds.
        sound.setSelectedColor(OceanStyle.GOLD);
        sound.setName("pause.sound");
        sound.setSelected(!Sfx.isMuted());
        sound.setToolTipText("Game sounds on or off");
        sound.getAccessibleContext().setAccessibleName("Game sounds");
        sound.addActionListener(e -> Sfx.setMuted(!sound.isSelected()));
        bottom.add(sound, BorderLayout.EAST);
        add(bottom, BorderLayout.SOUTH);

        // Enter presses the focused button, as on ConfirmDialog (#195). Resume is the first button, so it has
        // the focus when the menu opens and Enter alone goes on playing (Mohamed's review on #192).
        pressOnEnter(resume);
        pressOnEnter(rules);
        pressOnEnter(leave);
        pressOnEnter(soundSettings);
        pressOnEnter(sound);
    }

    /** The ocean glass of the other screens, in place of the old white card. */
    @Override
    protected void paintComponent(java.awt.Graphics g) {
        View.ocean.GlassPanel.paintGlass(g, this, true, null, null);
    }

    /** B22: shows Sound Settings under How to Play, which runs {@code action} (null removes it again). */
    public void setSoundSettingsAction(Runnable action) {
        onSoundSettings = action;
        buttons.remove(soundSettings);                      // a grid keeps a row even for a hidden button
        if (action != null) {
            buttons.add(soundSettings, 2);
        }
        buttons.revalidate();
    }

    public CustomButton soundSettingsButton() {
        return soundSettings;
    }

    /** @param elapsed the game time when the game was paused, as HH:MM:SS */
    public final void setElapsed(String elapsed) {
        time.setText("The game clock stopped at " + elapsed + ".");
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(400, super.getPreferredSize().height);
    }

    /** Enter presses this button while it has the focus, on every look and feel, as Space does. */
    static void pressOnEnter(AbstractButton button) {
        button.getInputMap(WHEN_FOCUSED).put(KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, 0), "press.enter");
        button.getActionMap().put("press.enter", new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                button.doClick();
            }
        });
    }

    public CustomButton resumeButton() {
        return resume;
    }

    public ToggleChip soundSwitch() {
        return sound;
    }

    /**
     * The rules of B12 in a dark card with a Back button, shown over the paused game.
     *
     * @param onBack closes the card and returns to the pause menu
     * @return the card
     */
    public static JComponent rulesCard(Runnable onBack) {
        CustomPanel card = new CustomPanel(new BorderLayout(0, 14), Style.SOLID);
        card.setName("pause.rulesCard");
        card.setFill(OceanStyle.NAVY);
        card.setPadding(18, 20, 18, 20);
        CustomButton back = new OceanButton("Back", Icons.Type.BACK, OceanButton.Kind.GLASS);
        back.setName("pause.rulesBack");
        back.addActionListener(e -> onBack.run());
        pressOnEnter(back);
        JComponent header = UiKit.header(back, "How to Play", "The game stays paused while you read", null);
        card.add(header, BorderLayout.NORTH);
        JComponent rules = HowToPlayView.rulesContent();
        rules.setBorder(BorderFactory.createEmptyBorder());
        rules.setAlignmentX(Component.LEFT_ALIGNMENT);
        card.add(rules, BorderLayout.CENTER);
        return card;
    }
}
