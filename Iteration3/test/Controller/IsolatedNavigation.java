package Controller;

import Model.CourseQuestions;
import Model.InMemoryAdminAccountStore;
import Model.InMemoryQuestionRepository;

/**
 * The window with in-memory stores. Tests use it instead of {@code new NavigationController()}, which opens the
 * real database in the data folder, so a test result never depends on a database someone edited (D-E on #138).
 */
final class IsolatedNavigation {

    private IsolatedNavigation() {
    }

    static NavigationController create() {
        return new NavigationController(new InMemoryQuestionRepository(CourseQuestions.all()),
                new InMemoryAdminAccountStore());
    }
}
