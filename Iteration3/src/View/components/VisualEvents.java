package View.components;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

/**
 * Moments of the gameplay animations that something else may want to follow, such as sound. The view reports
 * what it is showing and nothing more: a listener cannot change a rule, a move or the timing of an animation.
 *
 * <p>Events arrive on the Swing thread. With reduced motion the same moments happen, without the travel.
 */
public final class VisualEvents {

    /** What has just appeared on the screen. */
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

    private static final List<Consumer<Type>> LISTENERS = new CopyOnWriteArrayList<>();

    private VisualEvents() {
    }

    /**
     * @param listener receives every later event
     * @return run it to stop listening
     */
    public static Runnable listen(Consumer<Type> listener) {
        LISTENERS.add(listener);
        return () -> LISTENERS.remove(listener);
    }

    /** Reports an event; a listener that fails is logged and does not disturb the animation. */
    public static void fire(Type type) {
        for (Consumer<Type> listener : LISTENERS) {
            try {
                listener.accept(type);
            } catch (RuntimeException e) {
                System.getLogger(VisualEvents.class.getName())
                        .log(System.Logger.Level.WARNING, "Visual event listener failed on " + type, e);
            }
        }
    }
}
