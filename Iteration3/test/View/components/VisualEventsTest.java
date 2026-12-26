package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Bonus B22: the visual moments, their listeners, and the button presses. Owner: Rakan Ziyan. */
class VisualEventsTest {

    private final List<Consumer<VisualEvents.Event>> added = new ArrayList<>();

    @BeforeEach
    void clear() {
        VisualEvents.takeFired();
    }

    @AfterEach
    void removeListeners() {
        added.forEach(VisualEvents::stopListening);
        VisualEvents.takeFired();
    }

    private void listen(Consumer<VisualEvents.Event> listener) {
        added.add(listener);
        VisualEvents.listen(listener);
    }

    private static MouseEvent mouse(java.awt.Component c, int id, int x, int y, int button) {
        int mask = button == MouseEvent.BUTTON1 ? InputEvent.BUTTON1_DOWN_MASK : InputEvent.BUTTON3_DOWN_MASK;
        return new MouseEvent(c, id, 0, id == MouseEvent.MOUSE_RELEASED ? 0 : mask, x, y, 1, false, button);
    }

    @Test
    @DisplayName("B22: every listener hears each moment once, in order; adding the same listener again changes nothing")
    void listenersHearEachMomentOnce() {
        List<String> heard = new ArrayList<>();
        Consumer<VisualEvents.Event> first = e -> heard.add("first " + e);
        listen(first);
        listen(first);
        listen(e -> heard.add("second " + e));
        VisualEvents.fire(VisualEvents.Event.DICE_LANDED);
        VisualEvents.fire(VisualEvents.Event.SIX_ROLLED);
        assertEquals(List.of("first DICE_LANDED", "second DICE_LANDED", "first SIX_ROLLED", "second SIX_ROLLED"),
                heard);
        assertEquals(List.of(VisualEvents.Event.DICE_LANDED, VisualEvents.Event.SIX_ROLLED), VisualEvents.takeFired());
        VisualEvents.stopListening(first);
        VisualEvents.fire(VisualEvents.Event.TURN_STARTED);
        assertEquals("second TURN_STARTED", heard.get(heard.size() - 1));
        assertEquals(5, heard.size());
    }

    @Test
    @DisplayName("B22: a failing listener never stops the moment or the other listeners")
    void aFailingListenerIsSkipped() {
        List<VisualEvents.Event> heard = new ArrayList<>();
        listen(e -> {
            throw new IllegalStateException("broken listener");
        });
        listen(heard::add);
        VisualEvents.fire(VisualEvents.Event.PROTECTION);
        assertEquals(List.of(VisualEvents.Event.PROTECTION), heard);
    }

    @Test
    @DisplayName("B22: a left click released on an enabled button is a press; anything else is not")
    void buttonPresses() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            JButton button = new JButton("Roll");
            button.setSize(100, 30);
            assertTrue(VisualEvents.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON1)));
            assertFalse(VisualEvents.isPress(mouse(button, MouseEvent.MOUSE_PRESSED, 10, 10, MouseEvent.BUTTON1)),
                    "on release, like the click itself");
            assertFalse(VisualEvents.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON3)));
            assertFalse(VisualEvents.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 150, 10, MouseEvent.BUTTON1)),
                    "dragged off the button: no click");
            JLabel label = new JLabel("text");
            label.setSize(100, 30);
            assertFalse(VisualEvents.isPress(mouse(label, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON1)));
            button.setEnabled(false);
            assertFalse(VisualEvents.isPress(mouse(button, MouseEvent.MOUSE_RELEASED, 10, 10, MouseEvent.BUTTON1)));
            button.setEnabled(true);
            VisualEvents.buttonWatcher().eventDispatched(
                    mouse(button, MouseEvent.MOUSE_RELEASED, 5, 5, MouseEvent.BUTTON1));
        });
        assertEquals(List.of(VisualEvents.Event.BUTTON_PRESSED), VisualEvents.takeFired());
    }

    @Test
    @DisplayName("B22: the button watcher is installed once, however often it is asked for")
    void buttonWatcherOnce() {
        VisualEvents.watchButtons();
        int installed = Toolkit.getDefaultToolkit().getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).length;
        VisualEvents.watchButtons();
        VisualEvents.watchButtons();
        assertEquals(installed, Toolkit.getDefaultToolkit().getAWTEventListeners(AWTEvent.MOUSE_EVENT_MASK).length);
    }
}
