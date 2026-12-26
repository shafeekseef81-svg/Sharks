package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.List;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.components.Animations;

/** Bonus B22: the button tick and the Sound Settings sliders. Owner: Rakan Ziyan. */
class AudioControlsTest {

    @BeforeEach
    void instant() {
        Animations.instant = true;
        AudioDirector.shared().takeRequested();
    }

    @AfterEach
    void reset() {
        Animations.instant = false;
    }

    private static MouseEvent mouse(java.awt.Component c, int id, int x, int y, int button) {
        int mask = button == MouseEvent.BUTTON1 ? InputEvent.BUTTON1_DOWN_MASK : InputEvent.BUTTON3_DOWN_MASK;
        return new MouseEvent(c, id, 0, id == MouseEvent.MOUSE_RELEASED ? 0 : mask, x, y, 1, false, button);
    }

    @Test
    @DisplayName("B22: a left click released on an enabled button ticks; anything else does not")
    void buttonPresses() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JButton button = new JButton("Roll");
            button.setSize(100, 30);
            assertTrue(ButtonSounds.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON1)));
            assertFalse(ButtonSounds.isPress(mouse(button, MouseEvent.MOUSE_PRESSED, 10, 10, MouseEvent.BUTTON1)),
                    "on release, like the click itself");
            assertFalse(ButtonSounds.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON3)));
            assertFalse(ButtonSounds.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 150, 10, MouseEvent.BUTTON1)),
                    "dragged off the button: no click");
            JLabel label = new JLabel("text");
            label.setSize(100, 30);
            assertFalse(ButtonSounds.isPress(mouse(label, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON1)));
            button.setEnabled(false);
            assertFalse(ButtonSounds.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON1)));
            button.setEnabled(true);
            ButtonSounds.listener().eventDispatched(mouse(button, MouseEvent.MOUSE_RELEASED, 5, 5, MouseEvent.BUTTON1));
        });
        assertEquals(List.of("effect BUTTON"), AudioDirector.shared().takeRequested());
    }

    @Test
    @DisplayName("B22: the sliders change the settings at once; letting go of the effects slider plays a sample")
    void slidersAndSwitch() throws Exception {
        AudioSettings settings = new AudioSettings(null, () -> false);
        AudioDirector director = new AudioDirector(AudioEngine.offline(), new AudioLibrary(path -> null), settings,
                () -> false);
        SwingUtilities.invokeAndWait(() -> {
            AudioSettingsPanel panel = new AudioSettingsPanel(director);
            for (AudioSettings.Volume v : AudioSettings.Volume.values()) {
                assertEquals(v.byDefault(), panel.slider(v).getValue(), v.toString());
            }
            panel.slider(AudioSettings.Volume.MUSIC).setValueIsAdjusting(true);
            panel.slider(AudioSettings.Volume.MUSIC).setValue(25);
            assertEquals(25, settings.get(AudioSettings.Volume.MUSIC), "heard while dragging");
            panel.slider(AudioSettings.Volume.MUSIC).setValueIsAdjusting(false);
            assertEquals(List.of(), director.takeRequested());
            panel.slider(AudioSettings.Volume.SFX).setValue(40);
            assertEquals(List.of("effect TURN"), director.takeRequested());
            panel.soundSwitch().doClick();
            assertTrue(settings.muted());
            panel.soundSwitch().doClick();
            assertFalse(settings.muted());
        });
    }
}
