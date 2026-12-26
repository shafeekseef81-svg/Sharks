package View;

import View.components.Animations;
import View.components.DiceComponent;
import View.components.VisualEvents;
import View.components.BoardComponent;
import Model.DiceRoll;
import Model.DieType;
import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.Piece;
import Model.PiecePlacement;
import Model.Player;
import Model.PlayerColor;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The hooks that let other features follow the animations, without being able to change them. */
class AnimationEventsTest {

    private final boolean instant = Animations.instant;
    private final List<VisualEvents.Type> seen = new ArrayList<>();
    private final List<Runnable> stops = new ArrayList<>();

    @BeforeEach
    void listen() {
        Animations.instant = true;
    }

    @AfterEach
    void stopListening() {
        stops.forEach(Runnable::run);
        Animations.instant = instant;
    }

    @Test
    void aSixAndTheTurnAreReportedWithoutChangingTheGame() throws Exception {
        GameModel game = game();
        Player before = game.currentPlayer();
        stops.add(VisualEvents.observe(seen::add));
        SwingUtilities.invokeAndWait(() -> {
            GameBoardView view = new GameBoardView();
            view.bind(game);
            view.showRoll(new DiceRoll(6, DieType.NONE, 0, 6, false, false));
        });
        assertTrue(seen.contains(VisualEvents.Type.SIX_ROLLED));
        assertTrue(seen.contains(VisualEvents.Type.TURN_CHANGED));
        assertSame(before, game.currentPlayer(), "showing a roll plays no turn");
    }

    @Test
    void aLandingOnAProtectedSquareIsReportedAndMovesNoPiece() throws Exception {
        GameModel game = game();
        Piece piece = game.currentPlayer().pieces().get(0);
        PiecePlacement.place(piece, 0);                       // the start square is protected (FR-27)
        stops.add(VisualEvents.observe(seen::add));
        SwingUtilities.invokeAndWait(() -> {
            BoardComponent board = new BoardComponent();
            board.setGame(game);
            board.animateAlong(piece, List.of(game.board().cellAt(piece.color(), 1),
                    game.board().cellAt(piece.color(), 0)), () -> { });
        });
        assertTrue(seen.contains(VisualEvents.Type.SHARK_PROTECTED));
        assertEquals(0, piece.progress());
    }

    @Test
    void aNameTheDisplayFaceCannotShowIsNeverDrawnAsBoxes() {
        for (String name : new String[] {"Dana", "דנה כהן", "عبد الرحمن"}) {
            assertEquals(-1, View.components.Theme.brandFor(name, 26f).canDisplayUpTo(name), name);
        }
    }

    private static GameModel game() {
        return new GameModel(new GameSettings(Difficulty.EASY, List.of(
                new GameSettings.PlayerSetup("Dana", PlayerColor.RED),
                new GameSettings.PlayerSetup("Noa", PlayerColor.GREEN))), new Random(5));
    }

    private void roll(Runnable done) throws Exception {
        SwingUtilities.invokeAndWait(() -> new DiceComponent(DieType.REGULAR, 74).roll(4, done));
    }

    @Test
    void aRollReportsItsStartAndItsResult() throws Exception {
        stops.add(VisualEvents.observe(seen::add));
        roll(() -> { });
        assertEquals(List.of(VisualEvents.Type.DICE_ROLL_STARTED, VisualEvents.Type.DICE_LANDED), seen);
    }

    @Test
    void aFailingListenerDoesNotStopTheRollOrTheOtherListeners() throws Exception {
        stops.add(VisualEvents.observe(type -> {
            throw new IllegalStateException("broken listener");
        }));
        stops.add(VisualEvents.observe(seen::add));
        int[] finished = {0};
        roll(() -> finished[0]++);
        assertEquals(1, finished[0], "the game still hears that the roll ended");
        assertEquals(2, seen.size());
    }

    @Test
    void aRemovedListenerHearsNothing() throws Exception {
        VisualEvents.observe(seen::add).run();
        roll(() -> { });
        assertEquals(List.of(), seen);
    }
}
