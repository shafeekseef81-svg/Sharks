package Controller;

import View.OceanConfirmDialog;
import java.awt.BasicStroke;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.Function;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;

import View.audio.AudioDirector;
import View.components.Icons;
import View.components.ModalOverlay;
import View.components.Theme;
import View.components.VisualEvents;
import Model.AdminAccount;
import Model.AdminAccountStore;
import Model.AdminAuthenticator;
import Model.CourseQuestions;
import Model.DataStoreException;
import Model.GameRecord;
import Model.HistoryExporter;
import Model.Difficulty;
import Model.H2AdminAccountStore;
import Model.H2QuestionRepository;
import Model.PasswordHasher;
import Model.QuestionBank;
import Model.QuestionRepository;
import Model.SharksDatabase;
import View.AdminLoginView;
import View.QuestionManagementView;
import Model.GameSettings;
import Model.GameModel;
import Model.Player;
import Model.PlayerColor;
import View.ConfirmDialog;
import View.GameBoardView;
import View.GameHistoryView;
import View.GameResultsView;
import View.GameSetupView;
import View.HowToPlayView;
import View.MainMenuView;
import View.ScreenView;
import View.StatisticsView;

/**
 * Owns the window and moves between screens (FR-01..FR-03), and shows modal dialogs.
 *
 * <p>Owner: Rakan Ziyan (Task 02). In Iteration 3 every menu option opens its screen (FR-01, FR-02): Game
 * History (T3-05, Shafeek), and Question Management through the administrator login (T3-03, T3-04, Mohamed).
 * Assignment 7 adds How to Play (bonus B12, Rakan), and Statistics opened from Game History (B14, Rakan) with
 * Export to Excel there (B15, Rakan). Bonus B22 (Rakan): every screen tells the {@link AudioDirector} where the
 * player is, so the music and the ambience follow the screens; a screen change and every button press are
 * announced through {@link VisualEvents}, which gives them their sounds.
 */
public final class NavigationController {

    public static final String MENU = "menu";
    public static final String SETUP = "setup";
    public static final String GAME = "game";
    public static final String RESULTS = "results";
    public static final String HISTORY = "history";
    public static final String ADMIN_LOGIN = "adminLogin";
    public static final String QUESTIONS = "questions";
    /** Bonus B12: the rules screen. */
    public static final String HOW_TO_PLAY = "howToPlay";
    /** Bonus B14: the Statistics screen, opened from Game History. */
    public static final String STATISTICS = "statistics";
    /** Bonus B17: Match Replay, opened from the results. */
    public static final String REPLAY = "replay";

    private final JFrame frame = new JFrame("Educational Ludo - Team Sharks");
    private final CardLayout cardLayout = new CardLayout();
    private final JPanel cards = new JPanel(cardLayout);
    private final Map<String, JComponent> screens = new HashMap<>();
    private final MainMenuView menuView;
    private final GameSetupView setupView;
    private final GameResultsView resultsView;
    private final GameHistoryView historyView;
    private final HowToPlayView howToPlayView;
    private final StatisticsView statisticsView;
    private final GameController game;
    private final ReplayController replay = new ReplayController(this::closeReplay);
    private final QuestionRepository questionStore;
    private final AdminAccountStore accountStore;
    /** The one database both stores use, or null when the stores were given (tests); see {@link #reportRecovery}. */
    private final SharksDatabase database;
    private boolean recoveryReported;
    private AdminLoginView loginView;
    private AdminLoginController login;
    private QuestionManagementView questionsView;
    private QuestionManagementController questions;
    private GameBoardView gameView;
    private GameSettings lastSettings;
    private String current;
    /** B22: music and ambience by screen. */
    private final AudioDirector audio = AudioDirector.shared();
    /** B22: the results are shown again after a replay: no victory music and no whoosh (as B17's sequence). */
    private boolean quietResults;
    /** B15: asks where to save the export; null means cancelled. Tests replace it. */
    private Function<String, Path> exportChooser = this::chooseExportFile;
    private Runnable exitHandler = () -> {
        frame.dispose();
        System.exit(0);
    };

    /** Builds the window and all screens, with the encrypted database next to the program (T3-01, NFR-22). */
    public NavigationController() {
        this(SharksDatabase.nextToTheProgram());
    }

    /** Both stores share one {@link SharksDatabase}, so the file is opened, checked and recovered once. */
    private NavigationController(SharksDatabase db) {
        this(new H2QuestionRepository(db, CourseQuestions.all()), new H2AdminAccountStore(db), db);
    }

    /**
     * Builds the window with the given stores (tests use ones in a temporary folder or in memory).
     *
     * @param questionStore the question bank (FR-56..FR-62); read again at the start of every game (FR-61)
     * @param accountStore  the administrator account (FR-55, FR-65)
     */
    public NavigationController(QuestionRepository questionStore, AdminAccountStore accountStore) {
        this(questionStore, accountStore, null);
    }

    /**
     * @param database the database behind both stores, so a damaged file that was moved aside is reported
     *                 (NFR-11); null if there is none to report
     */
    NavigationController(QuestionRepository questionStore, AdminAccountStore accountStore, SharksDatabase database) {
        this.questionStore = questionStore;
        this.accountStore = accountStore;
        this.database = database;
        this.game = new GameController(this);

        menuView = new MainMenuView(previewGame());
        menuView.setActions(this::showSetup, this::showHistory, this::openQuestionManagement, this::requestExit);
        setupView = new GameSetupView();
        setupView.setBackAction(this::showMainMenu);
        setupView.setStartHandler((difficulty, players) -> {
            List<GameSettings.FieldError> errors = GameSettings.validate(difficulty, players);
            if (errors.isEmpty()) {
                startGame(new GameSettings(difficulty, players));
            }
            return errors;
        });
        resultsView = new GameResultsView();
        resultsView.setActions(this::playAgain, this::showMainMenu);
        resultsView.setReplayAction(this::showReplay);
        historyView = new GameHistoryView();
        historyView.setBackAction(this::showMainMenu);
        // The screen reads the store that completed games are saved to, every time it opens (FR-49).
        historyView.setSource(() -> game.history().load());
        menuView.setHowToPlayAction(this::showHowToPlay);
        howToPlayView = new HowToPlayView();
        howToPlayView.setBackAction(this::showMainMenu);
        // B14: the statistics count the same history; Back returns to Game History.
        statisticsView = new StatisticsView();
        statisticsView.setSource(() -> game.history().load());
        statisticsView.setBackAction(this::showHistory);
        historyView.setStatisticsAction(this::showStatistics);
        historyView.setExportAction(this::exportHistory);

        register(MENU, menuView);
        register(SETUP, setupView);
        register(RESULTS, resultsView);
        register(HISTORY, historyView);
        register(HOW_TO_PLAY, howToPlayView);
        register(STATISTICS, statisticsView);
        register(REPLAY, replay.view());

        frame.setContentPane(cards);
        frame.setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        frame.addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (GAME.equals(current)) {
                    confirmLeaveGame(exitHandler);
                } else {
                    exitHandler.run();
                }
            }
        });
        List<Image> icons = new ArrayList<>();
        for (int size : new int[] {16, 24, 32, 48, 64, 128}) {
            icons.add(appIcon(size));
        }
        frame.setIconImages(icons);
        frame.setMinimumSize(new Dimension(1024, 640));
        VisualEvents.watchButtons();            // B22: every button press, on every screen, is announced
        show(MENU);
    }

    private void register(String name, JComponent screen) {
        screens.put(name, screen);
        cards.add(screen, name);
    }

    // ------------------------------------------------------------------ navigation

    private void show(String name) {
        ModalOverlay.closeAll();
        boolean backFromReplay = RESULTS.equals(name) && quietResults;
        if (current != null && !name.equals(current) && !backFromReplay) {
            VisualEvents.fire(VisualEvents.Event.SCREEN_SHOWN);
        }
        current = name;
        playSceneOf(name);
        cardLayout.show(cards, name);
        JComponent screen = screens.get(name);
        frame.getRootPane().setDefaultButton(defaultButtonOf(screen));
        if (screen instanceof ScreenView sv) {
            sv.onShow();
        }
        cards.revalidate();
        cards.repaint();
    }

    /** B22: the music and ambience of a screen; the menu's own screens keep the menu's music. */
    private void playSceneOf(String name) {
        switch (name) {
            case SETUP -> audio.scene(AudioDirector.Scene.SETUP);
            case GAME -> audio.game(lastSettings == null ? Difficulty.EASY : lastSettings.difficulty());
            case RESULTS -> audio.scene(quietResults ? AudioDirector.Scene.RESULTS : AudioDirector.Scene.VICTORY);
            case REPLAY -> audio.replay(game.model() == null ? Difficulty.EASY : game.model().difficulty());
            default -> audio.scene(AudioDirector.Scene.MENU);
        }
    }

    private static JButton defaultButtonOf(JComponent screen) {
        return screen instanceof ScreenView sv ? sv.defaultButton() : null;
    }

    public void showMainMenu() {
        game.stop();
        show(MENU);
    }

    public void showSetup() {
        show(SETUP);
    }

    /** Game History (FR-49, FR-50): the completed games, newest first, with a level filter (T3-05). */
    public void showHistory() {
        show(HISTORY);
    }

    /** Bonus B12: the goal, a turn, the squares, the dice of each level and the keys. */
    public void showHowToPlay() {
        show(HOW_TO_PLAY);
    }

    /** Bonus B14: the Hall of Fame and the level records of the game history. */
    public void showStatistics() {
        show(STATISTICS);
    }

    /**
     * Bonus B15: saves the games the Game History screen shows (its level filter applies) to a CSV file that
     * Excel opens with Hebrew names intact. Asks where to save it, asks before replacing a file, and says what
     * happened. A file that cannot be written is reported; the program goes on (NFR-11).
     */
    public void exportHistory() {
        List<GameRecord> games = historyView.shownGames();
        if (games.isEmpty()) {
            info("Export to Excel", "There are no games to export.", Icons.Type.INFO);
            return;
        }
        Path chosen = exportChooser.apply(HistoryExporter.defaultFileName(LocalDate.now()));
        if (chosen == null) {
            return;
        }
        Path target = chosen.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".csv")
                ? chosen : chosen.resolveSibling(chosen.getFileName() + ".csv");
        if (Files.exists(target)) {
            confirm("Replace the file?", target.getFileName() + " already exists. Replace it with the games "
                    + "shown now?", "Replace", "Cancel", false, Icons.Type.WARNING, () -> writeExport(target, games));
        } else {
            writeExport(target, games);
        }
    }

    private void writeExport(Path target, List<GameRecord> games) {
        try {
            HistoryExporter.write(target, games);
            info("Export to Excel", (games.size() == 1 ? "1 game was" : games.size() + " games were")
                    + " saved to " + target.toAbsolutePath() + ". Open it with Excel.", Icons.Type.CHECK);
        } catch (IOException | RuntimeException e) {
            String reason = e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
            info("Export to Excel", "The file could not be saved (" + reason + "). If it is open in Excel, close "
                    + "it, or choose another folder, and try again.", Icons.Type.WARNING);
        }
    }

    /** The save dialog of the export, in the user's documents folder with the suggested name. */
    private Path chooseExportFile(String suggestedName) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export the game history for Excel");
        chooser.setFileFilter(new FileNameExtensionFilter("CSV for Excel (*.csv)", "csv"));
        chooser.setSelectedFile(new File(chooser.getCurrentDirectory(), suggestedName));
        return chooser.showSaveDialog(frame) == JFileChooser.APPROVE_OPTION ? chooser.getSelectedFile().toPath() : null;
    }

    /** Tests only: answers the save dialog of the export (null = cancel). */
    void setExportChooser(Function<String, Path> chooser) {
        this.exportChooser = chooser;
    }

    /**
     * Question Management (FR-02, FR-51): always through the administrator login (FR-54), even if the last
     * session was not logged out. The screens are made on first use, so the database is not opened before it
     * is needed.
     */
    public void openQuestionManagement() {
        if (login == null) {
            // A monotonic clock, as in AdminAuthenticator.forPredefinedAccount: a clock change cannot end a lock.
            AdminAuthenticator auth = new AdminAuthenticator(loadAccount(), new PasswordHasher(),
                    () -> System.nanoTime() / 1_000_000);
            loginView = new AdminLoginView();
            questionsView = new QuestionManagementView();
            login = new AdminLoginController(loginView, auth, this::showQuestions, this::showMainMenu);
            questions = new QuestionManagementController(questionsView, questionStore, auth, accountStore,
                    this::showMainMenu);
            register(ADMIN_LOGIN, loginView);
            register(QUESTIONS, questionsView);
        }
        show(ADMIN_LOGIN);
        login.show();
        reportRecovery();
    }

    /**
     * NFR-11: if the database file was damaged, it was moved aside and a new one was made with the course
     * questions. Say so once, so the administrator knows that earlier changes to the questions are not there.
     */
    private void reportRecovery() {
        if (database == null || recoveryReported) {
            return;
        }
        database.recoveredFrom().ifPresent(aside -> {
            recoveryReported = true;
            info("Questions", "The question database was damaged, so a new one was made with the built-in "
                    + "questions. The damaged file was kept as " + aside.getFileName() + " in the data folder.",
                    Icons.Type.WARNING);
        });
    }

    private void showQuestions() {
        show(QUESTIONS);
        questions.show();
    }

    /** NFR-11: if the stored account cannot be read, the predefined one is used and the game still starts. */
    private AdminAccount loadAccount() {
        try {
            return accountStore.load();
        } catch (DataStoreException e) {
            return AdminAccount.PREDEFINED;
        }
    }

    /**
     * The questions of the next game (FR-61): the database's. If it cannot be read, or a level has no
     * question, the built-in course questions are used instead and {@code fallback[0]} is set (NFR-11).
     */
    QuestionBank questionBankForNextGame(boolean[] fallback) {
        try {
            QuestionBank bank = questionStore.loadBank();
            for (Difficulty level : Difficulty.values()) {
                if (bank.byLevel(level).isEmpty()) {
                    throw new IllegalArgumentException("no " + level.label() + " question");
                }
            }
            return bank;
        } catch (DataStoreException | IllegalArgumentException e) {
            fallback[0] = true;
            return QuestionBank.ofCourseQuestions();
        }
    }

    /** Starts a game with validated settings (names, colours and level are fixed from now on, FR-09). */
    public void startGame(GameSettings settings) {
        startGame(settings, new Random().nextLong());
    }

    /** B17: starts a game from a seed, so that it can be replayed afterwards. */
    public void startGame(GameSettings settings, long seed) {
        startGame(settings, bank -> game.newGame(settings, seed, bank));
    }

    /**
     * Starts a game with a given random generator (tests use a fixed seed).
     *
     * @param settings validated settings
     * @param random   random source for the board and the dice
     */
    public void startGame(GameSettings settings, Random random) {
        startGame(settings, bank -> game.newGame(settings, random, bank));
    }

    private void startGame(GameSettings settings, Function<QuestionBank, GameBoardView> newGame) {
        lastSettings = settings;
        boolean[] fallback = {false};
        GameBoardView view = newGame.apply(questionBankForNextGame(fallback));
        if (gameView != null) {
            cards.remove(gameView);
        }
        gameView = view;
        register(GAME, view);
        show(GAME);
        if (fallback[0]) {
            info("Questions", "The saved questions could not be read, so this game uses the built-in questions.",
                    Icons.Type.WARNING);
        } else {
            reportRecovery();
        }
    }

    private void playAgain() {
        if (lastSettings != null) {
            startGame(lastSettings);
        } else {
            showSetup();
        }
    }

    /**
     * Shows the results screen (FR-47).
     *
     * @param ranking      players in finishing order
     * @param difficulty   the game level
     * @param durationText the game duration as HH:MM:SS
     */
    public void showResults(List<Player> ranking, Difficulty difficulty, String durationText) {
        resultsView.showResults(ranking, difficulty, durationText);
        resultsView.setReplayAvailable(game.matchRecord() != null);
        resultsView.setMatch(game.matchRecord());                 // B18: the Bug Hunter and the topics
        quietResults = false;
        show(RESULTS);
    }

    /** B17: replays the match that just finished. */
    private void showReplay() {
        try {
            replay.open(game.matchRecord());
        } catch (IllegalStateException e) {
            info("Match Replay", "This match cannot be replayed.", Icons.Type.WARNING);
            return;
        }
        show(REPLAY);
    }

    /** B17: back to the same results; the victory sequence does not start again. */
    private void closeReplay() {
        resultsView.keepOnNextShow();
        quietResults = true;
        show(RESULTS);
    }

    /** Leaving a running game needs a confirmation and the game is not saved (FR-03). */
    public void confirmLeaveGame(Runnable afterLeaving) {
        confirm("Leave this game?",
                "The game is still running. If you leave now, it will not be saved to the game history.",
                "Leave Game", "Keep Playing", true, Icons.Type.WARNING, () -> {
                    game.stop();
                    afterLeaving.run();
                });
    }

    public void requestExit() {
        confirm("Exit Educational Ludo?", "The application will close.", "Exit", "Cancel", false,
                Icons.Type.EXIT, exitHandler);
    }

    public void setExitHandler(Runnable exitHandler) {
        this.exitHandler = exitHandler;
    }

    // ------------------------------------------------------------------ dialogs

    /** Shows a card in a modal overlay; Enter is routed to the card while it is open. */
    public ModalOverlay overlay(JComponent card) {
        frame.getRootPane().setDefaultButton(null);
        ModalOverlay overlay = ModalOverlay.show(frame.getLayeredPane(), card);
        overlay.setOnClose(() -> {
            if (ModalOverlay.openCount() == 0) {
                frame.getRootPane().setDefaultButton(defaultButtonOf(screens.get(current)));
            }
        });
        return overlay;
    }

    public void confirm(String title, String message, String confirmText, String cancelText, boolean danger,
                        Icons.Type icon, Runnable onConfirm) {
        ModalOverlay[] holder = new ModalOverlay[1];
        ConfirmDialog dialog = new OceanConfirmDialog(title, message, confirmText, cancelText, danger, icon, () -> {
            holder[0].close();
            onConfirm.run();
        }, () -> holder[0].close());
        holder[0] = overlay(dialog);
        holder[0].setOnEscape(() -> holder[0].close());
    }

    public void info(String title, String message, Icons.Type icon) {
        ModalOverlay[] holder = new ModalOverlay[1];
        ConfirmDialog dialog = new OceanConfirmDialog(title, message, "OK", null, false, icon, () -> holder[0].close(),
                () -> holder[0].close());
        holder[0] = overlay(dialog);
        holder[0].setOnEscape(() -> holder[0].close());
    }

    // ------------------------------------------------------------------ accessors

    public JFrame frame() {
        return frame;
    }

    public String currentScreen() {
        return current;
    }

    public GameController game() {
        return game;
    }

    public MainMenuView menuView() {
        return menuView;
    }

    public GameSetupView setupView() {
        return setupView;
    }

    public GameBoardView gameView() {
        return gameView;
    }

    public GameResultsView resultsView() {
        return resultsView;
    }

    public GameHistoryView historyView() {
        return historyView;
    }

    ReplayController replayController() {
        return replay;
    }

    public HowToPlayView howToPlayView() {
        return howToPlayView;
    }

    public StatisticsView statisticsView() {
        return statisticsView;
    }

    // ------------------------------------------------------------------ helpers

    /** Decorative board for the main menu: a new Easy board with all pieces in their castles. */
    private static GameModel previewGame() {
        List<GameSettings.PlayerSetup> players = List.of(
                new GameSettings.PlayerSetup("Red", PlayerColor.RED),
                new GameSettings.PlayerSetup("Green", PlayerColor.GREEN),
                new GameSettings.PlayerSetup("Yellow", PlayerColor.YELLOW),
                new GameSettings.PlayerSetup("Blue", PlayerColor.BLUE));
        return new GameModel(new GameSettings(Difficulty.EASY, players), new Random(2026));
    }

    /** Window icon: the four Ludo colours with a white die in the middle. */
    private static Image appIcon(int size) {
        BufferedImage img = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = img.createGraphics();
        Theme.antialias(g);
        double s = size;
        double r = s * 0.22;
        g.setClip(new RoundRectangle2D.Double(0, 0, s, s, r, r));
        PlayerColor[] colors = {PlayerColor.RED, PlayerColor.GREEN, PlayerColor.BLUE, PlayerColor.YELLOW};
        for (int i = 0; i < 4; i++) {
            g.setColor(Theme.player(colors[i]));
            g.fillRect((int) (i % 2 * s / 2), (int) (i / 2 * s / 2), (int) Math.ceil(s / 2), (int) Math.ceil(s / 2));
        }
        g.setClip(null);
        double d = s * 0.5;
        g.setColor(Color.WHITE);
        g.fill(new RoundRectangle2D.Double((s - d) / 2, (s - d) / 2, d, d, d * 0.3, d * 0.3));
        g.setColor(Theme.BOARD_LINE);
        g.setStroke(new BasicStroke((float) Math.max(1, s * 0.03)));
        g.draw(new RoundRectangle2D.Double((s - d) / 2, (s - d) / 2, d, d, d * 0.3, d * 0.3));
        double pip = d * 0.18;
        for (double[] p : new double[][] {{0.3, 0.3}, {0.5, 0.5}, {0.7, 0.7}}) {
            g.fill(new Ellipse2D.Double((s - d) / 2 + d * p[0] - pip / 2, (s - d) / 2 + d * p[1] - pip / 2, pip, pip));
        }
        g.dispose();
        return img;
    }
}
