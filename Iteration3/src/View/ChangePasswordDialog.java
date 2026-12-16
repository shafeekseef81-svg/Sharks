package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;

import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import Model.PasswordPolicy;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.Icons;
import View.components.StyledTextField;
import View.components.Theme;
import View.components.UiKit;

/**
 * The administrator changes the password (T3-04, FR-55): the current password, the new one twice, and one
 * message line. The rules are checked by the controller and the Model; this card only collects the input.
 */
public class ChangePasswordDialog extends CustomPanel {

    private static final int WIDTH = 440;
    private String problem = "";

    private final StyledTextField.Password current = field("Current password", "password.current");
    private final StyledTextField.Password replacement = field("New password", "password.new");
    private final StyledTextField.Password repeat = field("New password again", "password.repeat");
    private final JLabel message = UiKit.label(" ", Theme.font(Font.PLAIN, 13f), Theme.DANGER);
    private final CustomButton save;

    /**
     * @param onSave   called with Save (or Enter in the last field)
     * @param onCancel called with Cancel
     */
    public ChangePasswordDialog(Runnable onSave, Runnable onCancel) {
        super(new BorderLayout(0, 16), Style.CARD);
        setPadding(22, 26, 20, 26);
        setName("dialog.changePassword");

        JPanel top = new JPanel(new BorderLayout(14, 0));
        top.setOpaque(false);
        top.add(new ConfirmDialog.IconBadge(Icons.Type.LOCK, Theme.ACCENT), BorderLayout.WEST);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(UiKit.label("Change Password", Theme.font(Font.BOLD, 20f), Theme.TEXT));
        texts.add(UiKit.vgap(4));
        texts.add(UiKit.label("At least " + PasswordPolicy.MIN_LENGTH + " characters, with a letter and a digit.",
                Theme.font(Font.PLAIN, 13.5f), Theme.TEXT_MUTED));
        top.add(texts, BorderLayout.CENTER);
        add(top, BorderLayout.NORTH);

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        row(body, "Current password", 'C', current);
        row(body, "New password", 'N', replacement);
        JLabel again = row(body, "New password again", 'A', repeat);
        // Swing underlines the first 'a' (in "password"); put the underline under "again".
        again.setDisplayedMnemonicIndex("New password again".indexOf("again"));
        message.setName("password.message");
        message.setVisible(false);
        body.add(left(message));
        add(body, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        CustomButton cancel = new CustomButton("Cancel", CustomButton.Variant.SECONDARY);
        cancel.setName("password.cancel");
        cancel.addActionListener(e -> onCancel.run());
        save = new CustomButton("Save Password", Icons.get(Icons.Type.CHECK, 18, Color.WHITE),
                CustomButton.Variant.PRIMARY);
        save.setName("password.save");
        save.addActionListener(e -> onSave.run());
        repeat.addActionListener(e -> onSave.run());
        footer.add(cancel);
        footer.add(save);
        add(footer, BorderLayout.SOUTH);
    }

    /** @return the current password; the field is emptied (the caller wipes the array) */
    public char[] takeCurrent() {
        return take(current);
    }

    /** @return the new password; the field is emptied */
    public char[] takeNew() {
        return take(replacement);
    }

    /** @return the repeated new password; the field is emptied */
    public char[] takeRepeat() {
        return take(repeat);
    }

    /** Shows a problem under the fields; the fields were emptied, so the administrator types them again. */
    public void showProblem(String text) {
        problem = text;
        // Wrapped to the card's inner width, so a long problem is shown whole (NFR-11).
        UiKit.setWrapped(message, text, WIDTH - 2 * 26 - 16);
        message.setVisible(true);
        current.setError(true);
        replacement.setError(true);
        repeat.setError(true);
        current.requestFocusInWindow();
        revalidate();
        repaint();
    }

    /** @return the problem shown, or an empty string */
    public String problemText() {
        return message.isVisible() ? problem : "";
    }

    public CustomButton saveButton() {
        return save;
    }

    /** Test helper: types the three passwords. */
    public void type(String currentText, String newText, String repeatText) {
        current.setText(currentText);
        replacement.setText(newText);
        repeat.setText(repeatText);
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(WIDTH, super.getPreferredSize().height);
    }

    private static char[] take(StyledTextField.Password field) {
        char[] value = field.getPassword();
        field.setText("");
        return value;
    }

    private static StyledTextField.Password field(String accessibleName, String name) {
        StyledTextField.Password f = new StyledTextField.Password(accessibleName, Icons.get(Icons.Type.LOCK, 16,
                Theme.TEXT_MUTED));
        f.setName(name);
        f.getAccessibleContext().setAccessibleName(accessibleName);
        return f;
    }

    private static JLabel row(JPanel body, String text, char mnemonic, JComponent field) {
        JLabel label = UiKit.label(text, Theme.font(Font.BOLD, 14f), Theme.TEXT);
        label.setLabelFor(field);
        label.setDisplayedMnemonic(mnemonic);
        body.add(left(label));
        body.add(UiKit.vgap(5));
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        body.add(left(field));
        body.add(UiKit.vgap(10));
        return label;
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }
}
