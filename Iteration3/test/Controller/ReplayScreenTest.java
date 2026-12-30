package Controller;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.GraphicsEnvironment;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JScrollPane;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.tools.ToolProvider;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.HistoryStore;
import Model.InMemoryQuestionRepository;
import Model.MatchRecorder;
import Model.MatchReplayer;
import Model.MatchReplayer.KeyMoment;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.QuestionBank;
import Model.SquareType;
import Model.SurprisePrompt;
import Model.TurnPhase;
import View.QuestionDialog;
import View.ReplayView;
import View.SurpriseDialog;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.ModalOverlay;
import View.components.Sfx;

/**
 * Bonus B17: a match played through the real {@link GameController} and cards, then watched on the replay screen.
 * Owner: Mohamed Zereny.
 */
class ReplayScreenTest {

    @TempDir
    Path temp;
    private Path csv;
    private HistoryStore history;
    private NavigationController nav;
    /** The state of the live game at the start and after every decision. */
    private final List<String> live = new ArrayList<>();

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: NavigationController owns a JFrame");
        Animations.instant = true;
        csv = temp.resolve("data").resolve("Game.csv");
        history = new HistoryStore(csv);
        onEdt(() -> {
            nav = IsolatedNavigation.create();
            nav.setExitHandler(() -> { });
            nav.game().useHistory(history);
            nav.frame().setFocusableWindowState(false);
            nav.frame().setLocation(-4000, -4000);
            nav.frame().setSize(1024, 640);
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        if (nav != null) {
            onEdt(() -> {
                nav.replayController().hidden();
                nav.game().stop();
                ModalOverlay.closeAll();
                nav.frame().dispose();
            });
        }
        Animations.instant = false;
    }

    @Test
    @DisplayName("B18: after a real Medium match the results screen names the Bug Hunter")
    void theResultsOfARealMatchNameTheBugHunter() throws Exception {
        playMatch(Difficulty.MEDIUM, 4, 7);
        onEdt(() -> {
            JLabel line = (JLabel) named(nav.frame().getContentPane(), "results.bugHunter");
            assertTrue(line != null && line.isVisible(), "the match was not handed to the results screen");
        });
    }

    private static java.awt.Component named(java.awt.Component root, String name) {
        if (name.equals(root.getName())) {
            return root;
        }
        if (root instanceof java.awt.Container container) {
            for (java.awt.Component child : container.getComponents()) {
                java.awt.Component hit = named(child, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }

    // ------------------------------------------------------------------ playing

    /** Plays a whole match the way the players do and stops on the results screen. */
    private void playMatch(Difficulty level, int players, long seed) throws Exception {
        playMatch(level, players, seed, 0);
    }

    /**
     * As above; with {@code pauseEvery > 0} the game is also paused with Esc (B13) every that many steps, a roll
     * is tried while paused (it must be refused), and the game is resumed.
     */
    private void playMatch(Difficulty level, int players, long seed, int pauseEvery) throws Exception {
        List<GameSettings.PlayerSetup> setups = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            setups.add(new GameSettings.PlayerSetup("P" + (i + 1), PlayerColor.values()[i]));
        }
        live.clear();
        onEdt(() -> nav.startGame(new GameSettings(level, setups), seed));
        Random choices = new Random(seed);
        onEdt(() -> {
            GameModel model = nav.game().model();
            live.add(state(model));
            while (!model.isGameOver()) {
                assertTrue(live.size() < 20_000, "endless game");
                ModalOverlay open = ModalOverlay.top();
                if (pauseEvery > 0 && open == null && live.size() % pauseEvery == 0) {
                    nav.game().togglePause();
                    assertTrue(nav.game().isPaused(), "Esc pauses between moves");
                    nav.game().roll();     // refused while paused: nothing may reach the record
                    nav.game().togglePause();
                    assertFalse(nav.game().isPaused());
                }
                if (open == null && !model.legalMoves().isEmpty()) {
                    List<Piece> movable = new ArrayList<>(model.legalMoves().keySet());
                    nav.game().pieceSelected(movable.get(choices.nextInt(movable.size())));
                } else if (open == null) {
                    nav.game().roll();
                } else if (open.card() instanceof QuestionDialog card) {
                    int option = choices.nextInt(5);
                    if (option == 4) {
                        card.noAnswerButton().doClick();
                    } else {
                        card.submit(option);
                    }
                    card.continueButton().doClick();
                } else {
                    SurpriseDialog card = (SurpriseDialog) open.card();
                    if (card.targetCount() > 0) {
                        card.targetChip(choices.nextInt(card.targetCount())).doClick();
                    }
                    card.confirm();
                }
                live.add(state(model));
            }
        });
        assertEquals(NavigationController.RESULTS, nav.currentScreen());
    }

    private static String state(GameModel game) {
        StringBuilder s = new StringBuilder();
        for (Player p : game.players()) {
            s.append(p.color()).append(' ').append(p.rank()).append(':');
            p.pieces().forEach(piece -> s.append(' ').append(piece.progress()));
            s.append("; ");
        }
        s.append(game.phase()).append(' ').append(game.currentPlayer().color()).append(' ').append(game.lastRoll());
        game.board().squares().stream().map(q -> q.cell() + "" + q.type()).sorted().forEach(s::append);
        return s.toString();
    }

    private MatchReplayer replay() {
        return nav.replayController().replay();
    }

    /** Opens the replay as the user does: the highlights start by themselves. */
    private void openHighlights() throws Exception {
        onEdt(() -> {
            nav.frame().setVisible(true);
            click("results.replay");
            nav.frame().validate();
        });
        assertEquals(NavigationController.REPLAY, nav.currentScreen());
    }

    /** Opens the replay and switches to the full match, paused at its start. */
    private void openReplay() throws Exception {
        openHighlights();
        onEdt(() -> {
            click("replay.mode.full");
            click("replay.play");
        });
    }

    // ------------------------------------------------------------------ tests

    @Test
    @DisplayName("B17: matches played through the real screens replay step by step, on all three levels")
    void realMatchesReplay() throws Exception {
        for (Difficulty level : Difficulty.values()) {
            playMatch(level, level.ordinal() + 2, 3);
            openReplay();
            onEdt(() -> {
                assertEquals(live.size() - 1, replay().stepCount(), level.toString());
                assertEquals(live.get(0), state(replay().model()));
                for (int n = 1; n < live.size(); n++) {
                    nav.replayController().tick();
                    assertEquals(live.get(n), state(replay().model()), level + " after step " + n);
                }
                click("replay.back");
            });
        }
    }

    @Test
    @DisplayName("B13 + B17: a match paused and resumed many times still replays step by step")
    void pausedMatchReplays() throws Exception {
        playMatch(Difficulty.MEDIUM, 3, 5, 7);
        openReplay();
        onEdt(() -> {
            assertEquals(live.size() - 1, replay().stepCount(), "pausing adds no step to the record");
            for (int n = 1; n < live.size(); n++) {
                nav.replayController().tick();
                assertEquals(live.get(n), state(replay().model()), "after step " + n);
            }
        });
    }

    @Test
    @DisplayName("B17: the game is saved once; watching it changes neither Game.csv nor the results, silently")
    void replayWritesNothing() throws Exception {
        playMatch(Difficulty.MEDIUM, 2, 4);
        byte[] saved = Files.readAllBytes(csv);
        assertEquals(1, history.load().games().size());
        openReplay();
        onEdt(() -> {
            Sfx.takeRequested();
            for (int i = 0; i < 40; i++) {
                click("replay.nextMoment");
            }
            slider().setValue(replay().stepCount());
            slider().setValue(0);
            press(named("replay.play"), KeyEvent.VK_ESCAPE);
            assertEquals(NavigationController.RESULTS, nav.currentScreen());
            assertEquals(List.of(), Sfx.takeRequested(), "no sound while scrubbing or coming back");
        });
        assertArrayEquals(saved, Files.readAllBytes(csv));
        openReplay();
        assertEquals(0, replay().position(), "a second viewing starts at the beginning");
        onEdt(() -> {
            click("replay.back");
            click("results.menu");
        });
        assertArrayEquals(saved, Files.readAllBytes(csv));
    }

    @Test
    @DisplayName("B17: every button, the speeds, the list and the wrong-answers filter")
    void controls() throws Exception {
        playMatch(Difficulty.MEDIUM, 2, 4);
        openReplay();
        onEdt(() -> {
            ReplayController controller = nav.replayController();
            List<KeyMoment> all = replay().keyMoments();
            click("replay.stepForward");
            assertEquals(1, replay().position());
            click("replay.stepBack");
            click("replay.stepBack");
            assertEquals(0, replay().position());
            click("replay.nextMoment");
            assertEquals(all.get(0).step(), replay().position());
            slider().setValue(replay().stepCount());
            click("replay.prevMoment");
            assertTrue(replay().position() < replay().stepCount());

            slider().setValue(replay().stepCount());
            click("replay.play");
            assertTrue(controller.playing());
            assertEquals(0, replay().position(), "Play at the end starts again");
            assertEquals("Pause", ((AbstractButton) named("replay.play")).getText());
            slider().setValue(20);
            assertTrue(controller.playing(), "seeking during playback keeps playing");
            controller.tick();
            assertEquals(21, replay().position());
            int normal = controller.delayMillis();
            click("replay.speed4");
            assertEquals(normal / 4, controller.delayMillis());
            click("replay.speed1");
            assertEquals(normal, controller.delayMillis());
            click("replay.play");
            assertFalse(controller.playing());

            click("replay.wrongOnly");
            JList<?> list = (JList<?>) named("replay.moments");
            List<KeyMoment> wrong = all.stream().filter(m -> m.type() == KeyMoment.Type.ANSWER_WRONG).toList();
            assertEquals(wrong.size(), list.getModel().getSize());
            slider().setValue(0);
            click("replay.nextMoment");
            assertEquals(wrong.get(0).step(), replay().position());
            assertTrue(named("replay.question").isVisible(), "a question step shows the question");
            assertEquals("Correct: " + replay().step(replay().position()).answer().correctAnswer(),
                    plain(named("replay.question.correct")));
            click("replay.nextMoment");
            assertEquals(wrong.get(1).step(), replay().position());
            list.setSelectedIndex(2);
            press(list, KeyEvent.VK_ENTER);
            assertEquals(wrong.get(2).step(), replay().position());
        });
    }

    @Test
    @DisplayName("B17: Space, Left, Right, P, N, Esc and Enter from a focused control")
    void keys() throws Exception {
        playMatch(Difficulty.EASY, 2, 3);
        openReplay();
        onEdt(() -> {
            ReplayController controller = nav.replayController();
            for (String name : new String[] {"replay.play", "replay.stepBack", "replay.speed2", "replay.wrongOnly",
                    "replay.moments", "replay.timeline"}) {
                JComponent focused = (JComponent) named(name);
                slider().setValue(5);
                press(focused, KeyEvent.VK_RIGHT);
                assertEquals(6, replay().position(), name);
                press(focused, KeyEvent.VK_LEFT);
                assertEquals(5, replay().position(), name);
                press(focused, KeyEvent.VK_SPACE);
                assertTrue(controller.playing(), "Space plays from " + name);
                press(focused, KeyEvent.VK_SPACE);
                assertFalse(controller.playing(), "Space pauses from " + name);
                press(focused, KeyEvent.VK_N);
                assertTrue(replay().position() > 5, name);
                press(focused, KeyEvent.VK_P);
                assertTrue(replay().position() < replay().stepCount(), name);
            }
            slider().setValue(5);
            press(named("replay.stepBack"), KeyEvent.VK_ENTER);
            assertEquals(4, replay().position(), "Enter presses the focused button, not another");
            press(named("replay.stepForward"), KeyEvent.VK_ENTER);
            assertEquals(5, replay().position());
            press(named("replay.moments"), KeyEvent.VK_ESCAPE);
            assertEquals(NavigationController.RESULTS, nav.currentScreen());
        });
    }

    @Test
    @DisplayName("B17: playback advances by itself and leaving the screen stops its timer")
    void leavingStopsTheTimer() throws Exception {
        playMatch(Difficulty.EASY, 2, 3);
        openReplay();
        onEdt(() -> {
            click("replay.speed4");
            click("replay.play");
        });
        long deadline = System.nanoTime() + 3_000_000_000L;
        while (replay().position() == 0 && System.nanoTime() < deadline) {
            Thread.sleep(20);
        }
        assertTrue(replay().position() > 0, "the timer steps");
        onEdt(() -> {
            click("replay.back");
            assertFalse(nav.replayController().playing(), "Back stops the playback");
        });
        openReplay();
        onEdt(() -> {
            click("replay.play");
            nav.showMainMenu();
            assertFalse(nav.replayController().playing(), "any other way out stops it too");
        });
    }

    @Test
    @DisplayName("B17: nothing is clipped at 1024x640 or in a large window")
    void layout() throws Exception {
        playMatch(Difficulty.HARD, 4, 3);
        openReplay();
        onEdt(() -> {
            ReplayView view = nav.replayController().view();
            List<KeyMoment> moments = replay().keyMoments();
            for (int[] size : new int[][] {{1024, 640}, {1600, 950}}) {
                nav.frame().setSize(size[0], size[1]);
                nav.frame().validate();
                int lowest = Integer.MAX_VALUE;
                for (KeyMoment moment : moments) {
                    slider().setValue(0);
                    slider().setValue(moment.step());
                    view.setCaption("14 of 14 - Twelve chars captured Twelve chars's piece");
                    nav.frame().validate();
                    assertFits((Container) view);
                    lowest = Math.min(lowest, named("replay.moments").getParent().getHeight());
                    JList<?> list = (JList<?>) named("replay.moments");
                    assertTrue(list.getVisibleRect().contains(list.getCellBounds(list.getSelectedIndex(),
                            list.getSelectedIndex())), "the current moment is scrolled into view");
                }
                int board = named("replay.board").getHeight();
                assertTrue(board >= 450, "the board is large: " + board);
                assertTrue(lowest >= 72, "three key moments or more: " + lowest + " px at " + size[0]);
                System.out.println("B17 layout " + size[0] + ": board " + board + ", list at least " + lowest);
            }
        });
    }

    @Test
    @DisplayName("B17: a window that gets smaller keeps the current moment in view")
    void shrinkingKeepsTheCurrentMomentInView() throws Exception {
        playMatch(Difficulty.HARD, 4, 3);
        openReplay();
        onEdt(() -> {
            JList<?> list = (JList<?>) named("replay.moments");
            nav.frame().setSize(1600, 950);
            nav.frame().validate();
            slider().setValue(replay().stepCount()); // the last moment, at the bottom of the list
            int current = list.getSelectedIndex();
            nav.frame().setSize(1024, 640); // the user, or the system, makes the window smaller
            nav.frame().validate();
            assertTrue(list.getVisibleRect().contains(list.getCellBounds(current, current)),
                    "the current moment stays in view: " + list.getVisibleRect() + " does not hold "
                            + list.getCellBounds(current, current));
        });
    }

    // ------------------------------------------------------------------ highlights and movement

    private static MatchRecorder autoPlay(Difficulty level, int players, long seed) {
        List<GameSettings.PlayerSetup> setups = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            setups.add(new GameSettings.PlayerSetup("P" + (i + 1), PlayerColor.values()[i]));
        }
        MatchRecorder recorder = new MatchRecorder(new GameSettings(level, setups), seed,
                QuestionBank.ofCourseQuestions());
        GameModel game = recorder.model();
        Random choices = new Random(seed);
        while (!game.isGameOver()) {
            if (game.phase() == TurnPhase.RESOLVING && game.pendingEffect().type() == SquareType.QUESTION) {
                recorder.applyAnswer(game.judgeAnswer(choices.nextInt(4)));
            } else if (game.phase() == TurnPhase.RESOLVING) {
                SurprisePrompt prompt = game.pendingSurprise();
                recorder.applySurprise(prompt.needsChoice()
                        ? game.resolveSurprise(prompt, prompt.targets().get(0)) : prompt.resolve());
            } else if (!game.legalMoves().isEmpty()) {
                recorder.move(game.legalMoves().keySet().iterator().next());
            } else {
                recorder.roll();
            }
        }
        return recorder;
    }

    @Test
    @DisplayName("B17: highlights last 30-60 s on every level and keep match order")
    void highlightsLengthAndOrder() {
        for (Difficulty level : Difficulty.values()) {
            int shortest = Integer.MAX_VALUE;
            int longest = 0;
            for (long seed = 1; seed <= 6; seed++) {
                for (int players = 2; players <= 4; players++) {
                    MatchReplayer match = new MatchReplayer(autoPlay(level, players, seed).record());
                    List<KeyMoment> picks = ReplayController.pickFor(match);
                    int millis = ReplayController.highlightsMillis(match, picks);
                    for (KeyMoment m : picks) {
                        assertTrue(ReplayController.readingMillis(match.step(m.step()).answer()) <= 9000);
                    }
                    shortest = Math.min(shortest, millis);
                    longest = Math.max(longest, millis);
                    assertTrue(match.keyMoments().containsAll(picks));
                    for (int i = 1; i < picks.size(); i++) {
                        assertTrue(picks.get(i - 1).step() < picks.get(i).step(), "match order, one per step");
                    }
                    assertEquals(KeyMoment.Type.GAME_OVER, picks.get(picks.size() - 1).type());
                }
            }
            System.out.println("B17 highlights " + level + ": " + shortest / 1000.0 + " - " + longest / 1000.0 + " s");
            assertTrue(shortest >= 30_000 && longest <= 60_000, level + " " + shortest + " " + longest);
        }
    }

    @Test
    @DisplayName("B17: the replay opens on the highlights, which end on a summary; stepping leaves them")
    void highlightsPlay() throws Exception {
        playMatch(Difficulty.MEDIUM, 3, 4);
        openHighlights();
        onEdt(() -> {
            ReplayController controller = nav.replayController();
            assertTrue(controller.highlighting() && controller.playing(), "highlights by default");
            List<KeyMoment> picks = controller.highlightMoments();
            for (KeyMoment moment : picks) {
                controller.tick();
                assertEquals(moment.step() - 1, replay().position(), "lead-in");
                controller.tick();
                assertEquals(moment.step(), replay().position());
                assertTrue(plain(named("replay.caption")).contains(moment.label()), moment.label());
            }
            controller.tick();
            assertTrue(named("replay.summary").isShowing());
            assertFalse(controller.playing());
            click("replay.again");
            assertTrue(controller.playing() && controller.highlighting());
            click("replay.stepForward");
            assertFalse(controller.highlighting() || controller.playing());
        });
    }

    @Test
    @DisplayName("B17: pause, seek and leaving stop a movement half way; the board then equals the model")
    void interruptedMovement() throws Exception {
        playMatch(Difficulty.MEDIUM, 3, 4);
        openReplay();
        Animations.instant = false;
        for (String way : new String[] {"pause", "seek", "back", "leave"}) {
            onEdt(() -> {
                if (!NavigationController.REPLAY.equals(nav.currentScreen())) {
                    click("results.replay");
                    click("replay.mode.full");
                    click("replay.play");
                }
                nav.frame().validate();
                int step = 1;
                while (replay().step(step).move() == null) {
                    step++;
                }
                slider().setValue(step - 1);
                click("replay.stepForward");
                assertTrue(nav.replayController().view().animating(), way + ": the piece is moving");
                switch (way) {
                    case "pause" -> nav.replayController().hidden();
                    case "seek" -> slider().setValue(step + 3);
                    case "back" -> click("replay.back");
                    default -> nav.showMainMenu();
                }
                assertFalse(nav.replayController().view().animating(), way);
                assertFalse(nav.replayController().playing(), way);
                BoardComponent board = (BoardComponent) find((Container) nav.replayController().view(),
                        "replay.board");
                BoardComponent fresh = new BoardComponent();
                fresh.setSize(board.getSize());
                fresh.setGame(replay().model());
                fresh.setInteractive(false);
                assertTrue(Arrays.equals(pixels(fresh), pixels(board)), way + ": the board differs from the model");
            });
            if (way.equals("leave")) {
                break;
            }
        }
    }

    private static int[] pixels(BoardComponent board) {
        BufferedImage image = new BufferedImage(board.getWidth(), board.getHeight(), BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        board.paint(g);
        g.dispose();
        return image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    @Test
    @DisplayName("B17: at 1x, 2x and 4x the longest Hard move and the longest move with a capture play to their end")
    void playbackNeverCutsAMovement() throws Exception {
        playMatch(Difficulty.HARD, 4, 5);
        openReplay();
        int capture = longestStep(true);
        int plain = longestStep(false);
        assertTrue(replay().step(plain).move().cells().size() > 12, "the match has a long Hard move");
        Animations.instant = false;
        for (int speed : new int[] {1, 2, 4}) {
            for (int step : new int[] {capture, plain}) {
                onEdt(() -> {
                    click("replay.speed" + speed);
                    slider().setValue(step - 1);
                    Sfx.takeRequested();
                    click("replay.play");
                });
                boolean[] passed = {false};
                long deadline = System.currentTimeMillis() + 15_000;
                while (!passed[0]) {
                    assertTrue(System.currentTimeMillis() < deadline, "the playback goes on after step " + step);
                    Thread.sleep(5);
                    onEdt(() -> {
                        if (replay().position() > step) {
                            passed[0] = true;
                            nav.replayController().hidden();     // before the next step makes a sound
                        }
                    });
                }
                long arrived = Sfx.takeRequested().stream()
                        .filter(s -> s == Sfx.Sound.LAND || s == Sfx.Sound.FINISH).count();
                MoveResult move = replay().step(step).move();
                assertEquals(1 + move.captures().size(), arrived, speed + "x: every shark of step " + step
                        + " (" + move.kind() + ", " + move.captures().size() + " captured) reaches its place");
            }
        }
    }

    /** The step without a question whose movement, with or without a capture, takes longest on the board. */
    private int longestStep(boolean withCapture) {
        BoardComponent board = new BoardComponent();
        board.setGame(replay().model());
        int best = 0;
        double longest = -1;
        for (int n = 1; n < replay().stepCount(); n++) {
            MoveResult move = replay().step(n).move();
            if (move == null || move.kind() != MoveResult.Kind.STEPS || replay().step(n).answer() != null
                    || move.captures().isEmpty() == withCapture) {
                continue;
            }
            double length = BoardComponent.moveMillis(move.cells().size() - 1) + move.cells().size();
            for (MoveResult.Capture c : move.captures()) {
                length += 52 * board.cellCenter(c.from()).distance(board.castleSpot(c.piece()));
            }
            if (length > longest) {
                longest = length;
                best = n;
            }
        }
        assertTrue(best > 0, "the match has such a step");
        return best;
    }

    @Test
    @DisplayName("B17: with reduced motion nothing moves and the step is the same")
    void reducedMotion() throws Exception {
        playMatch(Difficulty.EASY, 2, 3);
        openReplay();
        Animations.instant = false;
        Animations.reducedMotion = true;
        try {
            onEdt(() -> {
                for (int i = 0; i < 12; i++) {
                    click("replay.stepForward");
                    assertFalse(nav.replayController().view().animating());
                    assertEquals(live.get(i + 1), state(replay().model()));
                }
            });
        } finally {
            Animations.reducedMotion = false;
        }
    }

    @Test
    @DisplayName("B17: faster than the game no step sounds are queued, so they cannot pile up")
    void soundsDoNotPileUp() throws Exception {
        playMatch(Difficulty.MEDIUM, 3, 4);
        openReplay();
        Animations.instant = false;
        onEdt(() -> {
            click("replay.speed4");
            int step = 1;
            while (replay().step(step).move() == null
                    || replay().step(step).move().kind() != MoveResult.Kind.STEPS) {
                step++;
            }
            slider().setValue(step - 1);
            Sfx.takeRequested();
            click("replay.stepForward");
        });
        Thread.sleep(600);
        List<Sfx.Sound> heard = Sfx.takeRequested();
        assertFalse(heard.contains(Sfx.Sound.STEP), heard.toString());
        assertTrue(heard.size() <= 2, heard.toString());
    }

    @Test
    @DisplayName("B17 demo: it reaches the results screen with a replay and never touches data/")
    void demo() throws Exception {
        Path classes = temp.resolve("demo");
        Files.createDirectories(classes);
        String base = Path.of(NavigationController.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                + File.pathSeparator
                + Path.of(InMemoryQuestionRepository.class.getProtectionDomain().getCodeSource().getLocation().toURI())
                + File.pathSeparator + Path.of("lib", "h2-2.5.252.jar").toAbsolutePath();
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-encoding", "UTF-8", "-cp", base,
                "-d", classes.toString(), Path.of("tools", "demo", "ReplayDemo.java").toString()));
        String before = snapshot(Path.of("data"));
        Path log = temp.resolve("demo.log");
        Process process = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-cp", base + File.pathSeparator + classes, "Controller.ReplayDemo", "--check")
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        assertTrue(process.waitFor(60, TimeUnit.SECONDS), "the demo did not finish");
        String output = Files.readString(log);
        assertEquals(0, process.exitValue(), output);
        assertTrue(output.contains("DEMO ready: results, replay true, saved games 1"), output);
        assertEquals(before, snapshot(Path.of("data")), "data/ changed");
    }

    /** Names, sizes and change times of everything under {@code folder}. */
    private static String snapshot(Path folder) throws IOException {
        if (!Files.exists(folder)) {
            return "no folder";
        }
        try (var files = Files.walk(folder)) {
            StringBuilder s = new StringBuilder();
            for (Path f : files.sorted().toList()) {
                s.append(f).append(' ').append(Files.size(f)).append(' ').append(Files.getLastModifiedTime(f))
                        .append('\n');
            }
            return s.toString();
        }
    }

    /** Every visible label and control lies inside its parent and has at least the size it asks for. */
    private static void assertFits(Container parent) {
        for (Component c : parent.getComponents()) {
            if (!c.isVisible() || parent instanceof JScrollPane) {
                continue;
            }
            if (c instanceof AbstractButton || c instanceof JLabel || c instanceof JSlider) {
                Rectangle b = c.getBounds();
                String what = c.getName() + " " + c.getClass().getSimpleName() + " " + b;
                assertTrue(b.x >= 0 && b.y >= 0 && b.x + b.width <= parent.getWidth()
                        && b.y + b.height <= parent.getHeight(), "outside its parent: " + what);
                assertTrue(b.height >= c.getPreferredSize().height, "too low: " + what);
                assertTrue(c instanceof JSlider || b.width >= c.getPreferredSize().width, "too narrow: " + what);
            }
            if (c instanceof Container sub) {
                assertFits(sub);
            }
        }
    }

    // ------------------------------------------------------------------ helpers

    private static String plain(Component label) {
        return ((JLabel) label).getText().replaceAll("<[^>]*>", "").replace("\u2066", "").replace("\u2069", "")
                .replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">").strip();
    }

    private JSlider slider() {
        return (JSlider) named("replay.timeline");
    }

    private void click(String name) {
        Component c = named(name);
        assertTrue(c.isVisible(), name + " is shown");
        ((AbstractButton) c).doClick();
    }

    private Component named(String name) {
        Component found = find(nav.frame().getContentPane(), name);
        assertNotNull(found, name);
        return found;
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container sub) {
                Component found = find(sub, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void press(Component focused, int key) {
        KeyboardFocusManager.getCurrentKeyboardFocusManager().redispatchEvent(focused, new KeyEvent(focused,
                KeyEvent.KEY_PRESSED, System.currentTimeMillis(), 0, key, KeyEvent.CHAR_UNDEFINED));
    }

    private static void onEdt(Runnable body) throws Exception {
        try {
            SwingUtilities.invokeAndWait(body);
        } catch (InvocationTargetException e) {
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        } catch (RuntimeException e) {
            throw new IOException(e);
        }
    }
}
