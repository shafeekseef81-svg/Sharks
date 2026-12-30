package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.GraphicsEnvironment;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.HistoryStore;
import Model.PlayerColor;
import Model.Question;
import View.PauseMenu;
import View.QuestionDialog;
import View.SurpriseDialog;
import View.audio.AudioDirector;
import View.components.Animations;
import View.components.ModalOverlay;
import View.components.Sfx;
import View.components.VisualEvents;

/**
 * Bonus B22 through the real screens: the music follows the screens and the moments of a game (question cards,
 * the final stretch, the pause, the results, the replay). B8's sounds still come from {@code Sfx}, the new
 * moments are announced as {@link VisualEvents}, and each reaches the audio system once. In instant mode nothing
 * is heard; the requests are recorded. Owner: Rakan Ziyan.
 */
class GameAudioTest {

    @TempDir
    Path temp;

    private NavigationController nav;
    private final AudioDirector audio = AudioDirector.shared();

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: NavigationController owns a JFrame");
        Animations.instant = true;
        onEdt(() -> {
            nav = IsolatedNavigation.create();
            nav.setExitHandler(() -> { });
            nav.game().useHistory(new HistoryStore(temp.resolve("data").resolve("Game.csv")));
        });
        audio.takeRequested();
        Sfx.takeRequested();
        VisualEvents.takeFired();
    }

    @AfterEach
    void tearDown() throws Exception {
        if (nav != null) {
            onEdt(() -> {
                nav.showMainMenu();
                ModalOverlay.closeAll();
                nav.frame().dispose();
            });
        }
        Animations.instant = false;
    }

    private static void onEdt(Runnable r) throws InterruptedException, InvocationTargetException {
        SwingUtilities.invokeAndWait(r);
    }

    private Component named(String name) {
        List<Component> found = new ArrayList<>();
        collect(nav.frame().getRootPane(), name, found);
        assertFalse(found.isEmpty(), "no component named " + name);
        return found.get(0);
    }

    private static void collect(Container root, String name, List<Component> found) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                found.add(c);
            }
            if (c instanceof Container inner) {
                collect(inner, name, found);
            }
        }
    }

    /** The director's decisions about music and ambience, without the effects. */
    private static List<String> scenes(List<String> asked) {
        return asked.stream().filter(r -> !r.startsWith("effect ") && !r.equals("thunder")).toList();
    }

    /** How many requests reached the director for {@code effect}, played or recognised as a repeat. */
    private static long requests(List<String> asked, String effect) {
        return asked.stream().filter(r -> r.equals("effect " + effect) || r.equals("effect " + effect + " repeat"))
                .count();
    }

    private static GameSettings threePlayers(Difficulty level) {
        return new GameSettings(level, List.of(
                new GameSettings.PlayerSetup("Rakan", PlayerColor.RED),
                new GameSettings.PlayerSetup("Mohamed", PlayerColor.YELLOW),
                new GameSettings.PlayerSetup("Shafeek", PlayerColor.GREEN)));
    }

    /** Plays the current game to the results, answering every card; returns how many questions were shown. */
    private int playToTheEnd() {
        GameModel m = nav.game().model();
        int questions = 0;
        for (int steps = 0; !NavigationController.RESULTS.equals(nav.currentScreen()); steps++) {
            assertTrue(steps < 50_000, "the game must end");
            ModalOverlay open = ModalOverlay.top();
            if (open == null) {
                if (m.legalMoves().isEmpty()) {
                    nav.game().roll();
                } else {
                    nav.game().pieceSelected(m.legalMoves().keySet().iterator().next());
                }
            } else if (open.card() instanceof QuestionDialog question) {
                questions++;
                assertTrue(audio.questionOpen(), "the question music plays while the card is open");
                question.submit(steps % Question.ANSWER_COUNT);
                question.continueButton().doClick();
                assertFalse(audio.questionOpen(), "and stops when it closes");
            } else {
                SurpriseDialog surprise = assertInstanceOf(SurpriseDialog.class, open.card());
                if (surprise.targetCount() > 0) {
                    surprise.targetChip(0).doClick();
                }
                surprise.confirm();
            }
        }
        return questions;
    }

    @Test
    @DisplayName("B22: the screens choose the music: menu, setup, the level's game, and the menu's own screens")
    void screensChooseTheMusic() throws Exception {
        onEdt(() -> {
            nav.showSetup();
            assertEquals(AudioDirector.Scene.SETUP, audio.scene());
            nav.startGame(threePlayers(Difficulty.HARD), new Random(5));
            assertEquals(AudioDirector.Scene.GAME_HARD, audio.scene());
            nav.showMainMenu();
            assertEquals(AudioDirector.Scene.MENU, audio.scene());
            nav.showHistory();
            nav.showHowToPlay();
            nav.showMainMenu();
        });
        List<String> asked = audio.takeRequested();
        assertEquals(List.of("scene SETUP", "game HARD", "scene MENU"), scenes(asked),
                "the menu's screens keep the menu music");
        List<VisualEvents.Event> seen = VisualEvents.takeFired();
        assertEquals(6, Collections.frequency(seen, VisualEvents.Event.SCREEN_SHOWN), "one per screen change: " + seen);
        assertEquals(6, requests(asked, "SCREEN"), "each reaches the audio system once: " + asked);
        assertTrue(seen.contains(VisualEvents.Event.TURN_STARTED), "the first turn is announced");
    }

    @Test
    @DisplayName("B22: a whole Medium game: question music around every card, the final stretch, then victory")
    void wholeGame() throws Exception {
        int[] questions = new int[1];
        onEdt(() -> {
            nav.startGame(threePlayers(Difficulty.MEDIUM), new Random(11));
            questions[0] = playToTheEnd();
        });
        List<String> all = audio.takeRequested();
        List<String> asked = scenes(all);
        assertEquals("game MEDIUM", asked.get(0));
        assertTrue(questions[0] > 0);
        assertEquals(questions[0], Collections.frequency(asked, "question open"), asked.toString());
        assertEquals(questions[0], Collections.frequency(asked, "question closed"));
        assertEquals(1, Collections.frequency(asked, "final stretch"), "once, when a player needs one more piece");
        assertEquals("scene VICTORY", asked.get(asked.size() - 1));
        assertTrue(asked.indexOf("final stretch") < asked.indexOf("scene VICTORY"));

        List<VisualEvents.Event> seen = VisualEvents.takeFired();
        int rolls = Collections.frequency(seen, VisualEvents.Event.TAIL_STRIKE);
        assertTrue(rolls > 10, "every roll starts with the tail: " + rolls);
        assertEquals(rolls, Collections.frequency(seen, VisualEvents.Event.DICE_LANDED), "and ends with the dice");
        int sixes = Collections.frequency(seen, VisualEvents.Event.SIX_ROLLED);
        int specials = Collections.frequency(seen, VisualEvents.Event.SPECIAL_DIE);
        assertTrue(sixes + specials > 0, "rewards were announced");
        assertTrue(sixes + specials <= rolls, "one reward at most per roll");
        assertTrue(seen.contains(VisualEvents.Event.TURN_STARTED));
        for (VisualEvents.Event e : VisualEvents.Event.values()) {
            assertEquals(Collections.frequency(seen, e), requests(all, AudioDirector.soundOf(e).name()),
                    e + ": each announcement reaches the audio system once");
        }
        List<Sfx.Sound> heard = Sfx.takeRequested();
        assertTrue(heard.contains(Sfx.Sound.VICTORY), "B8's fanfare is still there");
        assertEquals(1, requests(all, "VICTORY"), "and it is requested once");
    }

    @Test
    @DisplayName("B22: the pause lowers the music, offers Sound Settings, and resuming brings the music back")
    void pause() throws Exception {
        onEdt(() -> {
            nav.startGame(threePlayers(Difficulty.EASY), new Random(3));
            nav.game().togglePause();
            assertTrue(audio.isPaused());
            PauseMenu menu = assertInstanceOf(PauseMenu.class, ModalOverlay.top().card());
            menu.soundSettingsButton().doClick();
            assertEquals("audio.card", ModalOverlay.top().card().getName());
            ((AbstractButton) named("audio.back")).doClick();
            assertInstanceOf(PauseMenu.class, ModalOverlay.top().card(), "Back returns to the pause menu");
            nav.game().resume();
            assertFalse(audio.isPaused());
            nav.game().togglePause();
        });
        onEdt(() -> nav.showMainMenu());
        assertFalse(audio.isPaused(), "leaving a paused game ends the pause");
        assertEquals(List.of("game EASY", "pause on", "pause off", "pause on", "pause off", "scene MENU"),
                scenes(audio.takeRequested()));
    }

    @Test
    @DisplayName("B22: Match Replay plays the level's music quietly; coming back to the results is silent")
    void replayAndBack() throws Exception {
        onEdt(() -> {
            nav.startGame(threePlayers(Difficulty.EASY), 7L);
            playToTheEnd();
        });
        audio.takeRequested();
        Sfx.takeRequested();
        VisualEvents.takeFired();
        onEdt(() -> {
            ((AbstractButton) named("results.replay")).doClick();
            assertEquals(NavigationController.REPLAY, nav.currentScreen());
            assertTrue(audio.replaying());
            Sfx.takeRequested();
            VisualEvents.takeFired();
            ((AbstractButton) named("replay.back")).doClick();
            assertEquals(NavigationController.RESULTS, nav.currentScreen());
        });
        assertEquals(List.of("replay EASY", "scene RESULTS"), scenes(audio.takeRequested()), "no second victory music");
        assertFalse(VisualEvents.takeFired().contains(VisualEvents.Event.SCREEN_SHOWN), "no whoosh coming back");
        assertEquals(List.of(), Sfx.takeRequested(), "and no B8 sound (B17)");
        assertNotNull(nav.resultsView());
    }
}
