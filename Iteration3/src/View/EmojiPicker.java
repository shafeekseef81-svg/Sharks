package View;

import java.awt.GridLayout;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import Model.Emoji;
import View.components.EmojiIcons;

/**
 * The popup of the chat row's emoji button (bonus B11): the eight emojis in two rows. The arrow keys move
 * between them, Enter picks one and Esc closes the popup, as in any Swing menu.
 *
 * <p>Owner: Shafeek Saif (B11).
 */
final class EmojiPicker extends JPopupMenu {

    /** Side of an emoji in the popup, in pixels. */
    static final int ICON_SIZE = 28;

    /** @param onPick told which emoji was picked */
    EmojiPicker(Consumer<Emoji> onPick) {
        setName("chat.emoji.picker");
        setLayout(new GridLayout(2, 4, 2, 2));
        for (Emoji e : Emoji.values()) {
            JMenuItem item = new JMenuItem(EmojiIcons.icon(e, ICON_SIZE));
            item.setName("chat.emoji." + e.name().toLowerCase(Locale.ROOT));
            item.setToolTipText(e.label());
            item.getAccessibleContext().setAccessibleName(e.label());
            item.addActionListener(a -> onPick.accept(e));
            add(item);
        }
    }
}
