package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import Model.Cell;
import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import View.components.BoardComponent;

/**
 * The time budgets of the swimming sharks, checked without a clock for every movement and capture a level allows:
 * NFR-04 (2 seconds) and the time the replay (B17) gives a step at 1x, 2x and 4x. Owner: Shafeek.
 */
class SwimTimingTest {

    private static final int NFR_04_MILLIS = 2000;
    /** Timer latency and repaints come on top of the budget. */
    private static final int LATENCY_MILLIS = 250;

    private static GameModel game(Difficulty level) {
        List<GameSettings.PlayerSetup> setups = new ArrayList<>();
        for (PlayerColor color : PlayerColor.values()) {
            setups.add(new GameSettings.PlayerSetup(color.name(), color));
        }
        return new GameModel(new GameSettings(level, setups), new Random(2026));
    }

    private static MoveResult move(Piece piece, MoveResult.Kind kind, List<Cell> cells, Cell from, Piece taken) {
        List<MoveResult.Capture> captures = taken == null ? List.of()
                : List.of(new MoveResult.Capture(taken, cells.get(cells.size() - 1)));
        return new MoveResult(piece, kind, 0, 0, cells, from, captures, null, false, false, false);
    }

    /** The movement and its capture together, as the board and the replay play them. */
    private static void fits(BoardComponent board, MoveResult r) {
        int total = board.movementMillis(r);
        for (MoveResult.Capture c : r.captures()) {
            int home = board.captureMillis(r, c);
            assertTrue(home >= 400, "the captured shark is still seen swimming: " + home + "ms");
            total += home;
        }
        String what = r.kind() + " of " + r.cells().size() + " cells, " + r.captures().size() + " captured: " + total + "ms";
        assertTrue(total <= NFR_04_MILLIS - LATENCY_MILLIS, "NFR-04, " + what);
        int given = r.captures().isEmpty() ? ReplayController.MOVE_MILLIS : ReplayController.CAPTURE_MILLIS;
        for (int speed : new int[] {1, 2, 4}) {
            assertTrue(total / speed < given / speed, "replay at " + speed + "x, " + what);
        }
        assertTrue(total < ReplayController.MIN_MOMENT_MILLIS - ReplayController.LEAD_MILLIS, "a highlight, " + what);
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("NFR-04, B17: every move of 1 to 30 squares fits its time, with and without a capture")
    void everyMoveFits(Difficulty level) {
        GameModel game = game(level);
        BoardComponent board = new BoardComponent();
        board.setGame(game);
        int checked = 0;
        for (Player player : game.players()) {
            List<Cell> path = game.board().path(player.color());
            Piece piece = player.pieces().get(0);
            for (int from = 0; from < path.size(); from++) {
                for (int steps = 1; steps <= 30 && from + steps < path.size(); steps++) {
                    List<Cell> cells = path.subList(from, from + steps + 1);
                    fits(board, move(piece, MoveResult.Kind.STEPS, cells, null, null));
                    if (from + steps >= game.board().homeStartIndex()) {
                        continue;                            // nobody is captured on a home path
                    }
                    for (Player other : game.players()) {
                        if (other != player) {
                            for (Piece taken : other.pieces()) {
                                fits(board, move(piece, MoveResult.Kind.STEPS, cells, null, taken));
                                checked++;
                            }
                        }
                    }
                }
            }
        }
        assertTrue(checked > 1000, "captures checked: " + checked);
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("NFR-04, B17: leaving the castle (with a capture), going back to it and the jump to the finish fit too")
    void everyJumpFits(Difficulty level) {
        GameModel game = game(level);
        BoardComponent board = new BoardComponent();
        board.setGame(game);
        for (Player player : game.players()) {
            List<Cell> path = game.board().path(player.color());
            for (Piece piece : player.pieces()) {
                fits(board, move(piece, MoveResult.Kind.EXIT_CASTLE, path.subList(0, 1), null, null));
                for (Player other : game.players()) {
                    if (other != player) {
                        fits(board, move(piece, MoveResult.Kind.EXIT_CASTLE, path.subList(0, 1), null,
                                other.pieces().get(0)));
                    }
                }
                for (Cell cell : path) {
                    fits(board, move(piece, MoveResult.Kind.TO_CASTLE, List.of(), cell, null));
                    fits(board, move(piece, MoveResult.Kind.TO_FINISH, List.of(), cell, null));
                }
            }
        }
    }

    @ParameterizedTest
    @EnumSource(Difficulty.class)
    @DisplayName("A capture after a short move keeps its full swim; only a long move makes it faster")
    void shortMovesKeepTheFullSwim(Difficulty level) {
        GameModel game = game(level);
        BoardComponent board = new BoardComponent();
        board.setGame(game);
        List<Cell> path = game.board().path(PlayerColor.RED);
        Piece red = game.playerOf(PlayerColor.RED).pieces().get(0);
        Piece green = game.playerOf(PlayerColor.GREEN).pieces().get(0);
        MoveResult near = move(red, MoveResult.Kind.STEPS, path.subList(0, 2), null, green);
        MoveResult far = move(red, MoveResult.Kind.STEPS, path.subList(0, 31), null, green);
        assertTrue(board.movementMillis(near) + board.captureMillis(near, near.captures().get(0))
                <= BoardComponent.MAX_TURN_MILLIS);
        assertTrue(board.captureMillis(near, near.captures().get(0)) >= 600, "not hurried");
        assertEquals(BoardComponent.MAX_MOVE_MILLIS, board.movementMillis(far), "the long move itself keeps its time");
    }
}
