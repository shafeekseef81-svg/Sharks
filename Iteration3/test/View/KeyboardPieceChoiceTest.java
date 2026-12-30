package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.swing.Action;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.GameModel;
import Model.GameSettings;
import Model.Piece;
import Model.PlayerColor;

/**
 * A piece can be chosen without the mouse: the keys 1-4 (also on the number pad) pick the movable piece with
 * that number. Only a piece that may move can be chosen, exactly as with a click (SRS FR-24).
 *
 * <p>Owner: Mohamed Zereny.
 */
class KeyboardPieceChoiceTest {

    private final List<Piece> chosen = new ArrayList<>();
    private GameModel game;
    private GameBoardView view;

    private void open() {
        game = new GameModel(new GameSettings(Difficulty.EASY, List.of(
                new GameSettings.PlayerSetup("Ann", PlayerColor.RED),
                new GameSettings.PlayerSetup("Ben", PlayerColor.GREEN))), new Random(2026));
        view = new GameBoardView();
        view.bind(game);
        view.board().setPieceListener(chosen::add);
    }

    private void offer(int... indexes) {
        Map<Piece, Integer> targets = new LinkedHashMap<>();
        for (int i : indexes) {
            targets.put(game.currentPlayer().pieces().get(i), 0);
        }
        view.board().setTargets(targets);
        view.board().setInteractive(true);
    }

    private void press(int key) {
        Object name = view.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).get(KeyStroke.getKeyStroke(key, 0));
        assertNotNull(name, "no binding for " + KeyEvent.getKeyText(key));
        Action action = view.getActionMap().get(name);
        action.actionPerformed(new ActionEvent(view, ActionEvent.ACTION_PERFORMED, ""));
    }

    @Test
    @DisplayName("1-4 and the number pad choose the movable piece with that number")
    void digitsChooseThatPiece() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open();
            offer(0, 2);
            press(KeyEvent.VK_3);
            press(KeyEvent.VK_NUMPAD1);
            assertEquals(List.of(game.currentPlayer().pieces().get(2), game.currentPlayer().pieces().get(0)),
                    chosen);
        });
    }

    @Test
    @DisplayName("a piece that may not move, or a board that is not waiting, ignores the key")
    void otherKeysDoNothing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            open();
            offer(0);
            press(KeyEvent.VK_2);
            view.board().setInteractive(false);
            press(KeyEvent.VK_1);
            assertEquals(List.of(), chosen);
        });
    }
}
