package Controller;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;

import javax.swing.SwingUtilities;

import Model.CourseQuestions;
import Model.Difficulty;
import Model.GameClock;
import Model.GameModel;
import Model.GameSettings;
import Model.HistoryStore;
import Model.InMemoryAdminAccountStore;
import Model.InMemoryQuestionRepository;
import Model.PlayerColor;
import View.QuestionDialog;
import View.SurpriseDialog;
import View.components.Animations;
import View.components.ModalOverlay;
import View.components.Theme;

/**
 * Bonus B17 demo, started by {@code tools/demo-replay.ps1}: plays a Medium match automatically with a fixed seed
 * and leaves its real results screen open, so the replay can be shown at once. Questions and the administrator
 * account are in memory and the history goes to a temporary file, so {@code data/} is never touched. It is not
 * part of the game or its JAR. {@code --check} plays the match and exits without showing a window.
 *
 * <p>Owner: Mohamed Zereny.
 */
public final class ReplayDemo {

    private static final long SEED = 4;
    /** The demo's window, so that an automated check can compare the screen with the match. */
    static NavigationController running;

    private ReplayDemo() {
    }

    public static void main(String[] args) throws Exception {
        boolean check = args.length > 0 && args[0].equals("--check");
        Path temp = Files.createTempDirectory("ludo-replay-demo");
        SwingUtilities.invokeAndWait(() -> {
            Theme.installLookAndFeel();
            NavigationController nav = new NavigationController(
                    new InMemoryQuestionRepository(CourseQuestions.all()), new InMemoryAdminAccountStore());
            HistoryStore history = new HistoryStore(temp.resolve("Game.csv"));
            nav.game().useHistory(history);
            running = nav;
            nav.frame().setTitle("DEMO (automatic match, nothing is saved) - Educational Ludo");
            Animations.instant = true;
            play(nav);
            Animations.instant = false;
            GameModel model = nav.game().model();
            nav.showResults(model.ranking(), model.difficulty(), GameClock.format(model.clock().elapsedMillis()));
            if (check) {
                try {
                    System.out.println("DEMO ready: " + nav.currentScreen() + ", replay "
                            + (nav.game().matchRecord() != null) + ", saved games " + history.load().games().size());
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
                nav.frame().dispose();
            } else {
                nav.frame().pack();
                nav.frame().setSize(1024, 700);
                nav.frame().setLocationRelativeTo(null);
                nav.frame().setVisible(true);
            }
        });
        if (check) {
            System.exit(0);
        }
    }

    private static void play(NavigationController nav) {
        nav.startGame(new GameSettings(Difficulty.MEDIUM, List.of(
                new GameSettings.PlayerSetup("Demo Red", PlayerColor.RED),
                new GameSettings.PlayerSetup("Demo Green", PlayerColor.GREEN),
                new GameSettings.PlayerSetup("Demo Yellow", PlayerColor.YELLOW))), SEED);
        GameModel model = nav.game().model();
        Random choices = new Random(SEED);
        while (!model.isGameOver()) {
            ModalOverlay open = ModalOverlay.top();
            if (open == null && !model.legalMoves().isEmpty()) {
                nav.game().pieceSelected(model.legalMoves().keySet().iterator().next());
            } else if (open == null) {
                nav.game().roll();
            } else if (open.card() instanceof QuestionDialog card) {
                card.submit(choices.nextInt(4));
                card.continueButton().doClick();
            } else {
                SurpriseDialog card = (SurpriseDialog) open.card();
                if (card.targetCount() > 0) {
                    card.targetChip(0).doClick();
                }
                card.confirm();
            }
        }
    }
}
