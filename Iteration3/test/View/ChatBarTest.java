package View;

import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.event.ActionEvent;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

import javax.swing.AbstractAction;
import javax.swing.AbstractButton;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.RepaintManager;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Emoji;
import Model.Player;
import Model.PlayerColor;

/** Bonus B11: the chat row - typing never plays the game, and the focus rules of the design (R4, R5). */
class ChatBarTest {

    private ChatBar bar;
    private final List<String> calls = new ArrayList<>();
    private boolean accept = true;

    @BeforeEach
    void setUp() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            bar = new ChatBar();
            bar.setPlayers(List.of(new Player("Ann", RED, 56), new Player("Ben", GREEN, 56)));
            bar.setListener(new ChatBar.Listener() {
                @Override
                public boolean send(PlayerColor sender, String text) {
                    calls.add("send " + sender + " " + text);
                    return accept;
                }

                @Override
                public boolean react(PlayerColor sender, Emoji emoji) {
                    calls.add("react " + sender + " " + emoji);
                    return accept;
                }
            });
        });
    }

    @Test
    @DisplayName("B11: Enter sends the text as the sender, and clears the field")
    void enterSendsAndClears() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            bar.field().setText("  hi  ");
            bar.field().postActionEvent();
            assertEquals(List.of("send RED   hi  "), calls, "the log cleans the text, not the row");
            assertEquals("", bar.field().getText());
        });
    }

    @Test
    @DisplayName("B11 R1: Enter on a blank field sends nothing")
    void blankEnterSendsNothing() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            bar.field().setText("   ");
            bar.field().postActionEvent();
            assertTrue(calls.isEmpty());
        });
    }

    @Test
    @DisplayName("B11 R2: a refused message keeps its text, so nothing typed is lost")
    void aRefusedMessageKeepsItsText() throws Exception {
        accept = false;
        SwingUtilities.invokeAndWait(() -> {
            bar.field().setText("hi");
            bar.field().postActionEvent();
            assertEquals(1, calls.size());
            assertEquals("hi", bar.field().getText());
        });
    }

    @Test
    @DisplayName("B11 R1: the field holds at most 80 characters, and no line breaks, even after a paste")
    void theFieldHoldsAtMostEightyCharactersWithoutLineBreaks() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            bar.field().replaceSelection("a\nb\t".repeat(70));
            String text = bar.field().getText();
            assertEquals(80, text.length());
            assertFalse(text.contains("\n") || text.contains("\t") || text.contains("\r"), text);
        });
    }

    @Test
    @DisplayName("B11 R4: Space, M and digits typed in the field never reach the window shortcuts")
    void spaceAndMTypedInTheFieldDoNotReachWindowShortcuts() throws Exception {
        int[] fired = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            JPanel root = new JPanel();
            JTextField other = new JTextField();
            root.add(bar);
            root.add(other);
            for (int key : new int[] {KeyEvent.VK_SPACE, KeyEvent.VK_M, KeyEvent.VK_1}) {
                root.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key, 0), "shortcut" + key);
                root.getActionMap().put("shortcut" + key, new AbstractAction() {
                    @Override
                    public void actionPerformed(ActionEvent e) {
                        fired[0]++;
                    }
                });
            }
            JFrame frame = new JFrame();
            frame.setContentPane(root);
            frame.pack();
            // Swing fires a window's shortcuts only for showing components (KeyboardManager), as in the game.
            frame.setVisible(true);
            try {
                press(other, KeyEvent.VK_SPACE, ' ');
                assertEquals(1, fired[0], "control: a plain field lets Space reach the window shortcut");
                fired[0] = 0;
                press(bar.field(), KeyEvent.VK_SPACE, ' ');
                press(bar.field(), KeyEvent.VK_M, 'm');
                press(bar.field(), KeyEvent.VK_1, '1');
                assertEquals(0, fired[0], "typing in the chat must not roll or switch the sound");
            } finally {
                frame.dispose();
            }
        });
    }

    @Test
    @DisplayName("B11 R5: Esc in the field gives the focus back to the board")
    void escReturnsTheFocusToTheTarget() throws Exception {
        int[] asked = new int[1];
        SwingUtilities.invokeAndWait(() -> {
            bar.setFocusTarget(new JPanel() {
                @Override
                public boolean requestFocusInWindow() {
                    asked[0]++;
                    return true;
                }
            });
            press(bar.field(), KeyEvent.VK_ESCAPE, KeyEvent.CHAR_UNDEFINED);
            assertEquals(1, asked[0]);
        });
    }

    @Test
    @DisplayName("B11 R5: the row's buttons do not take the focus on a click, but Tab still reaches them")
    void theButtonsDoNotTakeTheFocusOnAClick() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (String name : new String[] {"chat.sender", "chat.emoji", "chat.send"}) {
                Component c = find(bar, name);
                assertNotNull(c, name);
                assertFalse(((JComponent) c).isRequestFocusEnabled(), name + " takes the focus on a click");
                assertTrue(c.isFocusable(), name + " must stay reachable with Tab");
            }
        });
    }

    @Test
    @DisplayName("B11: the sender pawn shows who is writing, and the list switches the sender")
    void theSenderPawnShowsWhoWrites() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(RED, bar.sender(), "the first player writes until told otherwise");
            assertEquals("Writing as Ann", ((JComponent) find(bar, "chat.sender")).getToolTipText());
            ((AbstractButton) find(bar.senders(), "chat.sender.green")).doClick();
            assertEquals(GREEN, bar.sender());
            assertEquals("Writing as Ben", ((JComponent) find(bar, "chat.sender")).getToolTipText());
        });
    }

    @Test
    @DisplayName("B11: when the field loses the focus it is repainted whole, so the placeholder is never cut")
    void losingTheFocusRepaintsTheWholeField() throws Exception {
        List<Rectangle> dirty = new ArrayList<>();
        RepaintManager before = RepaintManager.currentManager(bar);
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame();
            JPanel root = new JPanel(new java.awt.BorderLayout());
            root.add(bar);
            frame.setContentPane(root);
            frame.setSize(320, 80);
            frame.setVisible(true);
            frame.validate();
            RepaintManager.setCurrentManager(new RepaintManager() {
                @Override
                public void addDirtyRegion(JComponent c, int x, int y, int w, int h) {
                    if (c == bar.field()) {
                        dirty.add(new Rectangle(x, y, w, h));
                    }
                    super.addDirtyRegion(c, x, y, w, h);
                }
            });
            try {
                KeyboardFocusManager.getCurrentKeyboardFocusManager()
                        .redispatchEvent(bar.field(), new FocusEvent(bar.field(), FocusEvent.FOCUS_LOST));
                int width = bar.field().getWidth();
                assertTrue(dirty.stream().anyMatch(r -> r.x <= 0 && r.width >= width),
                        "only " + dirty + " was repainted of a field " + width + " px wide");
            } finally {
                RepaintManager.setCurrentManager(before);
                frame.dispose();
            }
        });
    }

    @Test
    @DisplayName("B11: the emoji picker opens inside the game window, even when the row is at its right edge")
    void thePickerOpensInsideTheWindow() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JFrame frame = new JFrame();
            JPanel root = new JPanel(new java.awt.BorderLayout());
            root.add(bar, java.awt.BorderLayout.SOUTH);      // the row at the bottom right, as in the game
            frame.setContentPane(root);
            frame.setSize(330, 240);
            frame.setVisible(true);
            frame.validate();
            try {
                ((AbstractButton) find(bar, "chat.emoji")).doClick();
                assertTrue(bar.picker().isShowing(), "the picker opened");
                // Geometry only: on macOS (Aqua) every popup is a window of its own, wherever it opens.
                Rectangle window = new Rectangle(root.getLocationOnScreen(), root.getSize());
                Rectangle picker = new Rectangle(bar.picker().getLocationOnScreen(), bar.picker().getSize());
                assertTrue(window.contains(picker), "the picker " + picker + " is not inside the window " + window);
            } finally {
                bar.picker().setVisible(false);
                frame.dispose();
            }
        });
    }

    @Test
    @DisplayName("B11: picking an emoji sends it as a reaction of the sender")
    void pickingAnEmojiReactsAsTheSender() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            AbstractButton laugh = (AbstractButton) find(bar.picker(), "chat.emoji.laugh");
            assertNotNull(laugh);
            assertEquals("Laughing", laugh.getAccessibleContext().getAccessibleName());
            laugh.doClick();
            assertEquals(List.of("react RED LAUGH"), calls);
        });
    }

    private static void press(Component target, int code, char ch) {
        long now = System.currentTimeMillis();
        // redispatchEvent delivers the keys to the component itself, as if it had the focus; dispatchEvent would
        // send them to the window's focus owner, and a test window has none.
        KeyboardFocusManager kfm = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        kfm.redispatchEvent(target, new KeyEvent(target, KeyEvent.KEY_PRESSED, now, 0, code, ch));
        if (ch != KeyEvent.CHAR_UNDEFINED) {
            kfm.redispatchEvent(target, new KeyEvent(target, KeyEvent.KEY_TYPED, now, 0, KeyEvent.VK_UNDEFINED, ch));
        }
        kfm.redispatchEvent(target, new KeyEvent(target, KeyEvent.KEY_RELEASED, now, 0, code, ch));
    }

    private static Component find(Container root, String name) {
        for (Component c : root.getComponents()) {
            if (name.equals(c.getName())) {
                return c;
            }
            if (c instanceof Container k) {
                Component hit = find(k, name);
                if (hit != null) {
                    return hit;
                }
            }
        }
        return null;
    }
}
