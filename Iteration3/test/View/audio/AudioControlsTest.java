package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.components.Animations;

/** Bonus B22: the Sound Settings sliders and switch (the button tick is in {@code VisualEventsTest}). Owner: Rakan Ziyan. */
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
