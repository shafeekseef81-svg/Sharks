package View.components;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;

/**
 * Moments the player sees on screen, announced to anyone who listens (bonus B22). The audio system listens and
 * gives each moment its sound, so a visual moment and its sound always go together.
 *
 * <p>The events cover only the moments that had no sound before B22. The nine sounds of B8 are still played by
 * {@link Sfx}, so the two lists are disjoint and no moment is sounded twice.
 *
 * <p>Who announces what, today:
 * <ul>
 *   <li>The controllers announce each moment right where they tell the screen to show it: a new turn, the
 *   tail striking the dice, the dice landing, a 6, a multiplying special die, a Double Block, a protection
 *   square, a screen change.</li>
 *   <li>{@link #watchButtons} announces every button press on every screen, without any screen being edited.</li>
 *   <li>Lightning on the Hard board can be announced by the board once it is drawn.</li>
 * </ul>
 * If an animation starts announcing a moment itself, the call in the controller should go. Until it does, the
 * audio system ignores a repeat of the same sound that comes too soon after the last one, so a moment announced
 * from both places is still heard only once.
 *
 * <p>Premium Ocean adds a second list, {@link Type}: moments of the animations, frame by frame, for anything
 * that wants to follow them through {@link #observe}. The audio system does not listen to them, because most
 * of them are already heard through {@link Sfx}. Owner of this part: Mohamed.
 *
 * <p>Both lists have {@code DICE_LANDED} and {@code SIX_ROLLED}: {@code fire(Event.SIX_ROLLED)} is heard,
 * {@code fire(Type.SIX_ROLLED)} only tells the observers and plays nothing. With reduced motion no lightning is
 * drawn or announced, and the Hard game keeps its rare thunder as ambience: that setting is about movement, and
 * sound has its own mute and volume.
 *
 * <p>Listeners run on the thread that fires, which is the Swing event thread. A failing listener is skipped
 * and never stops the game or the other listeners. Owner: Rakan Ziyan.
 */
public final class VisualEvents {

    /** The moments. */
    public enum Event {
        /** A button was pressed (any screen). */
        BUTTON_PRESSED,
        /** Another screen is shown. */
        SCREEN_SHOWN,
        /** A new player's turn begins. */
        TURN_STARTED,
        /** The shark's tail strikes the dice: the roll begins. */
        TAIL_STRIKE,
        /** The dice come to rest and show their values. */
        DICE_LANDED,
        /** A regular 6 is shown. */
        SIX_ROLLED,
        /** The Boost or UltraBoost die multiplies the move (x2 or more). */
        SPECIAL_DIE,
        /** A Double Block forms: two pieces of one colour on one square. */
        DOUBLE_BLOCK,
        /** A piece stops on a protection square. */
        PROTECTION,
        /** Lightning on the Hard board. */
        LIGHTNING
    }

    /** What an animation is showing. These have no sound of their own: see the class comment. */
    public enum Type {
        /** The tail hits and the dice start to tumble. */
        DICE_ROLL_STARTED,
        /** The dice show their result. */
        DICE_LANDED,
        /** A shark passes one square. */
        SHARK_STEP,
        /** A shark comes to rest. */
        SHARK_LANDED,
        /** A shark leaves its yacht. */
        SHARK_LAUNCHED,
        /** A shark is sent back to its yacht. */
        SHARK_CAPTURED,
        /** A shark reaches the centre. */
        SHARK_FINISHED,
        /** A shark comes to rest on a protected square. */
        SHARK_PROTECTED,
        /** The dice settle on a six. */
        SIX_ROLLED,
        /** A question card shows that the answer was right. */
        ANSWER_CORRECT,
        /** A question card shows that the answer was wrong. */
        ANSWER_WRONG,
        /** A surprise card opens. */
        SURPRISE_OPENED,
        /** The winner arrives on the results screen. */
        MATCH_WON,
        /** The turn card shows another player. */
        TURN_CHANGED
    }

    private static final List<Consumer<Type>> observers = new CopyOnWriteArrayList<>();
    private static final List<Consumer<Event>> listeners = new CopyOnWriteArrayList<>();
    /** For tests: the moments announced, in order. */
    private static final List<Event> fired = new ArrayList<>();
    private static boolean watchingButtons;

    private VisualEvents() {
    }

    /** Announces {@code event} to every listener, in the order they started listening. */
    public static void fire(Event event) {
        synchronized (fired) {
            fired.add(event);
            if (fired.size() > 4096) {                     // a whole game, for the tests
                fired.remove(0);
            }
        }
        for (Consumer<Event> listener : listeners) {
            try {
                listener.accept(event);
            } catch (RuntimeException e) {
                // A listener's failure is its own: the moment and the other listeners go on.
            }
        }
    }

    /** Starts telling {@code listener} about every moment. The same listener added twice still hears each once. */
    public static void listen(Consumer<Event> listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public static void stopListening(Consumer<Event> listener) {
        listeners.remove(listener);
    }

    /** For tests: the moments announced since the last call, oldest first. */
    public static List<Event> takeFired() {
        synchronized (fired) {
            List<Event> copy = new ArrayList<>(fired);
            fired.clear();
            return copy;
        }
    }

    // ------------------------------------------------------------------ animation moments

    /**
     * @param observer receives every later animation moment
     * @return run it to stop observing
     */
    public static Runnable observe(Consumer<Type> observer) {
        observers.add(observer);
        return () -> observers.remove(observer);
    }

    /** Reports an animation moment; an observer that fails is logged and does not disturb the animation. */
    public static void fire(Type type) {
        for (Consumer<Type> observer : observers) {
            try {
                observer.accept(type);
            } catch (RuntimeException e) {
                System.getLogger(VisualEvents.class.getName())
                        .log(System.Logger.Level.WARNING, "Visual event observer failed on " + type, e);
            }
        }
    }

    // ------------------------------------------------------------------ buttons

    /**
     * Announces {@link Event#BUTTON_PRESSED} for every button press in the program. One listener on the whole
     * program hears every mouse release: the left button released inside an enabled button is a press. Installed
     * once; later calls do nothing.
     */
    public static synchronized void watchButtons() {
        if (watchingButtons) {
            return;
        }
        watchingButtons = true;
        try {
            Toolkit.getDefaultToolkit().addAWTEventListener(BUTTONS, AWTEvent.MOUSE_EVENT_MASK);
        } catch (SecurityException | UnsupportedOperationException | java.awt.AWTError e) {
            // No tick then; the buttons work the same.
        }
    }

    private static final AWTEventListener BUTTONS = event -> {
        if (isPress(event)) {
            fire(Event.BUTTON_PRESSED);
        }
    };

    /** @return true for a left-button release inside an enabled button */
    static boolean isPress(AWTEvent event) {
        if (!(event instanceof MouseEvent e) || e.getID() != MouseEvent.MOUSE_RELEASED
                || !SwingUtilities.isLeftMouseButton(e) || !(e.getComponent() instanceof AbstractButton button)) {
            return false;
        }
        return button.isEnabled() && button.contains(e.getPoint());
    }

    /** For tests: the button listener, as installed. */
    static AWTEventListener buttonWatcher() {
        return BUTTONS;
    }
}
