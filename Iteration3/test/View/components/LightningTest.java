package View.components;

import Model.Difficulty;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The board announces each flash once, so that the thunder follows it (bonus B22). */
class LightningTest {

    @Test
    void onlyAHardBoardHasFlashesAndEachHasOneNumber() {
        Set<Long> flashes = new HashSet<>();
        for (long millis = 0; millis < 3L * OceanWeather.LIGHTNING_EVERY; millis += 30) {
            long flash = OceanWeather.flashAt(Difficulty.HARD, millis);
            if (flash >= 0) {
                flashes.add(flash);
            }
            assertEquals(-1, OceanWeather.flashAt(Difficulty.EASY, millis));
            assertEquals(-1, OceanWeather.flashAt(Difficulty.MEDIUM, millis));
        }
        assertEquals(Set.of(0L, 1L, 2L), flashes);
    }
}
