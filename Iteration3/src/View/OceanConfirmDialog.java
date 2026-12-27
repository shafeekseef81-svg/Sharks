package View;

import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Graphics;

import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import View.components.CustomButton;
import View.components.Icons;
import View.components.Theme;
import View.components.UiKit;
import View.ocean.GlassPanel;
import View.ocean.OceanButton;
import View.ocean.OceanStyle;

/**
 * TEMPORARY ADAPTER: a {@link ConfirmDialog} in the Premium Ocean look, for the cards that only Question
 * Management opens. The shared ConfirmDialog is also used by the game and the menu, so it is not changed here;
 * once it has the new look, this class can be deleted and its two callers go back to ConfirmDialog.
 */
public class OceanConfirmDialog extends ConfirmDialog {

    /** The width of a line of text beside the badge. */
    private static final int TEXT_WIDTH = 330;

    private final CustomButton confirm;
    private final CustomButton cancel;

    /** The parameters are those of {@link ConfirmDialog}. */
    public OceanConfirmDialog(String title, String message, String confirmText, String cancelText, boolean danger,
                              Icons.Type icon, Runnable onConfirm, Runnable onCancel) {
        super(title, message, confirmText, cancelText, danger, icon, onConfirm, onCancel);
        removeAll();
        JPanel top = new JPanel(new BorderLayout(16, 0));
        top.setOpaque(false);
        JPanel badge = new JPanel(new BorderLayout());
        badge.setOpaque(false);
        badge.add(new IconBadge(icon, danger ? OceanStyle.PROBLEM : OceanStyle.GOLD), BorderLayout.NORTH);
        top.add(badge, BorderLayout.WEST);
        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        JLabel heading = OceanStyle.heading(title, 19f, OceanStyle.TEXT);
        if (heading.getPreferredSize().width > TEXT_WIDTH) {
            UiKit.setWrapped(heading, title, TEXT_WIDTH);   // fonts differ between systems (NFR-23)
        }
        texts.add(heading);
        texts.add(UiKit.vgap(6));
        JLabel text = UiKit.wrap(message, TEXT_WIDTH, Theme.font(Font.PLAIN, 14.5f), OceanStyle.MUTED);
        UiKit.setWrapped(text, breakLongWords(message, text.getFont()), TEXT_WIDTH);
        texts.add(text);
        top.add(texts, BorderLayout.CENTER);
        add(top, BorderLayout.CENTER);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttons.setOpaque(false);
        cancel = cancelText == null ? null : new OceanButton(cancelText, null, OceanButton.Kind.GLASS);
        if (cancel != null) {
            cancel.setName("dialog.cancel");
            cancel.addActionListener(e -> onCancel.run());
            buttons.add(cancel);
        }
        confirm = new OceanButton(confirmText, null, danger ? OceanButton.Kind.DANGER : OceanButton.Kind.GOLD);
        confirm.setName("dialog.confirm");
        confirm.addActionListener(e -> onConfirm.run());
        buttons.add(confirm);
        add(buttons, BorderLayout.SOUTH);
    }

    @Override
    protected void paintComponent(Graphics g) {
        GlassPanel.paintGlass(g, this, true, null, null);
    }

    @Override
    public CustomButton confirmButton() {
        return confirm;
    }

    @Override
    public CustomButton cancelButton() {
        return cancel;
    }

    /**
     * Breaks each word that is wider than a line, such as the path of an exported file: HTML breaks lines at spaces
     * only, so the rest of the word was cut off. The break comes after the last folder separator that fits. Widths are
     * measured as HTML, as they are drawn: on macOS that is a little wider than the font metrics say.
     */
    private static String breakLongWords(String message, Font font) {
        JLabel ruler = new JLabel();
        ruler.setFont(font);
        StringBuilder text = new StringBuilder();
        for (String word : message.split("(?<=\\s)")) {          // the space stays at the end of its word
            while (width(ruler, word.stripTrailing()) > TEXT_WIDTH) {
                int fits = 1;
                while (width(ruler, word.substring(0, fits + 1)) <= TEXT_WIDTH) {
                    fits++;
                }
                int separator = Math.max(word.lastIndexOf('\\', fits - 1), word.lastIndexOf('/', fits - 1));
                int end = separator > 0 ? separator + 1 : fits;
                text.append(word, 0, end).append('\n');
                word = word.substring(end);
            }
            text.append(word);
        }
        return text.toString();
    }

    private static int width(JLabel ruler, String text) {
        ruler.setText("<html>" + UiKit.escape(text) + "</html>");
        return ruler.getPreferredSize().width;
    }
}
