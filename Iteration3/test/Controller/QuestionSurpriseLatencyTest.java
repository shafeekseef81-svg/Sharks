package Controller;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import java.awt.GraphicsEnvironment;
import java.awt.event.ContainerAdapter;
import java.awt.event.ContainerEvent;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.BooleanSupplier;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.Question;
import View.QuestionDialog;
import View.SurpriseDialog;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.ModalOverlay;

/**
 * NFR-05 end to end: "the question or surprise dialog opens within 1 second after the piece stops". Task T2-11
 * (#62) closed with this interval not measured (documented limitation, {@code docs/T2-11_Dialogs.md} section 6).
 * This test measures it in a running game. Owner: Mohamed Zereny.
 *
 * <p><b>How:</b> a real {@link GameController} plays a Medium game. Rolls, answers and effect moves run in instant
 * mode so the game moves fast; every dice move runs with the <b>real</b> Swing-timer animation. When such a move
 * opens a question or surprise card, the time the card is added to the window is taken from a container listener.
 *
 * <p><b>Why the number is an upper bound:</b> {@link BoardComponent#animateAlong} animates a move of {@code s}
 * squares for exactly {@link BoardComponent#moveMillis(int)} ms and draws the last frame (the piece at rest) in the
 * same timer tick that continues the turn. So the piece stops no earlier than {@code start + moveMillis(s)}, and
 * {@code cardAdded - start - moveMillis(s)} is at least the real stop-to-card interval. The card then fades in
 * over {@link #FADE_MILLIS} ms, which is added on top. Only moves along the track (not out of the castle) without a
 * capture are measured, because there the animation is exactly one {@code animateAlong}.
 *
 * <p>Runs off-screen like {@link GameControllerTest}; it needs a display because the controller owns a JFrame.
 */
class QuestionSurpriseLatencyTest {

    /** NFR-05: one second. */
    private static final long LIMIT_MILLIS = 1000;
    /** The fade-in of {@code ModalOverlay.show}; the card is fully visible after it. */
    private static final long FADE_MILLIS = ModalOverlay.FADE_MILLIS;
    /** Cards measured before the test stops playing. */
    private static final int CARDS_TO_MEASURE = 5;
    /** Upper limit on the playing time, so a broken game cannot hang the build. */
    private static final long TIMEOUT_MILLIS = 120_000;

    private NavigationController nav;
    private final long[] cardAddedAt = {-1};

    @BeforeEach
    void setUp() throws Exception {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: NavigationController owns a JFrame");
        Animations.instant = true;
        onEdt(() -> {
            nav = new NavigationController();
            nav.setExitHandler(() -> { });
            nav.frame().getLayeredPane().addContainerListener(new ContainerAdapter() {
                @Override
                public void componentAdded(ContainerEvent e) {
                    if (e.getChild() instanceof ModalOverlay overlay
                            && (overlay.card() instanceof QuestionDialog || overlay.card() instanceof SurpriseDialog)) {
                        cardAddedAt[0] = System.nanoTime();
                    }
                }
            });
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        Animations.instant = true; // no timers left running while the game is closed
        if (nav != null) {
            onEdt(() -> {
                nav.game().stop();
                ModalOverlay.closeAll();
                nav.frame().dispose();
            });
        }
        Animations.instant = false;
    }

    @Test
    @DisplayName("NFR-05 (end to end): the question or surprise card opens within 1 s after the piece stops, "
            + "with real animations in a running Medium game")
    void cardOpensWithinOneSecondOfThePieceStopping() throws Exception {
        onEdt(() -> nav.startGame(new GameSettings(Difficulty.MEDIUM, List.of(
                new GameSettings.PlayerSetup("Rakan", PlayerColor.RED),
                new GameSettings.PlayerSetup("Mohamed", PlayerColor.YELLOW),
                new GameSettings.PlayerSetup("Shafeek", PlayerColor.GREEN))), new Random(11)));
        GameController game = nav.game();
        GameModel model = game.model();

        List<Long> latencies = new ArrayList<>();
        long deadline = System.nanoTime() + TIMEOUT_MILLIS * 1_000_000;
        int answers = 0;
        while (latencies.size() < CARDS_TO_MEASURE && !model.isGameOver()) {
            assertTrue(System.nanoTime() < deadline, "timed out after measuring " + latencies.size() + " cards");
            ModalOverlay open = call(ModalOverlay::top);
            if (open != null) {
                answer(open, answers++); // instant mode: the effect resolves inside the call
                continue;
            }
            if (call(() -> model.legalMoves().isEmpty())) {
                onEdt(game::roll);
                continue;
            }

            // A dice move with the real animation.
            Piece piece = call(() -> model.legalMoves().keySet().iterator().next());
            int from = call(piece::progress);
            int castled = call(() -> piecesInCastle(model, piece.color()));
            long[] start = new long[1];
            cardAddedAt[0] = -1;
            Animations.instant = false;
            onEdt(() -> {
                start[0] = System.nanoTime();
                game.pieceSelected(piece);
            });
            waitUntil(() -> !game.isBusy() || ModalOverlay.top() != null || model.isGameOver(), deadline);
            Animations.instant = true;

            boolean cardOpened = cardAddedAt[0] >= 0;
            boolean measurable = from != Piece.IN_CASTLE && call(() -> piecesInCastle(model, piece.color())) == castled;
            if (cardOpened && measurable) {
                int steps = call(piece::progress) - from;
                long bound = (cardAddedAt[0] - start[0]) / 1_000_000 - BoardComponent.moveMillis(steps);
                latencies.add(bound);
            }
        }

        assertFalse(latencies.isEmpty(), "no question or surprise card opened after a measurable move");
        long worst = latencies.stream().mapToLong(Long::longValue).max().orElseThrow();
        System.out.println("[NFR-05] stop-to-card upper bounds (ms, before the " + FADE_MILLIS + " ms fade): "
                + latencies);
        assertTrue(worst + FADE_MILLIS < LIMIT_MILLIS, "NFR-05: the slowest card was fully visible "
                + (worst + FADE_MILLIS) + " ms after the piece stopped; all: " + latencies);
    }

    // ------------------------------------------------------------------ helpers

    /** Answers the open card as a player would, in instant mode so the effect move resolves inside the call. */
    private static void answer(ModalOverlay open, int count) throws Exception {
        onEdt(() -> {
            if (open.card() instanceof QuestionDialog question) {
                question.submit(count % Question.ANSWER_COUNT);
                question.continueButton().doClick();
            } else {
                SurpriseDialog surprise = assertInstanceOf(SurpriseDialog.class, open.card());
                if (surprise.targetCount() > 0) {
                    surprise.targetChip(0).doClick();
                }
                surprise.confirm();
            }
        });
    }

    /** Pieces of the other players that are in their castle (a capture sends one back, FR-26). */
    private static int piecesInCastle(GameModel model, PlayerColor mover) {
        int n = 0;
        for (Player p : model.players()) {
            if (p.color() != mover) {
                for (Piece piece : p.pieces()) {
                    if (piece.inCastle()) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    /** Polls a condition on the Swing thread until it holds; the animation timers run in between. */
    private static void waitUntil(BooleanSupplier condition, long deadline) throws Exception {
        while (!call(condition::getAsBoolean)) {
            assertTrue(System.nanoTime() < deadline, "timed out waiting for the move to finish");
            Thread.sleep(5);
        }
    }

    private static <T> T call(java.util.concurrent.Callable<T> body) throws Exception {
        List<T> out = new ArrayList<>(1);
        onEdt(() -> out.add(body.call()));
        return out.get(0);
    }

    private static void onEdt(ThrowingRunnable body) throws Exception {
        Throwable[] failure = new Throwable[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    body.run();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            });
        } catch (InvocationTargetException e) {
            throw new AssertionError(e.getCause());
        }
        if (failure[0] instanceof Error e) {
            throw e;
        }
        if (failure[0] instanceof Exception e) {
            throw e;
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
