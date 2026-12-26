package View;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.util.Arrays;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import View.components.CustomButton;
import View.components.Icons;
import View.components.StyledTextField;
import View.components.Theme;
import View.components.UiKit;
import View.ocean.GlassPanel;
import View.ocean.OceanBackdrop;
import View.ocean.OceanButton;
import View.ocean.OceanField;
import View.ocean.OceanNotice;
import View.ocean.OceanStyle;

/**
 * The administrator login screen that guards Question Management (SRS 3.1.1, FR-51, FR-53, NFR-17).
 * Task T3-03, owner: Mohamed Zereny.
 *
 * <p>The screen holds no rules (NFR-08): it shows two fields, a Log In and a Back button and a message, and
 * reports clicks. {@code Controller.AdminLoginController} decides what a click means, using
 * {@code Model.AdminAuthenticator}.
 *
 * <p>Accessibility: every field has a visible label tied to it with {@link JLabel#setLabelFor}, an
 * accessible name and a mnemonic (Alt+U, Alt+P); Enter logs in; Tab goes username, password, Log In;
 * all text is at least 12 pt (NFR-24); the message is also given as the accessible description of the
 * Log In button, so a screen reader announces it.
 */
public class AdminLoginView extends OceanBackdrop implements ScreenView {

    /** Width of the fields, the button and the message inside the card. */
    private static final int CARD_WIDTH = 360;

    private final StyledTextField username =
            new OceanField.Text("Username", Icons.Type.USER);
    private final StyledTextField.Password password =
            new OceanField.Password("Password", Icons.Type.LOCK);
    private final CustomButton login = new OceanButton("Log In", Icons.Type.ARROW_RIGHT, OceanButton.Kind.GOLD);
    private final CustomButton back = new OceanButton("Main Menu", Icons.Type.BACK, OceanButton.Kind.GLASS);
    private final JLabel message = new OceanNotice(OceanNotice.Kind.PROBLEM, 13.5f);
    private final JPanel messageBox = new JPanel(new BorderLayout());
    /** The plain message text; the label itself holds it as wrapping HTML. */
    private String shownMessage = "";

    public AdminLoginView() {
        super(new BorderLayout(0, 18), Scene.SHARK);
        setBorder(BorderFactory.createEmptyBorder(22, 40, 20, 40));
        username.setName("login.username");
        password.setName("login.password");
        login.setName("login.submit");
        back.setName("login.back");
        message.setName("login.message");
        username.setMaxLength(40);

        add(OceanStyle.header(back, "Question Management",
                "Administrator access only. Log in to view and edit the question bank.", null), BorderLayout.NORTH);
        JPanel center = new JPanel(new GridBagLayout());
        center.setOpaque(false);
        // On the left, over the plain water, like the options of the main menu.
        GridBagConstraints at = new GridBagConstraints();
        at.weightx = 1;
        at.weighty = 1;
        at.anchor = GridBagConstraints.WEST;
        center.add(card(), at);
        add(center, BorderLayout.CENTER);
    }

    private JComponent card() {
        GlassPanel card = new GlassPanel(new BorderLayout(), true);
        card.setPadding(24, 30, 24, 30);
        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));

        JPanel head = new JPanel(new BorderLayout(14, 0));
        head.setOpaque(false);
        head.add(new OceanStyle.Emblem(56), BorderLayout.WEST);
        head.add(OceanStyle.heading("Administrator Login", 21f, OceanStyle.TEXT), BorderLayout.CENTER);
        body.add(left(sized(head)));
        body.add(UiKit.vgap(18));
        body.add(left(fieldLabel("Username", 'U', username)));
        body.add(UiKit.vgap(6));
        body.add(left(sized(username)));
        body.add(UiKit.vgap(14));
        body.add(left(fieldLabel("Password", 'P', password)));
        body.add(UiKit.vgap(6));
        body.add(left(sized(password)));
        body.add(UiKit.vgap(18));
        login.setFont(OceanStyle.title(18f));
        body.add(left(sized(login, 52)));
        body.add(UiKit.vgap(12));
        messageBox.setOpaque(false);
        messageBox.add(message);
        messageBox.setName("login.messageBox");
        messageBox.setVisible(false);
        body.add(left(messageBox));

        username.getAccessibleContext().setAccessibleName("Administrator username");
        password.getAccessibleContext().setAccessibleName("Administrator password");
        card.add(body);
        return card;
    }

    private static JLabel fieldLabel(String text, char mnemonic, JComponent field) {
        JLabel label = UiKit.label(text, Theme.font(Font.BOLD, 14f), OceanStyle.TEXT);
        label.setLabelFor(field);
        label.setDisplayedMnemonic(mnemonic);
        return label;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    private static JComponent sized(JComponent c) {
        return sized(c, c.getPreferredSize().height);
    }

    private static JComponent sized(JComponent c, int height) {
        Dimension d = new Dimension(CARD_WIDTH, height);
        c.setPreferredSize(d);
        c.setMaximumSize(d);
        return c;
    }

    /**
     * @param onLogin runs on Log In, or Enter through {@link #defaultButton()}
     * @param onBack runs on Main Menu
     */
    public void setActions(Runnable onLogin, Runnable onBack) {
        login.addActionListener(e -> onLogin.run());
        back.addActionListener(e -> onBack.run());
    }

    /** @return the typed username, without surrounding spaces */
    public String username() {
        return username.getText().trim();
    }

    /**
     * Returns the typed password and clears the field at once, so the password stays in memory only as
     * long as the caller needs it. The caller wipes the returned array.
     */
    public char[] takePassword() {
        char[] typed = password.getPassword();
        password.setText("");
        return typed;
    }

    /**
     * Shows an error and marks the fields (FR-53: the same mark on both, so the screen does not say which
     * credential was wrong). Moves the focus to the field the administrator should fill next.
     */
    public void showError(String text, boolean focusUsername) {
        setMessage(text);
        username.setError(true);
        password.setError(true);
        setInputEnabled(true);
        (focusUsername ? username : password).requestFocusInWindow();
    }

    /** Shows the lock message and disables the fields and Log In until {@link #unlock()} (NFR-17). */
    public void showLocked(String text) {
        setMessage(text);
        setInputEnabled(false);
    }

    /** Ends the locked look: fields and Log In work again and the message is cleared. */
    public void unlock() {
        setInputEnabled(true);
        clearMessage();
        password.requestFocusInWindow();
    }

    /** Empties both fields and the message, for example after a login or when leaving the screen. */
    public void reset() {
        username.setText("");
        char[] none = password.getPassword();
        Arrays.fill(none, '\0');
        password.setText("");
        setInputEnabled(true);
        clearMessage();
    }

    /** @return the message shown, or an empty string */
    public String messageText() {
        return shownMessage;
    }

    /** @return whether the fields and Log In accept input (false while locked) */
    public boolean isInputEnabled() {
        return login.isEnabled();
    }

    private void setMessage(String text) {
        shownMessage = text;
        // Wraps inside the card (360 px minus the padding, the icon and its gap) instead of cutting the text off.
        UiKit.setWrapped(message, text, CARD_WIDTH - 24 - 16 - 9);
        Dimension fit = new Dimension(CARD_WIDTH, messageBox.getLayout().preferredLayoutSize(messageBox).height);
        messageBox.setPreferredSize(fit);
        messageBox.setMaximumSize(fit);
        messageBox.setVisible(true);
        login.getAccessibleContext().setAccessibleDescription(text);
        revalidate();
        repaint();
    }

    private void clearMessage() {
        shownMessage = "";
        message.setText(" ");
        messageBox.setVisible(false);
        username.setError(false);
        password.setError(false);
        login.getAccessibleContext().setAccessibleDescription(null);
        revalidate();
        repaint();
    }

    private void setInputEnabled(boolean enabled) {
        username.setEnabled(enabled);
        password.setEnabled(enabled);
        login.setEnabled(enabled);
    }

    @Override
    public JButton defaultButton() {
        return login;
    }

    @Override
    public void onShow() {
        username.requestFocusInWindow();
    }
}
