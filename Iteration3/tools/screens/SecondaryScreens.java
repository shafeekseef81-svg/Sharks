import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;
import javax.swing.AbstractButton;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;

import Controller.NavigationController;
import Model.CourseQuestions;
import Model.Difficulty;
import Model.GameRecord;
import Model.H2AdminAccountStore;
import Model.H2QuestionRepository;
import Model.HistoryStore;
import Model.PasswordHasher;
import Model.SharksDatabase;
import View.GameHistoryView;
import View.components.Animations;
import View.components.ModalOverlay;
import View.components.Theme;

/**
 * Opens the real program window, walks through every secondary screen with its own buttons and saves pictures of
 * the real screen at the default and the smallest size (do not cover the window while it runs). Sample data only: the database is in a temporary folder.
 * Run: java -cp "build/classes;lib/h2-2.5.252.jar" tools/screens/SecondaryScreens.java OUTPUT_FOLDER
 */
public class SecondaryScreens {

    private static NavigationController nav;
    private static Path out;

    private static final Dimension[] SIZES = {new Dimension(1280, 760), new Dimension(1024, 640)};

    public static void main(String[] args) throws Exception {
        System.setProperty("awt.useSystemAAFontSettings", "on");   // as Controller.Main does
        System.setProperty("swing.aatext", "true");
        out = Path.of(args[0]);
        Files.createDirectories(out);
        Path data = Files.createTempDirectory("sharks-screens");
        SharksDatabase db = new SharksDatabase(data);
        new H2AdminAccountStore(db).save(new PasswordHasher().createAccount("admin", "Sample1234".toCharArray()));
        edt(() -> {
            Theme.installLookAndFeel();
            Animations.instant = true;
            nav = new NavigationController(new H2QuestionRepository(db, CourseQuestions.all()),
                    new H2AdminAccountStore(db));
            nav.setExitHandler(() -> { });
            nav.frame().setSize(SIZES[0]);
            nav.frame().setLocation(40, 20);
            nav.frame().setAlwaysOnTop(true);
            nav.frame().setVisible(true);
        });
        history();
        rulesOverGame();
        login();
        questions();
        edt(() -> nav.frame().dispose());
        System.exit(0);
    }

    private static void history() throws Exception {
        source(games(), List.of(4, 9));
        edt(nav::showHistory);
        shot("01-history");
        edt(() -> click("history.filter.medium"));
        edt(() -> find("history.table").requestFocusInWindow());
        shot("02-history-filtered");
        edt(() -> { click("history.filter.all"); click("history.statistics"); });
        shot("04-statistics");
        source(List.of(), List.of());
        edt(nav::showHistory);
        shot("03-history-empty");
        edt(nav::showStatistics);
        shot("05-statistics-empty");
        edt(nav::showMainMenu);
        edt(() -> click("menu.howToPlay"));
        shot("06-how-to-play-top");
        for (String part : new String[] {"squares", "levels"}) {
            edt(() -> {
                Component target = find(part.equals("squares") ? "howto.square.arrow" : "howto.level.easy");
                ((javax.swing.JComponent) find("howto.content")).scrollRectToVisible(SwingUtilities.convertRectangle(
                        target.getParent(), new java.awt.Rectangle(0, target.getY(), 1, 420), find("howto.content")));
            });
            shot("07-how-to-play-" + part);
        }
    }

    /** The pause menu shows the same rules over a running game (B13). */
    private static void rulesOverGame() throws Exception {
        edt(() -> ModalOverlay.show(nav.frame().getLayeredPane(), View.PauseMenu.rulesCard(() -> { })));
        shot("20-rules-over-game");
        edt(ModalOverlay::closeAll);
    }

    private static void login() throws Exception {
        edt(() -> { nav.showMainMenu(); nav.openQuestionManagement(); });
        shot("08-login");
        edt(() -> logIn("Wrong9999"));
        shot("09-login-error");
        edt(() -> { logIn("Wrong9999"); logIn("Wrong9999"); });
        shot("10-login-locked");
        edt(() -> nav.showMainMenu());
        // The lock is part of the session's authenticator; a second window logs in for the next pictures.
        SharksDatabase db = new SharksDatabase(Files.createTempDirectory("sharks-screens"));
        new H2AdminAccountStore(db).save(new PasswordHasher().createAccount("admin", "Sample1234".toCharArray()));
        edt(() -> {
            nav.frame().dispose();
            nav = new NavigationController(new H2QuestionRepository(db, CourseQuestions.all()),
                    new H2AdminAccountStore(db));
            nav.setExitHandler(() -> { });
            nav.frame().setSize(SIZES[0]);
            nav.frame().setLocation(40, 20);
            nav.frame().setAlwaysOnTop(true);
            nav.frame().setVisible(true);
            nav.openQuestionManagement();
            logIn("Sample1234");
        });
    }

    private static void questions() throws Exception {
        edt(() -> { JTable t = (JTable) find("questions.table"); t.setRowSelectionInterval(3, 3); });
        shot("11-questions");
        edt(() -> click("questions.add"));
        shot("12-question-add");
        edt(() -> click("form.save"));
        shot("13-question-errors");
        edt(() -> { click("form.cancel"); click("questions.edit"); });
        shot("14-question-edit");
        edt(() -> { click("form.cancel"); click("questions.delete"); });
        shot("15-delete-confirm");
        edt(() -> { click("dialog.confirm"); });
        shot("16-question-deleted");
        edt(() -> click("questions.changePassword"));
        shot("17-change-password");
        edt(() -> {
            type("password.current", "Sample1234");
            type("password.new", "short");
            type("password.repeat", "different");
            click("password.save");
        });
        shot("18-change-password-error");
        edt(() -> {
            click("password.cancel");
            // Down to the smallest bank the game allows, then one delete more is refused.
            JTable t = (JTable) find("questions.table");
            while (t.getRowCount() > Model.QuestionBank.MINIMUM_QUESTIONS) {
                t.setRowSelectionInterval(t.getRowCount() / 2, t.getRowCount() / 2);
                click("questions.delete");
                click("dialog.confirm");
                if (ModalOverlay.openCount() > 0) {
                    break;
                }
            }
            if (ModalOverlay.openCount() == 0) {
                t.setRowSelectionInterval(0, 0);
                click("questions.delete");
            }
        });
        shot("19-delete-refused");
        edt(ModalOverlay::closeAll);
    }

    // ------------------------------------------------------------------ helpers

    private static List<GameRecord> games() {
        String[][] names = {{"Shafeek", "Rakan", "Mohamed", ""}, {"נועה", "Rakan", "", ""},
            {"محمد", "שפיק", "Rakan", "Lina"}, {"Rakan", "Shafeek", "", ""}, {"Mohamed", "ليلى", "דניאל", ""},
            {"Shafeek", "Noa", "Mohamed", "Rakan"}, {"WWWWWWWWWWWW", "Rakan", "Lina", ""}};
        List<GameRecord> games = new ArrayList<>();
        for (int i = 0; i < 26; i++) {
            games.add(new GameRecord(1001 + i, Difficulty.values()[i % 3],
                    LocalDateTime.of(2026, 12, 1 + i % 25, 9 + i % 12, (i * 7) % 60, (i * 13) % 60),
                    List.of(names[i % names.length]), String.format("00:%02d:%02d", 11 + i, (i * 17) % 60)));
        }
        return games;
    }

    private static void source(List<GameRecord> games, List<Integer> damaged) throws Exception {
        GameHistoryView.Source source = () -> new HistoryStore.Contents(games, damaged);
        edt(() -> { nav.historyView().setSource(source); nav.statisticsView().setSource(source); });
    }

    private static void logIn(String password) {
        type("login.username", "admin");
        type("login.password", password);
        click("login.submit");
    }

    private static void type(String field, String text) {
        ((JTextComponent) find(field)).setText(text);
    }

    private static void click(String name) {
        ((AbstractButton) find(name)).doClick(0);
    }

    private static Component find(String name) {
        Component c = find(nav.frame().getLayeredPane(), name);
        if (c == null) {
            throw new IllegalStateException("no component named " + name);
        }
        return c;
    }

    /** The visible component of this name; an open card is above the screen in the layered pane. */
    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName()) && (c.isShowing() || name.equals("howto.content"))) {
                return c;
            }
            Component hit = c instanceof Container k ? find(k, name) : null;
            if (hit != null) {
                return hit;
            }
        }
        return null;
    }

    private static void shot(String name) throws Exception {
        for (Dimension size : SIZES) {
            edt(() -> { nav.frame().setSize(size); nav.frame().validate(); });
            Thread.sleep(170);   // resize, focus and paint
            java.awt.Rectangle[] area = new java.awt.Rectangle[1];
            edt(() -> area[0] = new java.awt.Rectangle(nav.frame().getRootPane().getLocationOnScreen(),
                    nav.frame().getRootPane().getSize()));
            ImageIO.write(new java.awt.Robot().createScreenCapture(area[0]), "png",
                    out.resolve(name + (size == SIZES[0] ? "" : "-min") + ".png").toFile());
        }
        edt(() -> { nav.frame().setSize(SIZES[0]); nav.frame().validate(); });
    }

    private static void edt(Runnable r) throws Exception {
        SwingUtilities.invokeAndWait(r);
    }
}
