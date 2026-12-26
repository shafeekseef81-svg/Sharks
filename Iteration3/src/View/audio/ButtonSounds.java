package View.audio;

import java.awt.AWTEvent;
import java.awt.Toolkit;
import java.awt.event.AWTEventListener;
import java.awt.event.MouseEvent;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;

/**
 * Bonus B22: a soft water tick whenever the player clicks a button, on every screen, without changing any screen.
 * One listener on the whole program hears every mouse release; a release of the left button on an enabled
 * button, inside it, is a press. Not installed yet: {@code NavigationController} calls {@link #install} once the
 * integration hooks are applied ({@code docs/B22_Audio.md}).
 *
 * <p>Owner: Rakan Ziyan.
 */
public final class ButtonSounds {

    private static boolean installed;

    private ButtonSounds() {
    }

    /** Installs the listener once; later calls do nothing. */
    public static synchronized void install() {
        if (installed) {
            return;
        }
        installed = true;
        try {
            Toolkit.getDefaultToolkit().addAWTEventListener(ButtonSounds::heard, AWTEvent.MOUSE_EVENT_MASK);
        } catch (SecurityException | UnsupportedOperationException e) {
            // No tick then; the buttons work the same.
        }
    }

    private static void heard(AWTEvent event) {
        if (isPress(event)) {
            AudioDirector.shared().effect(SoundEffect.BUTTON);
        }
    }

    /** @return true for a left-button release inside an enabled button */
    static boolean isPress(AWTEvent event) {
        if (!(event instanceof MouseEvent e) || e.getID() != MouseEvent.MOUSE_RELEASED
                || !SwingUtilities.isLeftMouseButton(e) || !(e.getComponent() instanceof AbstractButton button)) {
            return false;
        }
        return button.isEnabled() && button.contains(e.getPoint());
    }

    /** For tests: the listener, as installed. */
    static AWTEventListener listener() {
        return ButtonSounds::heard;
    }
}
