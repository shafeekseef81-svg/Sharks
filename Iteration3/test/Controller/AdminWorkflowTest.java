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
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicReference;

import javax.swing.AbstractButton;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIf;
import org.junit.jupiter.api.io.TempDir;

import Model.CourseQuestions;
import Model.Difficulty;
import Model.EffectQueue;
import Model.GameModel;
import Model.GameSettings;
import Model.H2AdminAccountStore;
import Model.H2QuestionRepository;
import Model.PasswordHasher;
import Model.Piece;
import Model.PlayerColor;
import Model.Question;
import Model.SharksDatabase;
import Model.SquareType;
import Model.SurprisePrompt;
import View.ChangePasswordDialog;
import View.QuestionFormDialog;
import View.components.ModalOverlay;

/**
 * The administrator workflow through the real window, screens and encrypted database (T3-01, T3-03, T3-04):
 * log in, add, edit and delete a question, change the password, log out; then a restart that keeps the
 * questions and the new password; then a game that asks the database's questions (FR-61).
 *
 * <p>The database is in a temporary folder with a test account, so the predefined password is never used.
 */
@EnabledIf("Model.SharksDatabase#isDriverAvailable")
class AdminWorkflowTest {

    private static final String USER = "admin";
    private static final String PASSWORD = "Demo1234";
    private static final String NEW_PASSWORD = "Changed789";

    @TempDir
    Path folder;

    private NavigationController nav;

    @BeforeEach
    void setUp() {
        assumeFalse(GraphicsEnvironment.isHeadless(), "needs a display: NavigationController owns a JFrame");
        new H2AdminAccountStore(new SharksDatabase(folder))
                .save(new PasswordHasher().createAccount(USER, PASSWORD.toCharArray()));
    }

    @AfterEach
    void tearDown() throws Exception {
        closeWindow();
    }

    /** A new window on the same folder, as after closing the program and starting it again. */
    private void start() throws Exception {
        closeWindow();
        SharksDatabase db = new SharksDatabase(folder);
        onEdt(() -> {
            nav = new NavigationController(new H2QuestionRepository(db, CourseQuestions.all()),
                    new H2AdminAccountStore(db));
            nav.setExitHandler(() -> { });
        });
    }

    private void closeWindow() throws Exception {
        if (nav != null) {
            NavigationController old = nav;
            onEdt(() -> {
                ModalOverlay.closeAll();
                old.frame().dispose();
            });
            nav = null;
        }
    }

    @Test
    @DisplayName("FR-02, FR-51..61, FR-55: login, add, edit, delete, password change and logout survive a restart")
    void theWholeAdministratorWorkflow() throws Exception {
        start();
        onEdt(() -> {
            click("menu.questions");
            assertEquals(NavigationController.ADMIN_LOGIN, nav.currentScreen(), "FR-02: through the login");
            logIn("Wrong9999");
            assertEquals(NavigationController.ADMIN_LOGIN, nav.currentScreen(), "FR-53: a wrong password stays");
            logIn(PASSWORD);
            assertEquals(NavigationController.QUESTIONS, nav.currentScreen());

            click("questions.add");
            QuestionFormDialog form = form();
            form.setLevel(Difficulty.MEDIUM);
            form.setQuestionText("Which test level checks two modules together?");
            form.setAnswer(0, "Unit testing");
            form.setAnswer(1, "Integration testing");
            form.setAnswer(2, "Acceptance testing");
            form.setAnswer(3, "Load testing");
            form.setCorrect(1);
            form.saveButton().doClick();
            assertEquals(0, ModalOverlay.openCount(), "a valid question closes the form");
        });
        Question added = byText(storedQuestions(), "Which test level checks two modules together?");
        assertEquals(1, added.correctIndex());

        onEdt(() -> {
            view().select(added.id());
            click("questions.edit");
            form().setQuestionText("Which test level checks two or more modules together?");
            form().saveButton().doClick();
            view().select("Q-001");
            click("questions.delete");
            click(ModalOverlay.top().card(), "dialog.confirm");

            click("questions.changePassword");
            ChangePasswordDialog dialog = assertInstanceOf(ChangePasswordDialog.class, ModalOverlay.top().card());
            dialog.type(PASSWORD, NEW_PASSWORD, NEW_PASSWORD);
            dialog.saveButton().doClick();
            assertEquals(0, ModalOverlay.openCount(), dialog.problemText());

            click("questions.logout");
            assertEquals(NavigationController.MENU, nav.currentScreen(), "FR-54: logout returns to the menu");
            click("menu.questions");
            assertEquals(NavigationController.ADMIN_LOGIN, nav.currentScreen(), "FR-54: the session has ended");
        });

        start();                                                           // the program is started again
        List<Question> afterRestart = storedQuestions();
        assertEquals(CourseQuestions.all().size(), afterRestart.size(), "one added, one deleted");
        assertEquals(added.id(), byText(afterRestart, "Which test level checks two or more modules together?").id(),
                "the edit kept the id");
        assertTrue(afterRestart.stream().noneMatch(q -> q.id().equals("Q-001")), "the deleted question is gone");
        onEdt(() -> {
            click("menu.questions");
            logIn(PASSWORD);
            assertEquals(NavigationController.ADMIN_LOGIN, nav.currentScreen(), "the old password is gone");
            nav.showMainMenu();
            click("menu.questions");
            logIn(NEW_PASSWORD);
            assertEquals(NavigationController.QUESTIONS, nav.currentScreen(), "FR-55: the new password persists");
        });
    }

    @Test
    @DisplayName("FR-61: a game asks the questions stored in the database")
    void aGameAsksTheDatabaseQuestions() throws Exception {
        H2QuestionRepository repository = new H2QuestionRepository(new SharksDatabase(folder), CourseQuestions.all());
        for (Question q : repository.loadAll()) {
            repository.save(new Question(q.id(), q.level(), "[DB] " + q.text(), q.answers(), q.correctIndex()));
        }
        start();
        AtomicReference<GameModel> model = new AtomicReference<>();
        onEdt(() -> {
            assertFalse(nav.questionBankForNextGame(new boolean[1]).all().isEmpty());
            nav.startGame(new GameSettings(Difficulty.HARD, List.of(
                    new GameSettings.PlayerSetup("Ann", PlayerColor.RED),
                    new GameSettings.PlayerSetup("Ben", PlayerColor.GREEN))), new Random(7));
            model.set(nav.game().model());
            nav.game().stop();
        });
        List<String> asked = askedQuestions(model.get(), new Random(11), 3);
        assertEquals(3, asked.size(), "the game reached three question squares");
        for (String text : asked) {
            assertTrue(text.startsWith("[DB] "), "asked a question that is not the database's: " + text);
        }
    }

    @Test
    @DisplayName("NFR-11: if the database cannot be read, the game still starts with the built-in questions")
    void anUnreadableDatabaseFallsBack() throws Exception {
        start();
        boolean[] fallback = {false};
        onEdt(() -> nav.questionBankForNextGame(fallback));
        assertFalse(fallback[0], "the seeded database is used");
        closeWindow();
        Model.QuestionRepository broken = new Model.QuestionRepository() {
            @Override public List<Question> loadAll() { throw failure(); }
            @Override public Model.QuestionBank loadBank() { throw failure(); }
            @Override public void save(Question q) { throw failure(); }
            @Override public void delete(String id) { throw failure(); }
            @Override public String nextId() { throw failure(); }
            private Model.DataStoreException failure() {
                return new Model.DataStoreException("simulated", new java.io.IOException("locked"));
            }
        };
        onEdt(() -> {
            nav = new NavigationController(broken, new H2AdminAccountStore(new SharksDatabase(folder)));
            nav.setExitHandler(() -> { });
            boolean[] used = {false};
            assertEquals(CourseQuestions.all().size(), nav.questionBankForNextGame(used).all().size());
            assertTrue(used[0], "the built-in questions are used");
        });
    }

    @Test
    @DisplayName("NFR-11, D-E: a damaged database file is moved aside, a new one is made, and this is said once")
    void aDamagedDatabaseIsReportedOnce() throws Exception {
        closeWindow();
        java.nio.file.Path file = folder.resolve(SharksDatabase.FILE_NAME + ".mv.db");
        try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(file.toFile(), "rw")) {
            f.seek(0);
            f.write(new byte[4096]);
        }
        SharksDatabase db = new SharksDatabase(folder);
        AtomicReference<String> shown = new AtomicReference<>("");
        onEdt(() -> {
            nav = new NavigationController(new H2QuestionRepository(db, CourseQuestions.all()),
                    new H2AdminAccountStore(db), db);
            nav.setExitHandler(() -> { });
            click("menu.questions");
            assertEquals(1, View.components.ModalOverlay.openCount(), "the administrator is told");
            shown.set(labels(View.components.ModalOverlay.top().card()));
            View.components.ModalOverlay.closeAll();
            nav.showMainMenu();
            click("menu.questions");
            assertEquals(0, View.components.ModalOverlay.openCount(), "only once");
        });
        assertTrue(shown.get().contains("damaged") && shown.get().contains(".damaged-"), shown.get());
        assertTrue(db.recoveredFrom().isPresent() && java.nio.file.Files.exists(db.recoveredFrom().get()),
                "the damaged file is kept");
    }

    /** All label texts under {@code root}, for checking what a dialog says. */
    private static String labels(Container root) {
        StringBuilder text = new StringBuilder();
        for (Component c : root.getComponents()) {
            if (c instanceof javax.swing.JLabel l && l.getText() != null) {
                text.append(l.getText()).append(' ');
            } else if (c instanceof javax.swing.text.JTextComponent t) {
                text.append(t.getText()).append(' ');
            }
            if (c instanceof Container sub) {
                text.append(labels(sub));
            }
        }
        return text.toString();
    }

    // --- helpers ---

    /** Plays with the Model alone until {@code count} questions were asked, answering the first answer. */
    private static List<String> askedQuestions(GameModel model, Random choice, int count) {
        List<String> asked = new ArrayList<>();
        for (int rolls = 0; asked.size() < count && !model.isGameOver(); rolls++) {
            assertTrue(rolls < 5000, "the game must reach question squares");
            model.roll();
            List<Piece> movable = new ArrayList<>(model.legalMoves().keySet());
            if (movable.isEmpty()) {
                continue;
            }
            model.move(movable.get(choice.nextInt(movable.size())));
            while (model.pendingEffect() != null) {
                EffectQueue.Activation waiting = model.pendingEffect();
                if (waiting.type() == SquareType.QUESTION) {
                    asked.add(model.pendingQuestion().text());
                    model.applyAnswer(model.judgeAnswer(0));
                } else {
                    SurprisePrompt prompt = model.pendingSurprise();
                    model.applySurprise(prompt.needsChoice()
                            ? model.resolveSurprise(prompt, prompt.targets().get(0))
                            : prompt.resolve());
                }
            }
        }
        return asked;
    }

    private List<Question> storedQuestions() {
        return new H2QuestionRepository(new SharksDatabase(folder), CourseQuestions.all()).loadAll();
    }

    private static Question byText(List<Question> questions, String text) {
        return questions.stream().filter(q -> q.text().equals(text)).findFirst()
                .orElseThrow(() -> new AssertionError("no stored question: " + text));
    }

    private void logIn(String password) {
        ((JTextField) find(nav.frame().getContentPane(), "login.username")).setText(USER);
        ((JPasswordField) find(nav.frame().getContentPane(), "login.password")).setText(password);
        click("login.submit");
    }

    private View.QuestionManagementView view() {
        View.QuestionManagementView v = questionsView(nav.frame().getContentPane());
        assertNotNull(v, "the question management screen exists");
        return v;
    }

    private static View.QuestionManagementView questionsView(Container root) {
        for (Component c : root.getComponents()) {
            if (c instanceof View.QuestionManagementView v) {
                return v;
            }
            if (c instanceof Container inner) {
                View.QuestionManagementView found = questionsView(inner);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static QuestionFormDialog form() {
        assertNotNull(ModalOverlay.top(), "the question form is open");
        return assertInstanceOf(QuestionFormDialog.class, ModalOverlay.top().card());
    }

    private void click(String name) {
        click(nav.frame().getContentPane(), name);
    }

    private static void click(Container root, String name) {
        Component c = find(root, name);
        assertTrue(c.isShowing() || c.isVisible(), name + " is visible");
        ((AbstractButton) c).doClick();
    }

    private static Component find(Container root, String name) {
        Component found = search(root, name);
        assertNotNull(found, "no component named " + name);
        return found;
    }

    private static Component search(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container inner) {
                Component found = search(inner, name);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }

    private static void onEdt(ThrowingRunnable r) throws Exception {
        AtomicReference<Throwable> failure = new AtomicReference<>();
        SwingUtilities.invokeAndWait(() -> {
            try {
                r.run();
            } catch (Throwable t) {
                failure.set(t);
            }
        });
        if (failure.get() instanceof Exception e) {
            throw e;
        }
        if (failure.get() instanceof Error e) {
            throw e;
        }
    }

    @FunctionalInterface
    private interface ThrowingRunnable {
        void run() throws Exception;
    }
}
