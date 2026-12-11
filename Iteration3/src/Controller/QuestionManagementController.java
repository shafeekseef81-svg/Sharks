package Controller;

import java.util.List;

import javax.swing.JLayeredPane;
import javax.swing.SwingUtilities;

import Model.AdminAccountStore;
import Model.AdminAuthenticator;
import Model.DataStoreException;
import Model.Question;
import Model.QuestionBank;
import Model.QuestionRepository;
import Model.QuestionValidator;
import View.ChangePasswordDialog;
import View.ConfirmDialog;
import View.QuestionFormDialog;
import View.QuestionManagementView;
import View.components.Icons;
import View.components.ModalOverlay;

/**
 * Question management for the administrator (T3-04, FR-56..FR-62): list, add, edit, delete and log out.
 *
 * <ul>
 *   <li><b>Session (FR-02, FR-54):</b> the screen opens only in an administrator session, and every action
 *       checks it again; once the session has ended, the screen is left instead.</li>
 *   <li><b>Form (FR-58, FR-59):</b> checked by {@link QuestionValidator}; a field that needs fixing gets its own
 *       message and the form stays open.</li>
 *   <li><b>Saved at once (FR-61)</b> through the {@link QuestionRepository}, so the next game uses the change.
 *       If the file cannot be written, the form stays open with what was typed (NFR-11).</li>
 *   <li><b>Delete (FR-60)</b> asks first, and is refused while only {@link QuestionBank#MINIMUM_QUESTIONS}
 *       questions are left.</li>
 * </ul>
 */
public final class QuestionManagementController {

    private final QuestionManagementView view;
    private final QuestionRepository repository;
    private final AdminAuthenticator auth;
    private final AdminAccountStore accounts;
    private final Runnable onLeave;
    private Model.AnswerStatistics statistics;
    private List<Question> questions = List.of();

    private static final String MINIMUM_MESSAGE = "The game needs at least " + QuestionBank.MINIMUM_QUESTIONS
            + " questions. Add a question first, then delete this one.";

    /**
     * @param accounts where a changed password is saved (FR-55)
     * @param onLeave  goes back to the main menu, after a log out or once the session has ended
     */
    public QuestionManagementController(QuestionManagementView view, QuestionRepository repository,
                                        AdminAuthenticator auth, AdminAccountStore accounts, Runnable onLeave) {
        this.view = view;
        this.repository = repository;
        this.auth = auth;
        this.accounts = accounts;
        this.onLeave = onLeave;
        view.setActions(this::add, this::edit, this::delete, this::logout);
        view.setChangePasswordAction(this::changePassword);
        view.setCoverageAction(this::showCoverage);
    }

    /**
     * Opens the password form (FR-55). The new password is in force only once it is saved, so after a restart
     * the administrator logs in with it; if the save fails, the old one stays (NFR-11).
     */
    public void changePassword() {
        if (!sessionActive()) {
            return;
        }
        ModalOverlay[] holder = new ModalOverlay[1];
        ChangePasswordDialog[] dialog = new ChangePasswordDialog[1];
        dialog[0] = new ChangePasswordDialog(() -> savePassword(dialog[0], holder[0]), () -> holder[0].close());
        holder[0] = ModalOverlay.show(host(), dialog[0]);
        holder[0].setOnEscape(holder[0]::close);
    }

    private void savePassword(ChangePasswordDialog dialog, ModalOverlay overlay) {
        if (!sessionActive()) {
            return;
        }
        char[] current = dialog.takeCurrent();
        char[] replacement = dialog.takeNew();
        char[] repeat = dialog.takeRepeat();
        try {
            if (!java.util.Arrays.equals(replacement, repeat)) {
                java.util.Arrays.fill(current, '\0');
                java.util.Arrays.fill(replacement, '\0');
                dialog.showProblem(PASSWORDS_DIFFER);
                return;
            }
            String problem = auth.changePassword(current, replacement, accounts::save);
            if (problem != null) {
                dialog.showProblem(problem);
                return;
            }
        } catch (DataStoreException e) {
            dialog.showProblem("The new password could not be saved, so the old one is still in force. Try again.");
            return;
        } finally {
            java.util.Arrays.fill(repeat, '\0');
        }
        overlay.close();
        view.showMessage("Password changed. Use the new password from now on.");
    }

    /** Bonus B3: shows the course coverage map of the questions as they are stored now. */
    public void showCoverage() {
        if (!sessionActive()) {
            return;
        }
        Model.TopicCoverage coverage;
        Model.AnswerKeyAudit.Report answerKey;
        try {
            List<Question> all = repository.loadAll();
            coverage = Model.TopicCoverage.of(all);
            answerKey = Model.AnswerKeyAudit.of(all);
        } catch (DataStoreException e) {
            view.showProblem("The questions could not be read, so the coverage cannot be shown.");
            return;
        }
        ModalOverlay[] holder = new ModalOverlay[1];
        holder[0] = ModalOverlay.show(host(), new View.CoverageDialog(coverage, answerKey, () -> holder[0].close()));
        holder[0].setOnEscape(holder[0]::close);
    }

    /** Shown when the new password and its repetition differ. */
    public static final String PASSWORDS_DIFFER = "The new password and its repetition are not the same.";

    /**
     * Opens the screen with the stored questions.
     *
     * @throws IllegalStateException if no administrator is logged in: the screen is reached only through the
     *         login (FR-02)
     */
    public void show() {
        auth.requireSession();
        view.onShow();
        reload();
    }

    /** Opens an empty form (FR-58). */
    public void add() {
        openForm(null);
    }

    /** Opens the form filled with {@code question} (FR-59). */
    public void edit(Question question) {
        openForm(question);
    }

    /** Asks, then deletes {@code question} (FR-60). */
    public void delete(Question question) {
        if (!sessionActive()) {
            return;
        }
        if (questions.size() <= QuestionBank.MINIMUM_QUESTIONS) {
            refuseDelete(MINIMUM_MESSAGE);
            return;
        }
        ModalOverlay[] holder = new ModalOverlay[1];
        ConfirmDialog confirm = new ConfirmDialog("Delete question " + question.id() + "?",
                "\"" + shorten(question.text()) + "\" will be removed. New games will no longer ask it.",
                "Delete", "Cancel", true, Icons.Type.TRASH, () -> {
                    holder[0].close();
                    deleteNow(question);
                }, () -> holder[0].close());
        holder[0] = ModalOverlay.show(host(), confirm);
        holder[0].setOnEscape(holder[0]::close);
    }

    /** Ends the administrator session and leaves the screen (FR-54). */
    public void logout() {
        auth.logout();
        leave();
    }

    private void openForm(Question existing) {
        if (!sessionActive()) {
            return;
        }
        ModalOverlay[] holder = new ModalOverlay[1];
        QuestionFormDialog[] form = new QuestionFormDialog[1];
        form[0] = new QuestionFormDialog(existing, data -> save(existing, form[0], holder[0], data),
                () -> holder[0].close());
        holder[0] = ModalOverlay.show(host(), form[0]);
        holder[0].setOnEscape(holder[0]::close);
    }

    private void save(Question existing, QuestionFormDialog form, ModalOverlay overlay,
                      QuestionFormDialog.FormData data) {
        if (!sessionActive()) {
            return;
        }
        QuestionValidator.Result check = QuestionValidator.validate(data.text(), data.answers(),
                data.correctIndex(), data.level());
        form.showValidation(check);
        String explanationProblem = QuestionValidator.explanationError(data.explanation());
        form.showExplanationError(explanationProblem);
        if (!check.isValid() || explanationProblem != null) {
            return;
        }
        Question saved;
        try {
            saved = check.toQuestion(existing == null ? repository.nextId() : existing.id())
                    .withNotes(data.topic(), data.explanation());
            repository.save(saved);
        } catch (DataStoreException e) {
            view.showProblem("The question could not be saved. Your text is still in the form; try again.");
            return;
        }
        overlay.close();
        reload();
        view.select(saved.id());
        view.showMessage("Question " + saved.id() + (existing == null ? " added." : " saved."));
    }

    private void deleteNow(Question question) {
        if (!sessionActive()) {
            return;
        }
        try {
            repository.delete(question.id());
        } catch (IllegalStateException e) {
            // The repository's own rules: the minimum of 30, or the last question of a level.
            refuseDelete(e.getMessage());
            return;
        } catch (IllegalArgumentException e) {
            view.showProblem("Question " + question.id() + " was already deleted.");
            reload();
            return;
        } catch (DataStoreException e) {
            view.showProblem("Question " + question.id() + " could not be deleted. Try again.");
            return;
        }
        reload();
        view.showMessage("Question " + question.id() + " deleted.");
    }

    private void refuseDelete(String reason) {
        ModalOverlay[] holder = new ModalOverlay[1];
        ConfirmDialog info = new ConfirmDialog("This question cannot be deleted", reason, "OK", null, false,
                Icons.Type.INFO,
                () -> holder[0].close(), () -> holder[0].close());
        holder[0] = ModalOverlay.show(host(), info);
        holder[0].setOnEscape(holder[0]::close);
    }

    private void reload() {
        try {
            questions = repository.loadAll();
        } catch (DataStoreException e) {
            questions = List.of();
            view.showProblem("The questions could not be read. The game uses its built-in questions meanwhile.");
        }
        view.showQuestions(questions);
        if (statistics != null) {
            try {
                view.showStatistics(statistics.forQuestions(questions));
            } catch (DataStoreException e) {
                view.showStatistics(java.util.Map.of());           // the list still works without them
            }
        }
    }

    /**
     * Bonus B3: shows how often each question was answered correctly, with review suggestions.
     *
     * @param source for example the answer statistics in the database; null shows none
     */
    public void useStatistics(Model.AnswerStatistics source) {
        statistics = source;
    }

    /** @return whether the session is still on; if not, the screen is left */
    private boolean sessionActive() {
        if (auth.isSessionActive()) {
            return true;
        }
        leave();
        return false;
    }

    private void leave() {
        ModalOverlay.closeAll();
        onLeave.run();
    }

    private JLayeredPane host() {
        return SwingUtilities.getRootPane(view).getLayeredPane();
    }

    private static String shorten(String text) {
        return text.length() > 70 ? text.substring(0, 67) + "..." : text;
    }
}
