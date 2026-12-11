package Controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.AbstractButton;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.AdminAccount;
import Model.AdminAuthenticator;
import Model.CourseQuestions;
import Model.Difficulty;
import Model.InMemoryQuestionRepository;
import Model.PasswordHasher;
import Model.Question;
import Model.QuestionBank;
import View.ConfirmDialog;
import View.QuestionFormDialog;
import View.QuestionManagementView;
import View.components.Animations;
import View.components.ModalOverlay;

/**
 * T3-04 (#141): the question management screen with its controller and the admin session, on an in-memory
 * repository (the H2 one has the same contract, see H2QuestionRepositoryTest). Clicks go through the real
 * buttons.
 */
class QuestionManagementControllerTest {

    private static final String PASSWORD = "Demo1234";

    private InMemoryQuestionRepository repository;
    private AdminAuthenticator auth;
    private QuestionManagementView view;
    private QuestionManagementController controller;
    private JFrame frame;
    private final AtomicInteger left = new AtomicInteger();
    private final SavedAccount accounts = new SavedAccount();

    /** Test double of the account store: keeps the saved account; can fail once like a full disk. */
    private static final class SavedAccount implements Model.AdminAccountStore {
        AdminAccount stored;
        boolean failNext;

        @Override
        public AdminAccount load() {
            return stored;
        }

        @Override
        public void save(AdminAccount account) {
            if (failNext) {
                failNext = false;
                throw new Model.DataStoreException("simulated", new java.io.IOException("disk full"));
            }
            stored = account;
        }
    }

    @BeforeEach
    void setUp() throws Exception {
        Animations.instant = true;
        repository = new InMemoryQuestionRepository(CourseQuestions.all());
        AdminAccount account = new PasswordHasher().createAccount("admin", PASSWORD.toCharArray());
        auth = new AdminAuthenticator(account, new PasswordHasher(), () -> 0L);
        onEdt(() -> {
            view = new QuestionManagementView();
            frame = new JFrame();
            frame.setContentPane(view);
            frame.getLayeredPane().setSize(1264, 681);
            controller = new QuestionManagementController(view, repository, auth, accounts, left::incrementAndGet);
        });
    }

    @AfterEach
    void tearDown() throws Exception {
        onEdt(() -> {
            ModalOverlay.closeAll();
            frame.dispose();
        });
    }

    private void login() {
        assertEquals(AdminAuthenticator.LoginResult.SUCCESS, auth.login("admin", PASSWORD.toCharArray()));
    }

    @Test
    @DisplayName("FR-02, FR-54: without an administrator session the screen does not open")
    void noSessionNoScreen() throws Exception {
        onEdt(() -> assertThrows(IllegalStateException.class, controller::show));
        assertEquals(0, table().getRowCount(), "no question was shown");
    }

    @Test
    @DisplayName("FR-57, FR-62: every question is listed with its level and correct answer; the filter shows one level")
    void listsAndFilters() throws Exception {
        login();
        onEdt(controller::show);
        assertEquals(CourseQuestions.all().size(), table().getRowCount());
        Question first = CourseQuestions.all().get(0);
        assertEquals(first.id(), table().getValueAt(0, 0));
        assertEquals(first.level(), table().getValueAt(0, 2));
        assertTrue(table().getValueAt(0, 3).toString().endsWith(first.correctAnswer()));

        onEdt(() -> click("questions.filter.easy"));
        long easy = CourseQuestions.all().stream().filter(q -> q.level() == Difficulty.EASY).count();
        assertEquals(easy, table().getRowCount());
        for (int row = 0; row < table().getRowCount(); row++) {
            assertEquals(Difficulty.EASY, table().getValueAt(row, 2));
        }
        onEdt(() -> click("questions.filter.all"));
        assertEquals(CourseQuestions.all().size(), table().getRowCount());
    }

    @Test
    @DisplayName("FR-58, FR-61: a new question is saved at once with the next id, then selected and confirmed")
    void addsAQuestion() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            fill(form, "Which maintenance keeps software working on a new system?", Difficulty.MEDIUM, 1);
            form.saveButton().doClick();
        });
        Question saved = last();
        assertEquals("Q-040", saved.id());
        assertEquals(Difficulty.MEDIUM, saved.level());
        assertEquals("Adaptive", saved.correctAnswer());
        assertEquals(0, ModalOverlay.openCount(), "the form is closed");
        assertEquals(CourseQuestions.all().size() + 1, table().getRowCount());
        assertEquals("Q-040", view.selectedQuestion().id(), "the new question is selected");
        assertEquals("Question Q-040 added.", view.messageText());
    }

    @Test
    @DisplayName("FR-58: an incomplete form shows a message on each field to fix, saves nothing and stays open")
    void anIncompleteFormIsNotSaved() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            form.setAnswer(0, "Only one answer");
            form.saveButton().doClick();
            assertEquals(1, ModalOverlay.openCount(), "the form stays open");
            assertTrue(visibleText(form, "Enter the question."));
            assertTrue(visibleText(form, "Enter answer B."));
            assertTrue(visibleText(form, "Choose the level of the question."));
            assertTrue(visibleText(form, "Mark the correct answer."));
        });
        assertEquals(CourseQuestions.all().size(), repository.loadAll().size(), "nothing was saved");
    }

    @Test
    @DisplayName("FR-59: editing keeps the id and replaces the question; the count does not change")
    void editsAQuestion() throws Exception {
        login();
        Question first = CourseQuestions.all().get(0);
        onEdt(() -> {
            controller.show();
            controller.edit(first);
            QuestionFormDialog form = form();
            form.setQuestionText(first.text() + " (edited)");
            form.saveButton().doClick();
        });
        List<Question> all = repository.loadAll();
        assertEquals(CourseQuestions.all().size(), all.size());
        assertEquals(first.text() + " (edited)", all.get(0).text());
        assertEquals(first.id(), all.get(0).id());
        assertEquals("Question " + first.id() + " saved.", view.messageText());
    }

    @Test
    @DisplayName("B3: a new question is saved with its topic and explanation")
    void addsAQuestionWithNotes() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            fill(form, "Which maintenance keeps software working on a new system?", Difficulty.MEDIUM, 1);
            form.setTopic(Model.CourseTopic.MAINTENANCE);
            form.setExplanation("  Adaptive maintenance follows a change in the environment.  ");
            form.saveButton().doClick();
        });
        Question saved = last();
        assertEquals(Model.CourseTopic.MAINTENANCE, saved.topic());
        assertEquals("Adaptive maintenance follows a change in the environment.", saved.explanation());
    }

    @Test
    @DisplayName("B5: a much longer correct answer shows a review suggestion, and the question still saves unchanged")
    void aLengthTellIsOnlyASuggestion() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            fill(form, "Which maintenance keeps software working on a new system?", Difficulty.MEDIUM, 1);
            javax.swing.JLabel hint = (javax.swing.JLabel) find(form, "form.hint");
            assertTrue(hint.getText().startsWith("Topic and explanation"), "similar lengths: no suggestion");
            form.setAnswer(1, "Adaptive maintenance, which changes the software for a new environment");
            assertTrue(hint.getText().startsWith("Suggestion:"), hint.getText());
            form.setCorrect(0);
            assertTrue(hint.getText().startsWith("Topic and explanation"), "the long answer is no longer correct");
            form.setCorrect(1);
            assertTrue(hint.getText().startsWith("Suggestion:"));
            form.saveButton().doClick();
        });
        Question saved = last();
        assertEquals("Adaptive maintenance, which changes the software for a new environment", saved.answer(1));
        assertEquals(1, saved.correctIndex(), "saved as entered: the audit never changes a question");
    }

    @Test
    @DisplayName("B5: an explanation error takes priority over the length suggestion in the hint")
    void explanationErrorsComeFirst() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            fill(form, "Which maintenance keeps software working on a new system?", Difficulty.MEDIUM, 1);
            form.setAnswer(1, "Adaptive maintenance, which changes the software for a new environment");
            form.showExplanationError("The explanation is 301 characters long; at most 300 are allowed.");
            javax.swing.JLabel hint = (javax.swing.JLabel) find(form, "form.hint");
            assertTrue(hint.getText().startsWith("The explanation is 301"), hint.getText());
            form.showExplanationError(null);
            assertTrue(hint.getText().startsWith("Suggestion:"), "the suggestion returns once the error is gone");
        });
    }

    @Test
    @DisplayName("B5: Coverage also shows where correct answers are stored and which ones are much longer")
    void coverageShowsTheAnswerKey() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.coverage");
            View.CoverageDialog dialog = assertInstanceOf(View.CoverageDialog.class, ModalOverlay.top().card());
            String positions = ((javax.swing.JLabel) find(dialog, "coverage.answerKey")).getText();
            assertTrue(positions.contains("A 14 · B 15 · C 8 · D 2"), positions);
            String length = ((javax.swing.JLabel) find(dialog, "coverage.lengthTell")).getText();
            int flagged = Model.AnswerKeyAudit.of(CourseQuestions.all()).flagged().size();
            assertTrue(length.contains(String.valueOf(flagged)), length);
            dialog.closeButton().doClick();
        });
    }

    @Test
    @DisplayName("B3: editing only the text keeps the question's topic and explanation")
    void editingKeepsTheNotes() throws Exception {
        login();
        Question first = CourseQuestions.all().get(0);
        onEdt(() -> {
            controller.show();
            controller.edit(first);
            form().setQuestionText(first.text() + " (edited)");
            form().saveButton().doClick();
        });
        Question edited = repository.loadAll().get(0);
        assertEquals(first.topic(), edited.topic());
        assertEquals(first.explanation(), edited.explanation());
    }

    @Test
    @DisplayName("B3: the explanation field stops at 300 characters, so a saved explanation is never longer")
    void theExplanationIsLimitedTo300Characters() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            fill(form, "A question with a long note?", Difficulty.EASY, 0);
            form.setExplanation("x".repeat(Model.QuestionValidator.MAX_EXPLANATION + 50));
            form.saveButton().doClick();
        });
        assertEquals(Model.QuestionValidator.MAX_EXPLANATION, last().explanation().length());
    }

    @Test
    @DisplayName("B3: Coverage shows questions per topic and level, marks the gaps, and follows new questions")
    void coverageShowsTheGaps() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.coverage");
            View.CoverageDialog dialog = assertInstanceOf(View.CoverageDialog.class, ModalOverlay.top().card());
            assertEquals("0", ((javax.swing.JLabel) find(dialog, "coverage.REVIEWS.EASY")).getText());
            assertEquals("gap", find(dialog, "coverage.REVIEWS.EASY").getAccessibleContext()
                    .getAccessibleDescription());
            assertEquals("6", ((javax.swing.JLabel) find(dialog, "coverage.ARCHITECTURE.HARD")).getText());
            assertEquals("4 gaps to fill with new questions.",
                    ((javax.swing.JLabel) find(dialog, "coverage.summary")).getText());
            dialog.closeButton().doClick();
            assertEquals(0, ModalOverlay.openCount());

            click("questions.add");                                   // a new Easy question on reviews
            QuestionFormDialog form = form();
            fill(form, "Who reads the code in a code review?", Difficulty.EASY, 1);
            form.setTopic(Model.CourseTopic.REVIEWS);
            form.saveButton().doClick();
            click("questions.coverage");
            View.CoverageDialog after = assertInstanceOf(View.CoverageDialog.class, ModalOverlay.top().card());
            assertEquals("1", ((javax.swing.JLabel) find(after, "coverage.REVIEWS.EASY")).getText());
            assertEquals("3 gaps to fill with new questions.",
                    ((javax.swing.JLabel) find(after, "coverage.summary")).getText());
        });
    }

    @Test
    @DisplayName("B3: Coverage needs a session")
    void coverageNeedsASession() throws Exception {
        onEdt(() -> {
            controller.showCoverage();
            assertEquals(0, ModalOverlay.openCount());
        });
    }

    @Test
    @DisplayName("B3: the table shows how often each question was answered correctly and marks review suggestions")
    void statisticsAndSuggestionsAreShown() throws Exception {
        login();
        controller.useStatistics(qs -> java.util.Map.of("Q-001", new Model.AnswerStat(12, 2),
                "Q-002", new Model.AnswerStat(4, 3)));
        onEdt(() -> {
            controller.show();
            assertEquals("17% of 12  - review", table().getValueAt(0, 4), "Easy, 17% correct: a suggestion");
            assertEquals("75% of 4", table().getValueAt(1, 4), "too few answers for a suggestion");
            assertEquals("-", table().getValueAt(2, 4), "never answered");
        });
    }

    @Test
    @DisplayName("B3: without statistics, or when they cannot be read, the list works as before")
    void statisticsAreOptional() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            assertEquals("-", table().getValueAt(0, 4));
        });
        controller.useStatistics(qs -> {
            throw new Model.DataStoreException("simulated", new java.io.IOException("locked"));
        });
        onEdt(() -> {
            controller.show();
            assertEquals(CourseQuestions.all().size(), table().getRowCount());
            assertEquals("-", table().getValueAt(0, 4));
        });
    }

    @Test
    @DisplayName("FR-60: delete asks first; Cancel keeps the question and Delete removes it")
    void deleteAsksFirst() throws Exception {
        login();
        Question q = CourseQuestions.all().get(5);
        onEdt(() -> {
            controller.show();
            controller.delete(q);
            assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card()).cancelButton().doClick();
        });
        assertEquals(CourseQuestions.all().size(), repository.loadAll().size(), "Cancel keeps it");
        onEdt(() -> {
            controller.delete(q);
            ((ConfirmDialog) ModalOverlay.top().card()).confirmButton().doClick();
        });
        assertFalse(repository.loadAll().contains(q));
        assertEquals(CourseQuestions.all().size() - 1, table().getRowCount());
        assertEquals("Question " + q.id() + " deleted.", view.messageText());
    }

    @Test
    @DisplayName("FR-60: with 30 questions left, delete is refused with an explanation and nothing is deleted")
    void deleteKeepsTheMinimum() throws Exception {
        repository = new InMemoryQuestionRepository(CourseQuestions.all().subList(0, QuestionBank.MINIMUM_QUESTIONS));
        onEdt(() -> controller = new QuestionManagementController(view, repository, auth, accounts, left::incrementAndGet));
        login();
        onEdt(() -> {
            controller.show();
            controller.delete(CourseQuestions.all().get(0));
            ConfirmDialog info = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            assertNull(info.cancelButton(), "an information, not a question");
            assertTrue(visibleText(info, "at least " + QuestionBank.MINIMUM_QUESTIONS));
        });
        assertEquals(QuestionBank.MINIMUM_QUESTIONS, repository.loadAll().size());
    }

    @Test
    @DisplayName("FR-34: the last question of a level cannot be deleted; the reason names the level")
    void theLastOfALevelIsRefusedWithItsReason() throws Exception {
        List<Question> start = new java.util.ArrayList<>(CourseQuestions.all().stream()
                .filter(q -> q.level() != Difficulty.HARD).toList());
        Question onlyHard = CourseQuestions.all().stream().filter(q -> q.level() == Difficulty.HARD).findFirst()
                .orElseThrow();
        start.add(onlyHard);
        for (int i = 0; i < 10; i++) {
            start.add(new Question(String.format("Q-%03d", 100 + i), Difficulty.EASY, "Extra " + i + "?", 0,
                    "a", "b", "c", "d"));
        }
        repository = new InMemoryQuestionRepository(start);
        onEdt(() -> controller = new QuestionManagementController(view, repository, auth, accounts, left::incrementAndGet));
        login();
        onEdt(() -> {
            controller.show();
            controller.delete(onlyHard);
            ((ConfirmDialog) ModalOverlay.top().card()).confirmButton().doClick();
            ConfirmDialog info = assertInstanceOf(ConfirmDialog.class, ModalOverlay.top().card());
            assertNull(info.cancelButton());
            assertTrue(visibleText(info, "last Hard question"));
        });
        assertTrue(repository.loadAll().contains(onlyHard), "still there");
    }

    @Test
    @DisplayName("NFR-11: if the question cannot be saved, the form stays open with the text and a message is shown")
    void aFailedSaveKeepsTheForm() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            QuestionFormDialog form = form();
            fill(form, "Which maintenance keeps software working on a new system?", Difficulty.HARD, 1);
            repository.failNext = true;
            form.saveButton().doClick();
            assertEquals(1, ModalOverlay.openCount(), "the form stays open");
            assertEquals("Which maintenance keeps software working on a new system?", form.data().text());
        });
        assertTrue(view.messageText().contains("could not be saved"), view.messageText());
        assertEquals(CourseQuestions.all().size(), repository.loadAll().size());
    }

    @Test
    @DisplayName("FR-54: Log Out ends the session and leaves the screen")
    void logOut() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.logout");
        });
        assertFalse(auth.isSessionActive());
        assertEquals(1, left.get());
    }

    @Test
    @DisplayName("FR-54: once the session has ended, an action leaves the screen instead of opening a form")
    void anEndedSessionLeaves() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            auth.logout();
            click("questions.add");
        });
        assertEquals(0, ModalOverlay.openCount(), "no form was opened");
        assertEquals(1, left.get());
    }

    @Test
    @DisplayName("Escape closes the form without saving")
    void escapeCancels() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.add");
            fill(form(), "A question that is never saved?", Difficulty.EASY, 0);
            click(ModalOverlay.top().card(), "form.cancel");
        });
        assertEquals(0, ModalOverlay.openCount());
        assertEquals(CourseQuestions.all().size(), repository.loadAll().size());
    }

    @Test
    @DisplayName("FR-55: Change Password saves the new account; after it, only the new password logs in")
    void changesThePasswordAndSavesIt() throws Exception {
        login();
        onEdt(() -> {
            controller.show();
            click("questions.changePassword");
            View.ChangePasswordDialog dialog = passwordDialog();
            dialog.type(PASSWORD, "Changed789", "Changed789");
            dialog.saveButton().doClick();
        });
        assertEquals(0, ModalOverlay.openCount(), "the dialog is closed");
        assertEquals(auth.account(), accounts.stored, "the account in force is the saved one");
        assertTrue(view.messageText().startsWith("Password changed"), view.messageText());
        auth.logout();
        assertEquals(AdminAuthenticator.LoginResult.FAILED, auth.login("admin", PASSWORD.toCharArray()));
        assertEquals(AdminAuthenticator.LoginResult.SUCCESS, auth.login("admin", "Changed789".toCharArray()));
    }

    @Test
    @DisplayName("FR-55, NFR-16: a mismatch, a wrong current password or a weak password is explained and saves nothing")
    void refusedPasswordChanges() throws Exception {
        login();
        AdminAccount before = auth.account();
        String[][] cases = {
            {PASSWORD, "Changed789", "Changed780", QuestionManagementController.PASSWORDS_DIFFER},
            {"Wrong1234", "Changed789", "Changed789", AdminAuthenticator.WRONG_CURRENT_PASSWORD},
            {PASSWORD, "short1", "short1", Model.PasswordPolicy.TOO_SHORT},
        };
        onEdt(() -> {
            controller.show();
            click("questions.changePassword");
            View.ChangePasswordDialog dialog = passwordDialog();
            for (String[] c : cases) {
                dialog.type(c[0], c[1], c[2]);
                dialog.saveButton().doClick();
                assertEquals(c[3], dialog.problemText());
                assertEquals(1, ModalOverlay.openCount(), "the dialog stays open");
            }
        });
        assertNull(accounts.stored, "nothing was saved");
        assertEquals(before, auth.account());
    }

    @Test
    @DisplayName("FR-55, NFR-11: if the new password cannot be saved, the old one stays in force and this is said")
    void aFailedSaveKeepsTheOldPassword() throws Exception {
        login();
        AdminAccount before = auth.account();
        accounts.failNext = true;
        onEdt(() -> {
            controller.show();
            controller.changePassword();
            View.ChangePasswordDialog dialog = passwordDialog();
            dialog.type(PASSWORD, "Changed789", "Changed789");
            dialog.saveButton().doClick();
            assertTrue(dialog.problemText().contains("old one is still in force"), dialog.problemText());
        });
        assertEquals(before, auth.account());
        auth.logout();
        assertEquals(AdminAuthenticator.LoginResult.SUCCESS, auth.login("admin", PASSWORD.toCharArray()));
    }

    private static View.ChangePasswordDialog passwordDialog() {
        assertNotNull(ModalOverlay.top(), "a dialog is open");
        return assertInstanceOf(View.ChangePasswordDialog.class, ModalOverlay.top().card());
    }

    // --- helpers -----------------------------------------------------------------------------------------

    private static void fill(QuestionFormDialog form, String text, Difficulty level, int correct) {
        form.setQuestionText(text);
        String[] answers = {"Corrective", "Adaptive", "Perfective", "Preventive"};
        for (int i = 0; i < answers.length; i++) {
            form.setAnswer(i, answers[i]);
        }
        form.setLevel(level);
        form.setCorrect(correct);
    }

    private static QuestionFormDialog form() {
        assertNotNull(ModalOverlay.top(), "a dialog is open");
        return assertInstanceOf(QuestionFormDialog.class, ModalOverlay.top().card());
    }

    private Question last() {
        List<Question> all = repository.loadAll();
        return all.get(all.size() - 1);
    }

    private JTable table() {
        return view.table();
    }

    private void click(String name) {
        click(view, name);
    }

    private static void click(Container root, String name) {
        Component c = find(root, name);
        assertNotNull(c, "no component " + name);
        ((AbstractButton) c).doClick();
    }

    private static boolean visibleText(Container root, String part) {
        for (Component c : root.getComponents()) {
            if (c instanceof JLabel l && c.isVisible() && l.getText() != null && l.getText().contains(part)) {
                return true;
            }
            if (c instanceof Container sub && visibleText(sub, part)) {
                return true;
            }
        }
        return false;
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

    private static void onEdt(Runnable r) throws Exception {
        SwingUtilities.invokeAndWait(r);
    }
}
