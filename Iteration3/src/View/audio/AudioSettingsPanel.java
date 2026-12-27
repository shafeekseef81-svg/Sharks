package View.audio;

import View.ocean.OceanSliderUI;
import View.ocean.OceanButton;
import View.ocean.OceanStyle;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.EnumMap;
import java.util.Map;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;

import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.Icons;
import View.components.Theme;
import View.components.ToggleChip;
import View.components.UiKit;

/**
 * Bonus B22: the sound settings: a slider for the master, music, ambience and effects volumes (0-100) and the
 * Sound switch. Changes are heard at once and kept when a slider is let go. It has no background of its own, so
 * it fits on the dark cards; {@link #card} wraps it with a title and a Back button for the pause menu, and a
 * settings screen can place the panel itself. It reads and changes only the director's {@link AudioSettings}.
 *
 * <p>Owner: Rakan Ziyan.
 */
public class AudioSettingsPanel extends JPanel {

    private static final Map<AudioSettings.Volume, String> LABELS = Map.of(
            AudioSettings.Volume.MASTER, "Master",
            AudioSettings.Volume.MUSIC, "Music",
            AudioSettings.Volume.AMBIENCE, "Ocean ambience",
            AudioSettings.Volume.SFX, "Sound effects");

    private final AudioDirector director;
    private final AudioSettings settings;
    private final Map<AudioSettings.Volume, JSlider> sliders = new EnumMap<>(AudioSettings.Volume.class);
    private final ToggleChip sound = new ToggleChip("Sound", true);

    /** @param director whose settings the sliders change, and who plays the sample of the effects volume */
    public AudioSettingsPanel(AudioDirector director) {
        super(new GridBagLayout());
        this.director = director;
        this.settings = director.settings();
        setOpaque(false);
        setName("audio.settings");
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 0, 6, 12);
        c.anchor = GridBagConstraints.WEST;
        int row = 0;
        for (AudioSettings.Volume volume : AudioSettings.Volume.values()) {
            JLabel name = UiKit.label(LABELS.get(volume), Theme.font(Font.BOLD, 14f), OceanStyle.TEXT);
            JSlider slider = new JSlider(0, 100, settings.get(volume));
            JLabel value = UiKit.label(Integer.toString(settings.get(volume)), Theme.font(Font.PLAIN, 14f),
                    OceanStyle.MUTED);
            value.setPreferredSize(new Dimension(34, value.getPreferredSize().height));
            slider.setUI(new OceanSliderUI(slider));
            slider.setName("audio." + volume.key());
            slider.setOpaque(false);
            slider.setFocusable(true);
            slider.getAccessibleContext().setAccessibleName(LABELS.get(volume) + " volume");
            name.setLabelFor(slider);
            slider.addChangeListener(e -> {
                settings.set(volume, slider.getValue());
                value.setText(Integer.toString(slider.getValue()));
                if (!slider.getValueIsAdjusting()) {
                    settings.save();
                    if (volume == AudioSettings.Volume.SFX) {
                        director.effect(SoundEffect.TURN);  // a sample of the new effects volume
                    }
                }
            });
            sliders.put(volume, slider);
            c.gridy = row++;
            c.gridx = 0;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            add(name, c);
            c.gridx = 1;
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            add(slider, c);
            c.gridx = 2;
            c.weightx = 0;
            c.fill = GridBagConstraints.NONE;
            add(value, c);
        }
        sound.setSelectedColor(OceanStyle.GOLD);
        sound.setName("audio.sound");
        sound.setSelected(!settings.muted());
        sound.setToolTipText("All sound on or off (M during a game)");
        sound.getAccessibleContext().setAccessibleName("All sound");
        sound.addActionListener(e -> settings.setMuted(!sound.isSelected()));
        c.gridy = row;
        c.gridx = 0;
        c.gridwidth = 3;
        c.insets = new Insets(10, 0, 0, 0);
        add(sound, c);
    }

    /** @return the slider of {@code volume} */
    public JSlider slider(AudioSettings.Volume volume) {
        return sliders.get(volume);
    }

    public ToggleChip soundSwitch() {
        return sound;
    }

    public AudioSettings settings() {
        return settings;
    }

    @Override
    public Dimension getPreferredSize() {
        Dimension d = super.getPreferredSize();
        return new Dimension(Math.max(420, d.width), d.height);
    }

    /**
     * The panel in a dark card with a Back button, for the pause menu.
     *
     * @param onBack closes the card
     */
    public static JComponent card(AudioDirector director, Runnable onBack) {
        CustomPanel card = new CustomPanel(new BorderLayout(0, 14), CustomPanel.Style.SOLID);
        card.setName("audio.card");
        card.setFill(OceanStyle.NAVY);
        card.setPadding(18, 22, 20, 22);
        CustomButton back = new OceanButton("Back", Icons.Type.BACK, OceanButton.Kind.GLASS);
        back.setName("audio.back");
        back.addActionListener(e -> onBack.run());
        card.add(UiKit.header(back, "Sound Settings", "Music, ocean ambience and effects", null), BorderLayout.NORTH);
        card.add(new AudioSettingsPanel(director), BorderLayout.CENTER);
        return card;
    }
}
