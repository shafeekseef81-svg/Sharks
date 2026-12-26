package View.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

import javax.swing.Timer;

import Model.Difficulty;

/**
 * Decides what the player hears in each part of the game (bonus B22). The screens and the game report where
 * the player is ({@link #scene}, {@link #game}, {@link #questionOpened}, {@link #finalStretch}...); the director
 * chooses the music and the ambience and asks the {@link AudioEngine} to crossfade to them.
 *
 * <table>
 * <caption>Music and ambience by scene</caption>
 * <tr><th>Scene</th><th>Music</th><th>Ambience</th></tr>
 * <tr><td>Opening</td><td>music-opening, once, to its end</td><td>amb-underwater</td></tr>
 * <tr><td>Main menu and its screens</td><td>music-menu</td><td>amb-underwater</td></tr>
 * <tr><td>Player setup</td><td>music-setup</td><td>amb-underwater</td></tr>
 * <tr><td>Easy / Medium / Hard game</td><td>music-easy / -medium / -hard</td><td>amb-easy / -medium / -hard</td></tr>
 * <tr><td>Question card</td><td>music-question; the level's music waits where it was</td><td>unchanged</td></tr>
 * <tr><td>Final stretch (a player needs one more piece)</td><td>music-final</td><td>unchanged</td></tr>
 * <tr><td>Results, first time</td><td>music-victory, once</td><td>amb-underwater</td></tr>
 * <tr><td>Results, back from a replay</td><td>none</td><td>amb-underwater</td></tr>
 * <tr><td>Match Replay</td><td>the level's music, 8 dB quieter</td><td>the level's, 8 dB quieter</td></tr>
 * </table>
 *
 * <p>Effects go through {@link #effect}; the game's screens are connected to the director by the hooks described in
 * {@code docs/B22_Audio.md}, which are not applied yet: this package works on its own.
 *
 * <p>Asking for the scene that is already playing changes nothing, so moving between the menu's screens does not
 * restart the music. The director stays silent in instant mode (the tests) and without a display, but it still
 * records what was asked for ({@link #takeRequested}), so the tests can check every decision.
 *
 * <p>All methods run on the Swing event thread. Owner: Rakan Ziyan.
 */
public final class AudioDirector {

    /** Where the player is. */
    public enum Scene {
        OPENING("music-opening", "amb-underwater"),
        MENU("music-menu", "amb-underwater"),
        SETUP("music-setup", "amb-underwater"),
        GAME_EASY("music-easy", "amb-easy"),
        GAME_MEDIUM("music-medium", "amb-medium"),
        GAME_HARD("music-hard", "amb-hard"),
        VICTORY("music-victory", "amb-underwater"),
        RESULTS(null, "amb-underwater");

        private final String music;
        private final String ambience;

        Scene(String music, String ambience) {
            this.music = music;
            this.ambience = ambience;
        }

        /** @return the track of this scene, or null for none */
        public String music() {
            return music;
        }

        public String ambience() {
            return ambience;
        }

        public boolean isGame() {
            return this == GAME_EASY || this == GAME_MEDIUM || this == GAME_HARD;
        }

        /** @return the game scene of {@code level} */
        public static Scene game(Difficulty level) {
            return switch (level) {
                case EASY -> GAME_EASY;
                case MEDIUM -> GAME_MEDIUM;
                case HARD -> GAME_HARD;
            };
        }
    }

    static final String QUESTION_MUSIC = "music-question";
    static final String FINAL_MUSIC = "music-final";
    static final int MUSIC_FADE_MS = 1200;
    static final int QUESTION_FADE_MS = 800;
    static final int AMBIENCE_FADE_MS = 2000;
    static final int OPENING_AMBIENCE_FADE_MS = 3000;
    /** The victory music starts after the fanfare of the results screen. */
    static final int VICTORY_DELAY_MS = 900;
    static final double REPLAY_DB = -8;
    /** Thunder in a Hard game: rare, every 45 to 120 seconds. */
    static final int THUNDER_MIN_MS = 45_000;
    static final int THUNDER_MAX_MS = 120_000;

    private static volatile AudioDirector shared;

    private final AudioEngine engine;
    private final AudioLibrary library;
    private final AudioSettings settings;
    private final BooleanSupplier enabled;
    private final List<String> requested = new ArrayList<>();
    private final Random random = new Random();
    private Scene scene;
    private boolean question;
    private boolean finalStretch;
    private boolean replay;
    private boolean paused;
    private Timer thunder;

    /**
     * @param enabled whether sound is made now; when not, the decisions are only recorded
     */
    public AudioDirector(AudioEngine engine, AudioLibrary library, AudioSettings settings, BooleanSupplier enabled) {
        this.engine = engine;
        this.library = library;
        this.settings = settings;
        this.enabled = enabled;
        settings.addListener(this::applySettings);
        applySettings();
    }

    /** The game's director, with the game's engine, sounds and settings. */
    public static AudioDirector shared() {
        AudioDirector d = shared;
        if (d == null) {
            synchronized (AudioDirector.class) {
                if (shared == null) {
                    shared = new AudioDirector(AudioEngine.shared(), AudioLibrary.shared(), AudioSettings.shared(),
                            () -> !View.components.Animations.instant
                                    && !java.awt.GraphicsEnvironment.isHeadless()
                                    && !"off".equalsIgnoreCase(System.getProperty("sharks.sound")));
                }
                d = shared;
            }
        }
        return d;
    }

    public AudioSettings settings() {
        return settings;
    }

    public AudioEngine engine() {
        return engine;
    }

    private void applySettings() {
        engine.master(AudioSettings.gain(settings.get(AudioSettings.Volume.MASTER)));
        engine.volume(AudioEngine.Channel.MUSIC, AudioSettings.gain(settings.get(AudioSettings.Volume.MUSIC)));
        engine.volume(AudioEngine.Channel.AMBIENCE, AudioSettings.gain(settings.get(AudioSettings.Volume.AMBIENCE)));
        engine.volume(AudioEngine.Channel.SFX, AudioSettings.gain(settings.get(AudioSettings.Volume.SFX)));
        engine.muted(settings.muted());
    }

    // ------------------------------------------------------------------ what the game reports

    /** The program starts: the opening plays to its end; the menu music that is asked for next follows it. */
    public void opening() {
        record("opening");
        scene = Scene.OPENING;
        question = finalStretch = replay = false;
        if (enabled.getAsBoolean()) {
            engine.ambience(AudioEngine.Track.loop(Scene.OPENING.ambience(), library.ambience(Scene.OPENING.ambience()),
                    OPENING_AMBIENCE_FADE_MS));
            engine.music(AudioEngine.Track.once(Scene.OPENING.music(), library.music(Scene.OPENING.music()), 0)
                    .toTheEnd());
        }
        updateThunder();
    }

    /** A screen was shown; asking for the scene already playing changes nothing. */
    public void scene(Scene next) {
        if (next == Scene.OPENING) {
            opening();
            return;
        }
        if (next == scene && !replay && !question) {
            return;
        }
        record("scene " + next);
        scene = next;
        question = finalStretch = replay = false;
        apply(MUSIC_FADE_MS);
    }

    /** A new game of {@code level} starts (also "Play Again" at the same level). */
    public void game(Difficulty level) {
        record("game " + level);
        scene = Scene.game(level);
        question = finalStretch = replay = false;
        apply(MUSIC_FADE_MS);
    }

    /** Match Replay of a game of {@code level}: its music and ambience, quieter. */
    public void replay(Difficulty level) {
        record("replay " + level);
        scene = Scene.game(level);
        question = finalStretch = false;
        replay = true;
        apply(MUSIC_FADE_MS);
    }

    /** A question card opened: its own music, while the game's music waits where it was. */
    public void questionOpened() {
        if (scene == null || !scene.isGame() || replay || question) {
            return;
        }
        record("question open");
        question = true;
        apply(QUESTION_FADE_MS);
    }

    /** The question card closed: the game's music comes back from where it stopped. */
    public void questionClosed() {
        if (!question) {
            return;
        }
        record("question closed");
        question = false;
        apply(QUESTION_FADE_MS);
    }

    /** A player needs one more piece to win: the final music, until the game ends. */
    public void finalStretch() {
        if (scene == null || !scene.isGame() || replay || finalStretch) {
            return;
        }
        record("final stretch");
        finalStretch = true;
        apply(MUSIC_FADE_MS);
    }

    /** The game is paused or goes on: the music and the ambience are quieter while paused. */
    public void paused(boolean on) {
        if (paused == on) {
            return;
        }
        record(on ? "pause on" : "pause off");
        paused = on;
        engine.paused(on);
    }

    /** Distant thunder (Hard game). Public, so lightning drawn on the board can bring it too. */
    public void thunder() {
        record("thunder");
        effect(SoundEffect.THUNDER);
    }

    /**
     * Plays a sound effect on the effects channel, mixed with everything else; returns at once. The recorded
     * file is used, or the sound made in code when it is missing.
     */
    public void effect(SoundEffect sound) {
        record("effect " + sound);
        if (enabled.getAsBoolean() && !settings.muted()) {
            engine.effect(library.effect(sound.file(), sound::synthesise), sound.levelDb(), sound.ducks());
        }
    }

    // ------------------------------------------------------------------ decisions

    private void apply(int musicFade) {
        updateThunder();
        if (!enabled.getAsBoolean() || scene == null) {
            return;
        }
        double level = replay ? REPLAY_DB : 0;
        String amb = scene.ambience();
        engine.ambience(AudioEngine.Track.loop(amb, library.ambience(amb), AMBIENCE_FADE_MS).level(level));
        AudioEngine.Track music;
        if (scene.isGame() && question) {
            music = AudioEngine.Track.loop(QUESTION_MUSIC, library.music(QUESTION_MUSIC), musicFade).holdingOthers();
        } else if (scene.isGame() && finalStretch) {
            music = AudioEngine.Track.loop(FINAL_MUSIC, library.music(FINAL_MUSIC), musicFade);
        } else if (scene == Scene.VICTORY) {
            music = AudioEngine.Track.once(scene.music(), library.music(scene.music()), 300).fadeOut(700)
                    .delayed(VICTORY_DELAY_MS);
        } else if (scene.music() == null) {
            music = AudioEngine.Track.silence(musicFade);
        } else {
            music = AudioEngine.Track.loop(scene.music(), library.music(scene.music()), musicFade).level(level);
        }
        engine.music(music);
    }

    private void updateThunder() {
        boolean wanted = scene == Scene.GAME_HARD && !replay && enabled.getAsBoolean();
        if (wanted && thunder == null) {
            thunder = new Timer(nextThunderDelay(), e -> {
                if (scene == Scene.GAME_HARD && !replay && !question && !paused) {
                    thunder();
                }
                thunder.setInitialDelay(nextThunderDelay());
                thunder.restart();
            });
            thunder.setRepeats(false);
            thunder.start();
        } else if (!wanted && thunder != null) {
            thunder.stop();
            thunder = null;
        }
    }

    int nextThunderDelay() {
        return THUNDER_MIN_MS + random.nextInt(THUNDER_MAX_MS - THUNDER_MIN_MS + 1);
    }

    // ------------------------------------------------------------------ state, for the game and the tests

    /** @return the scene now, or null before the first */
    public Scene scene() {
        return scene;
    }

    public boolean questionOpen() {
        return question;
    }

    public boolean finalStretchOn() {
        return finalStretch;
    }

    public boolean replaying() {
        return replay;
    }

    public boolean isPaused() {
        return paused;
    }

    /** @return true if the thunder timer runs (Hard game, sound on) */
    boolean thunderScheduled() {
        return thunder != null;
    }

    private void record(String what) {
        synchronized (requested) {
            requested.add(what);
            if (requested.size() > 64) {
                requested.remove(0);
            }
        }
    }

    /** For tests: what was asked for since the last call, oldest first (also when silent). */
    public List<String> takeRequested() {
        synchronized (requested) {
            List<String> copy = new ArrayList<>(requested);
            requested.clear();
            return copy;
        }
    }
}
