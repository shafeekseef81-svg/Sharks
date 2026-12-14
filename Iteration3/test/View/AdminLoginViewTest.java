package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.Arrays;

import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Tests of the administrator login screen on its own: layout at the supported window sizes, accessibility
 * (NFR-24), and that the error and locked states change what is painted (FR-53, NFR-17).
 *
 * <p>Owner: Mohamed Zereny (T3-03).
 */
class AdminLoginViewTest {

    /** The normal window and the smallest supported one, as in {@code MainMenuViewTest}. */
    private static final int[][] SIZES = {{1264, 721}, {1006, 593}};
    private static final String[] PARTS = {"login.username", "login.password", "login.submit", "login.back"};

    @Test
    @DisplayName("NFR-23: at the normal and the smallest window size every field and button is fully on screen")
    void everythingFitsOnScreen() throws Exception {
        onEdt(() -> {
            for (int[] size : SIZES) {
                AdminLoginView view = new AdminLoginView();
                view.showError("Incorrect username or password. 2 attempts left before a 30-second lock.", false);
                layoutAt(view, size[0], size[1]);
                for (String part : PARTS) {
                    Component c = find(view, part);
                    Rectangle r = SwingUtilities.convertRectangle(c.getParent(), c.getBounds(), view);
                    assertTrue(new Rectangle(0, 0, size[0], size[1]).contains(r),
                            part + " is outside the " + size[0] + "x" + size[1] + " screen: " + r);
                    assertTrue(r.width > 0 && r.height > 0, part + " has no size");
                }
                // The message wraps instead of being cut off with "...": its text needs no more width than it has.
                Component message = find(view, "login.message");
                assertTrue(message.getPreferredSize().width <= message.getWidth(),
                        "the message is cut off: needs " + message.getPreferredSize().width + " px, has " + message.getWidth());
            }
        });
    }

    @Test
    @DisplayName("NFR-24: labels are tied to their fields, with mnemonics, accessible names and text of 12 pt or more")
    void theScreenIsAccessible() throws Exception {
        onEdt(() -> {
            AdminLoginView view = new AdminLoginView();
            int tied = 0;
            for (Component c : all(view)) {
                if (c instanceof JLabel label && label.getLabelFor() != null) {
                    tied++;
                    assertTrue(label.getDisplayedMnemonic() != 0, label.getText() + " needs a mnemonic");
                }
                if ((c instanceof JLabel || c instanceof JButton || c instanceof JTextField) && c.getFont() != null) {
                    assertTrue(c.getFont().getSize2D() >= 12f, c.getName() + " is set below 12 pt");
                }
            }
            assertEquals(2, tied, "the username and the password field each need a label");
            assertNotNull(find(view, "login.username").getAccessibleContext().getAccessibleName());
            assertNotNull(find(view, "login.password").getAccessibleContext().getAccessibleName());
        });
    }

    @Test
    @DisplayName("FR-51: the password is masked, and Enter means Log In")
    void thePasswordIsMaskedAndEnterLogsIn() throws Exception {
        onEdt(() -> {
            AdminLoginView view = new AdminLoginView();
            JPasswordField password = (JPasswordField) find(view, "login.password");
            assertNotEquals(0, password.getEchoChar(), "typed characters must not be shown");
            assertSame(find(view, "login.submit"), view.defaultButton());
        });
    }

    @Test
    @DisplayName("takePassword hands over the typed password and empties the field at once")
    void takePasswordEmptiesTheField() throws Exception {
        onEdt(() -> {
            AdminLoginView view = new AdminLoginView();
            ((JPasswordField) find(view, "login.password")).setText("Secret123");
            assertTrue(Arrays.equals("Secret123".toCharArray(), view.takePassword()));
            assertEquals(0, ((JPasswordField) find(view, "login.password")).getPassword().length);
        });
    }

    @Test
    @DisplayName("FR-53, NFR-17: the error and the locked states are painted differently from the clean screen")
    void errorAndLockChangeThePaintedScreen() throws Exception {
        onEdt(() -> {
            AdminLoginView clean = new AdminLoginView();
            AdminLoginView error = new AdminLoginView();
            error.showError("Incorrect username or password.", false);
            AdminLoginView locked = new AdminLoginView();
            locked.showLocked("Too many failed attempts. Try again in 30 seconds.");

            BufferedImage a = paint(clean);
            BufferedImage b = paint(error);
            BufferedImage c = paint(locked);
            assertFalse(sameImage(a, b), "an error must be visible");
            assertFalse(sameImage(a, c), "the lock must be visible");
            assertFalse(locked.isInputEnabled());
            assertEquals("Too many failed attempts. Try again in 30 seconds.", locked.messageText());
            assertEquals("", clean.messageText(), "a clean screen shows no message");
        });
    }

    // ------------------------------------------------------------------ helpers

    private static BufferedImage paint(JComponent view) {
        layoutAt(view, SIZES[0][0], SIZES[0][1]);
        BufferedImage image = new BufferedImage(SIZES[0][0], SIZES[0][1], BufferedImage.TYPE_INT_RGB);
        Graphics2D g = image.createGraphics();
        view.paint(g);
        g.dispose();
        return image;
    }

    private static boolean sameImage(BufferedImage a, BufferedImage b) {
        for (int y = 0; y < a.getHeight(); y++) {
            for (int x = 0; x < a.getWidth(); x++) {
                if (a.getRGB(x, y) != b.getRGB(x, y)) {
                    return false;
                }
            }
        }
        return true;
    }

    private static void layoutAt(Component root, int width, int height) {
        root.setSize(width, height);
        layoutTree(root);
    }

    private static void layoutTree(Component c) {
        c.doLayout();
        if (c instanceof Container container) {
            for (Component child : container.getComponents()) {
                layoutTree(child);
            }
        }
    }

    private static java.util.List<Component> all(Container root) {
        java.util.List<Component> list = new java.util.ArrayList<>();
        for (Component c : root.getComponents()) {
            list.add(c);
            if (c instanceof Container container) {
                list.addAll(all(container));
            }
        }
        return list;
    }

    private static Component find(Container root, String name) {
        for (Component c : all(root)) {
            if (name.equals(c.getName())) {
                return c;
            }
        }
        throw new AssertionError("no component named " + name);
    }

    private static void onEdt(Runnable body) throws Exception {
        SwingUtilities.invokeAndWait(body);
    }
}
