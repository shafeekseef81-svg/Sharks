package View.components;

import java.util.function.DoubleConsumer;

import javax.swing.Timer;

/** Small timer-based animation helpers. Tests and the screenshot tool switch them to instant mode. */
public final class Animations {

    /** When true, animations jump to their end and delays run immediately. */
    public static volatile boolean instant = false;

    /**
     * The player's "Reduced motion" choice (bonus B9, accessibility): things no longer travel, bounce or
     * spin. Each animation shows its last frame at once and the game goes on after a short, calm pause, so
     * every result is still seen. Unlike {@link #instant}, it is a player setting, not a test switch.
     */
    public static volatile boolean reducedMotion = false;

    /** The pause after an animation's last frame in reduced motion (ms): short, but long enough to see it. */
    public static final int REDUCED_MILLIS = 140;

    /** Delay between two frames of the Swing timer that drives an animation. */
    public static final int FRAME_MILLIS = 15;

    private Animations() {
    }

    /**
     * Calls {@code onFrame} with a progress from 0 to 1 on the Swing thread for {@code durationMs},
     * then runs {@code onDone}.
     */
    public static Timer animate(int durationMs, DoubleConsumer onFrame, Runnable onDone) {
        if (instant || durationMs <= 0) {
            onFrame.accept(1.0);
            if (onDone != null) {
                onDone.run();
            }
            return null;
        }
        if (reducedMotion) {
            onFrame.accept(1.0);
            Timer pause = new Timer(Math.min(durationMs, REDUCED_MILLIS), e -> {
                if (onDone != null) {
                    onDone.run();
                }
            });
            pause.setRepeats(false);
            pause.start();
            return pause;
        }
        Animation animation = new Animation(durationMs, System.nanoTime(), onFrame, onDone);
        Timer timer = new Timer(FRAME_MILLIS, null);
        timer.addActionListener(e -> {
            if (animation.tick(System.nanoTime())) {
                timer.stop();
            }
        });
        timer.start();
        return timer;
    }

    /**
     * The state of one running animation: which progress a frame shows at a given moment, and when the
     * animation ends. It reads no clock itself, so a test can play it with exact times; {@link #animate}
     * drives it from a Swing timer with {@link System#nanoTime()}.
     *
     * <p>Progress depends only on the time since the start, not on how many frames were drawn. A slow
     * machine therefore draws fewer frames but still ends on time, and the last frame is always exactly 1.
     */
    public static final class Animation {
        private final long startNanos;
        private final double durationNanos;
        private final DoubleConsumer onFrame;
        private final Runnable onDone;
        private boolean done;

        /**
         * @param durationMs the length of the animation, more than 0
         * @param startNanos the moment it starts, on the same clock as later {@link #tick} calls
         * @param onFrame receives the progress of each frame, from 0 to 1
         * @param onDone runs once after the last frame; may be null
         */
        public Animation(int durationMs, long startNanos, DoubleConsumer onFrame, Runnable onDone) {
            if (durationMs <= 0) {
                throw new IllegalArgumentException("duration must be positive: " + durationMs);
            }
            this.startNanos = startNanos;
            this.durationNanos = durationMs * 1e6;
            this.onFrame = onFrame;
            this.onDone = onDone;
        }

        /**
         * Draws the frame for the moment {@code nowNanos}. After the end, further ticks do nothing.
         *
         * @return true when the animation has ended, so the caller can stop its timer
         */
        public boolean tick(long nowNanos) {
            if (done) {
                return true;
            }
            double p = Math.max(0.0, Math.min(1.0, (nowNanos - startNanos) / durationNanos));
            onFrame.accept(p);
            if (p >= 1.0) {
                done = true;
                if (onDone != null) {
                    onDone.run();
                }
            }
            return done;
        }

        /** @return whether the last frame has been drawn */
        public boolean isDone() {
            return done;
        }
    }

    /** Runs {@code action} once after a delay (immediately in instant mode). */
    public static void later(int delayMs, Runnable action) {
        if (instant) {
            action.run();
            return;
        }
        Timer timer = new Timer(delayMs, e -> action.run());
        timer.setRepeats(false);
        timer.start();
    }

    public static double easeOut(double t) {
        return 1 - Math.pow(1 - t, 3);
    }

    public static double easeInOut(double t) {
        return t < 0.5 ? 4 * t * t * t : 1 - Math.pow(-2 * t + 2, 3) / 2;
    }
}
