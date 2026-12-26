package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.audio.AudioDirector;
import View.audio.AudioSettings;

/**
 * Bonus B22: B8's {@code Sfx.play} calls are kept and now play the recorded effects through the audio system,
 * once each, with no second sound line. Owner: Rakan Ziyan.
 */
class SfxRecordedTest {

    private boolean wasMuted;

    @BeforeEach
    void setUp() {
        Animations.instant = true;                          // nothing heard, nothing saved; requests recorded
        wasMuted = Sfx.isMuted();
        Sfx.takeRequested();
        VisualEvents.takeFired();
    }

    @AfterEach
    void tearDown() {
        Sfx.setMuted(wasMuted);
        Animations.instant = false;
    }

    @Test
    @DisplayName("B22: each B8 sound plays its recorded effect of the same name, once")
    void eachSoundPlaysItsRecordedEffect() {
        AudioDirector audio = AudioDirector.shared();
        for (Sfx.Sound sound : Sfx.Sound.values()) {
            assertEquals(sound.name(), sound.effect().name());
            audio.takeRequested();
            Sfx.play(sound);
            List<String> asked = audio.takeRequested();
            // One request each; "repeat" if another test played the same sound a moment ago (AudioDirectorTest).
            assertEquals(1, asked.size(), asked.toString());
            assertTrue(asked.get(0).equals("effect " + sound.effect())
                    || asked.get(0).equals("effect " + sound.effect() + " repeat"), asked.toString());
        }
        assertEquals(List.of(Sfx.Sound.values()), Sfx.takeRequested(), "B8's record of requests is unchanged");
        assertEquals(List.of(), VisualEvents.takeFired(), "a B8 sound is never also a visual moment");
    }

    @Test
    @DisplayName("B22: Sfx has no sound line of its own any more, so nothing is played twice")
    void noSecondSoundLine() {
        List<String> fields = new ArrayList<>();
        for (Field f : Sfx.class.getDeclaredFields()) {
            if (Modifier.isStatic(f.getModifiers())) {
                fields.add(f.getType().getName());
            }
        }
        assertFalse(fields.stream().anyMatch(t -> t.startsWith("javax.sound") || t.equals(Thread.class.getName())
                || t.contains("Queue")), fields.toString());
    }

    @Test
    @DisplayName("B22: the Sound switch mutes the whole audio system, and B8's sounds are still the fallback")
    void muteIsShared() {
        Sfx.setMuted(true);
        assertTrue(AudioSettings.shared().muted());
        assertFalse(Sfx.audible());
        Sfx.setMuted(false);
        assertFalse(AudioSettings.shared().muted());
        for (Sfx.Sound sound : Sfx.Sound.values()) {
            assertTrue(Sfx.synthesise(sound).length > 0, sound + " has a fallback");
        }
    }
}
