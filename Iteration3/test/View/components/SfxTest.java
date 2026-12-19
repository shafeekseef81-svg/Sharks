package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.DieType;

/** Bonus B8 (Tabletop Reef): synthesised game sounds, silent in tests, never blocking. */
class SfxTest {

    @AfterEach
    void reset() {
        Animations.instant = false;
        Sfx.setMuted(false);
        Sfx.takeRequested();
    }

    @Test
    @DisplayName("B8: every sound is made in code, short (the fanfare under 1.6 s), and not too loud")
    void everySoundIsShortAndInRange() {
        for (Sfx.Sound sound : Sfx.Sound.values()) {
            float[] s = Sfx.synthesise(sound);
            assertTrue(s.length > 0, sound + " is empty");
            // In-game sounds stay under a second, so they never trail behind the action; the fanfare plays
            // over the results screen and may ring a little longer.
            double limit = sound == Sfx.Sound.VICTORY ? 1.6 : 1.0;
            assertTrue(s.length / 44_100.0 <= limit, sound + " lasts longer than " + limit + " s");
            float peak = 0;
            for (float v : s) {
                peak = Math.max(peak, Math.abs(v));
            }
            assertTrue(peak > 0.05, sound + " is inaudible");
            assertTrue(peak <= 1.5, sound + " peaks at " + peak + " (the mixer limits softly above 1)");
        }
    }

    @Test
    @DisplayName("B8: tests and instant mode are silent; muting is the player's choice")
    void silentInTestsAndWhenMuted() {
        Animations.instant = true;
        assertFalse(Sfx.audible(), "instant mode (the tests) never makes a sound");
        Animations.instant = false;
        Sfx.setMuted(true);
        assertFalse(Sfx.audible());
        assertTrue(Sfx.isMuted());
    }

    @Test
    @DisplayName("B8: a die roll asks for the roll sound once, for the regular die only")
    void aRollSoundsOnce() throws Exception {
        Animations.instant = true;
        Sfx.takeRequested();
        javax.swing.SwingUtilities.invokeAndWait(() -> {
            new DiceComponent(DieType.REGULAR, 60).roll(3, () -> { });
            new DiceComponent(DieType.BOOST, 60).roll(2, () -> { });
        });
        assertEquals(List.of(Sfx.Sound.ROLL), Sfx.takeRequested());
    }
}
