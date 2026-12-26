package View.audio;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicLong;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import View.components.Sfx;
import View.components.VisualEvents;

/**
 * Bonus B22: what the player hears where. The director runs on an engine without a device and short made-up
 * tracks, and the test renders the sound itself. Owner: Rakan Ziyan.
 */
class AudioDirectorTest {

    private AudioEngine engine;
    private AudioDirector director;
    private AudioSettings settings;
    private final AtomicBoolean enabled = new AtomicBoolean(true);
    /** The clock of the repeat rule, in nanoseconds; {@link #play} moves it on. */
    private final AtomicLong now = new AtomicLong(1_000_000_000L);

    /** Every track is a 1.5 s quiet tone in memory; "music-opening" is 3.0 s, longer than a music fade. */
    private static AudioLibrary library() {
        return new AudioLibrary(path -> {
            String name = path.substring(path.lastIndexOf('/') + 1).replace(".wav", "");
            double seconds = name.equals("music-opening") ? 3.0 : 1.5;
            float[] s = new float[(int) (AudioData.RATE * seconds)];
            for (int i = 0; i < s.length; i++) {
                s[i] = (float) (0.05 * Math.sin(2 * Math.PI * 220 * i / AudioData.RATE));
            }
            try {
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                WavFile.writePcm(PcmData.ofMono(name, s), out);
                return new ByteArrayInputStream(out.toByteArray());
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        });
    }

    @BeforeEach
    void setUp() {
        engine = AudioEngine.offline();
        settings = new AudioSettings(null, () -> false);
        director = new AudioDirector(engine, library(), settings, enabled::get);
        director.clock(now::get);
    }

    @AfterEach
    void tearDown() {
        director.scene(AudioDirector.Scene.MENU);           // stops the thunder timer of a Hard game
    }

    private void play(int ms) {
        later(ms);
        int frames = AudioData.RATE * ms / 1000;
        engine.render(new short[frames * 2], frames);
    }

    private void later(int ms) {
        now.addAndGet(ms * 1_000_000L);
    }

    @Test
    @DisplayName("B22: every screen has its music and ambience")
    void scenesHaveTheirTracks() {
        Object[][] expected = {
            {AudioDirector.Scene.MENU, "music-menu", "amb-underwater"},
            {AudioDirector.Scene.SETUP, "music-setup", "amb-underwater"},
            {AudioDirector.Scene.GAME_EASY, "music-easy", "amb-easy"},
            {AudioDirector.Scene.GAME_MEDIUM, "music-medium", "amb-medium"},
            {AudioDirector.Scene.GAME_HARD, "music-hard", "amb-hard"},
        };
        for (Object[] row : expected) {
            director.scene((AudioDirector.Scene) row[0]);
            play(2500);
            assertEquals(List.of(row[1]), engine.musicPlaying(), row[0].toString());
            assertEquals(List.of(row[2]), engine.ambiencePlaying(), row[0].toString());
        }
        director.scene(AudioDirector.Scene.RESULTS);
        play(2500);
        assertEquals(List.of(), engine.musicPlaying(), "results after a replay: no music");
        assertEquals(List.of("amb-underwater"), engine.ambiencePlaying());
    }

    @Test
    @DisplayName("B22: the levels map to their game scenes; a new game always starts its level's music again")
    void gamesByLevel() {
        for (Difficulty level : Difficulty.values()) {
            director.game(level);
            assertEquals(AudioDirector.Scene.game(level), director.scene());
        }
        director.takeRequested();
        director.game(Difficulty.HARD);
        assertEquals(List.of("game HARD"), director.takeRequested(), "Play Again at the same level");
    }

    @Test
    @DisplayName("B22: moving between the menu's screens does not restart the menu music")
    void sameSceneKeepsPlaying() {
        director.scene(AudioDirector.Scene.MENU);
        play(500);
        int at = engine.musicPositions().get("music-menu");
        director.takeRequested();
        director.scene(AudioDirector.Scene.MENU);
        play(100);
        assertEquals(List.of(), director.takeRequested());
        assertTrue(engine.musicPositions().get("music-menu") > at, "it went on, it did not start again");
    }

    @Test
    @DisplayName("B22: a question card has its own music; afterwards the level's music continues from where it stopped")
    void questionMusicAndResume() {
        director.game(Difficulty.MEDIUM);
        play(1000);
        director.questionOpened();
        play(1500);
        assertEquals(List.of(AudioDirector.QUESTION_MUSIC), engine.musicPlaying());
        assertEquals(List.of("amb-medium"), engine.ambiencePlaying(), "the ambience stays");
        int held = engine.musicPositions().get("music-medium");
        play(500);
        assertEquals(held, engine.musicPositions().get("music-medium"), "the level's music waits");
        director.questionClosed();
        play(300);
        int now = engine.musicPositions().get("music-medium");
        assertTrue(now > held && now <= held + AudioData.RATE * 3 / 10 + AudioEngine.BLOCK, held + " -> " + now);
        play(800);
        assertEquals(List.of("music-medium"), engine.musicPlaying());
        assertFalse(director.questionOpen());
    }

    @Test
    @DisplayName("B22: question music only in a game; opening or closing twice changes nothing")
    void questionOnlyInAGame() {
        director.scene(AudioDirector.Scene.MENU);
        director.questionOpened();
        assertFalse(director.questionOpen());
        director.game(Difficulty.EASY);
        director.takeRequested();
        director.questionOpened();
        director.questionOpened();
        director.questionClosed();
        director.questionClosed();
        assertEquals(List.of("question open", "question closed"), director.takeRequested());
    }

    @Test
    @DisplayName("B22: the final stretch has its music until the game ends; a new game starts without it")
    void finalStretch() {
        director.game(Difficulty.HARD);
        director.finalStretch();
        director.finalStretch();
        play(2000);
        assertEquals(List.of(AudioDirector.FINAL_MUSIC), engine.musicPlaying());
        assertTrue(director.finalStretchOn());
        director.questionOpened();
        director.questionClosed();
        play(2000);
        assertEquals(List.of(AudioDirector.FINAL_MUSIC), engine.musicPlaying(), "back to the final music");
        director.game(Difficulty.HARD);
        assertFalse(director.finalStretchOn());
        play(2000);
        assertEquals(List.of("music-hard"), engine.musicPlaying());
    }

    @Test
    @DisplayName("B22: Match Replay plays the level's music and ambience 8 dB quieter, without final or question music")
    void replayIsQuieter() {
        director.replay(Difficulty.EASY);
        director.finalStretch();
        director.questionOpened();
        play(2000);
        assertEquals(List.of("music-easy"), engine.musicPlaying());
        assertEquals(AudioEngine.db(AudioDirector.REPLAY_DB), engine.musicGains().get("music-easy"), 0.01);
        assertTrue(director.replaying());
    }

    @Test
    @DisplayName("B22: the pause lowers the music by 10 dB, and resuming brings it back")
    void pauseLowersTheMusic() {
        director.game(Difficulty.EASY);
        director.paused(true);
        play(1500);
        assertEquals(AudioEngine.PAUSE_GAIN, engine.musicDuck(), 0.01);
        director.paused(false);
        play(1500);
        assertEquals(1.0, engine.musicDuck(), 0.01);
    }

    @Test
    @DisplayName("B22: the opening plays to its end, then the menu music follows")
    void openingThenMenu() {
        director.opening();
        play(100);
        director.scene(AudioDirector.Scene.MENU);
        play(10);
        assertEquals(List.of("music-opening", "music-menu (next)"), engine.musicPlaying());
        assertEquals(List.of("amb-underwater"), engine.ambiencePlaying());
        play(1500);
        assertEquals(List.of("music-opening", "music-menu (next)"), engine.musicPlaying(), "still the opening");
        play(1600);
        assertEquals(List.of("music-menu"), engine.musicPlaying(), "the menu took over as the opening ended");
    }

    @Test
    @DisplayName("B22: the victory music waits for the fanfare, plays once, and a replay's return is quiet")
    void victoryOnceThenQuiet() {
        director.game(Difficulty.EASY);
        play(1500);
        director.scene(AudioDirector.Scene.VICTORY);
        play(AudioDirector.VICTORY_DELAY_MS - 100);
        assertEquals(0.0, engine.musicGains().getOrDefault("music-victory", 0.0), 1e-9, "not before the fanfare");
        play(3000);
        assertEquals(List.of(), engine.musicPlaying(), "1.5 s of victory music, played once");
        director.replay(Difficulty.EASY);
        director.scene(AudioDirector.Scene.RESULTS);
        play(2000);
        assertEquals(List.of(), engine.musicPlaying());
    }

    @Test
    @DisplayName("B22: silent (tests, no display) the director only records; the settings reach the engine")
    void disabledRecordsAndSettingsApply() {
        enabled.set(false);
        director.takeRequested();
        director.scene(AudioDirector.Scene.SETUP);
        play(500);
        assertEquals(List.of(), engine.musicPlaying());
        assertEquals(List.of("scene SETUP"), director.takeRequested());
        enabled.set(true);
        director.scene(AudioDirector.Scene.MENU);
        play(1500);
        settings.setMuted(true);
        short[] out = new short[AudioData.RATE];
        engine.render(out, AudioData.RATE / 2);
        int loudest = 0;
        for (int i = out.length / 2; i < out.length; i++) {
            loudest = Math.max(loudest, Math.abs(out[i]));
        }
        assertEquals(0, loudest, "muted through the settings");
    }

    @Test
    @DisplayName("B22: thunder is planned only in a Hard game with sound, every 45 to 120 seconds")
    void thunderOnlyInHardGames() {
        director.game(Difficulty.EASY);
        assertFalse(director.thunderScheduled());
        director.game(Difficulty.HARD);
        assertTrue(director.thunderScheduled());
        director.replay(Difficulty.HARD);
        assertFalse(director.thunderScheduled(), "not in a replay");
        for (int i = 0; i < 200; i++) {
            int delay = director.nextThunderDelay();
            assertTrue(delay >= 45_000 && delay <= 120_000, "delay " + delay);
        }
        director.takeRequested();
        director.thunder();
        assertEquals(List.of("thunder", "effect THUNDER"), director.takeRequested());
    }

    @Test
    @DisplayName("B22: effects play on the effects channel; muted or silent, they are only recorded")
    void effects() {
        director.effect(SoundEffect.CAPTURE);
        play(50);
        assertEquals(1, engine.effectsPlaying());
        settings.setMuted(true);
        director.effect(SoundEffect.ROLL);
        later(SoundEffect.ROLL.minGapMs());
        enabled.set(false);
        director.effect(SoundEffect.ROLL);
        play(1600);                                         // the test tracks are 1.5 s long
        assertEquals(0, engine.effectsPlaying(), "the capture ended; nothing new was started");
        assertEquals(List.of("effect CAPTURE", "effect ROLL", "effect ROLL"), director.takeRequested());
    }

    @Test
    @DisplayName("B22: each visual moment plays its own new sound; lightning brings thunder")
    void visualMomentsHaveTheirSounds() {
        for (VisualEvents.Event e : VisualEvents.Event.values()) {
            later(10_000);
            director.takeRequested();
            director.visual(e);
            SoundEffect expected = AudioDirector.soundOf(e);
            List<String> asked = director.takeRequested();
            if (e == VisualEvents.Event.LIGHTNING) {
                assertEquals(List.of("thunder", "effect THUNDER"), asked);
            } else {
                assertEquals(List.of("effect " + expected), asked, e.toString());
            }
        }
        play(50);
        assertTrue(engine.effectsPlaying() > 0, "they reach the effects channel");
    }

    @Test
    @DisplayName("B22: Sfx keeps B8's nine sounds, visual moments bring the ten new ones: no sound has two sources")
    void noSoundHasTwoSources() {
        Set<SoundEffect> fromSfx = EnumSet.noneOf(SoundEffect.class);
        for (Sfx.Sound s : Sfx.Sound.values()) {
            fromSfx.add(s.effect());
        }
        Set<SoundEffect> fromVisuals = EnumSet.noneOf(SoundEffect.class);
        for (VisualEvents.Event e : VisualEvents.Event.values()) {
            assertTrue(fromVisuals.add(AudioDirector.soundOf(e)), e + " shares its sound with another moment");
        }
        assertEquals(9, fromSfx.size());
        assertEquals(10, fromVisuals.size());
        Set<SoundEffect> both = EnumSet.copyOf(fromSfx);
        both.retainAll(fromVisuals);
        assertEquals(Set.of(), both, "a sound played by Sfx is never also a visual moment's");
        Set<SoundEffect> all = EnumSet.copyOf(fromSfx);
        all.addAll(fromVisuals);
        assertEquals(EnumSet.allOf(SoundEffect.class), all, "all 19 recorded effects are used");
    }

    @Test
    @DisplayName("B22: the same moment reported twice is played once; steps may still sound 30 times a second")
    void repeatsArePlayedOnce() {
        director.effect(SoundEffect.DICE_LAND);
        director.effect(SoundEffect.DICE_LAND);             // e.g. from the controller and from an animation
        director.effect(SoundEffect.SIX);                   // another sound is not a repeat
        play(20);
        assertEquals(2, engine.effectsPlaying(), "the dice once, the 6 once");
        later(SoundEffect.DICE_LAND.minGapMs());
        director.effect(SoundEffect.DICE_LAND);             // the next roll
        assertEquals(List.of("effect DICE_LAND", "effect DICE_LAND repeat", "effect SIX", "effect DICE_LAND"),
                director.takeRequested());

        for (int i = 0; i < 30; i++) {                      // one second of a fast move
            director.effect(SoundEffect.STEP);
            later(33);
        }
        assertTrue(director.takeRequested().stream().noneMatch(r -> r.endsWith("repeat")),
                "a step every 33 ms is a real step each time");
        for (SoundEffect e : SoundEffect.values()) {
            assertTrue(e.minGapMs() > 0 && e.minGapMs() <= 8000, e + " " + e.minGapMs());
            assertTrue(e.minGapMs() < 1000 || e == SoundEffect.VICTORY || e == SoundEffect.THUNDER, e.toString());
        }
    }

    @Test
    @DisplayName("B22: once the board draws lightning, it brings the thunder and the director's timer stops")
    void lightningTakesOverTheThunder() {
        director.game(Difficulty.HARD);
        assertTrue(director.thunderScheduled());
        director.takeRequested();
        director.visual(VisualEvents.Event.LIGHTNING);
        assertFalse(director.thunderScheduled(), "no second thunder from the timer");
        later(1000);
        director.thunder();                                 // the timer's thunder had it already been due
        assertEquals(List.of("thunder", "effect THUNDER", "thunder", "effect THUNDER repeat"),
                director.takeRequested(), "two thunders a second apart are one");
        director.game(Difficulty.HARD);
        assertFalse(director.thunderScheduled(), "the board keeps the thunder in the next games too");
    }

    @Test
    @DisplayName("B22: the game's director listens to the visual moments, once")
    void sharedDirectorListens() {
        AudioDirector shared = AudioDirector.shared();
        shared.clock(now::get);                             // no earlier test's protection sound counts
        shared.takeRequested();
        VisualEvents.fire(VisualEvents.Event.PROTECTION);
        assertEquals(List.of("effect PROTECTION"), shared.takeRequested(), "heard once, by one listener");
        shared.clock(System::nanoTime);
    }
}
