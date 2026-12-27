package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.event.ActionEvent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

import javax.swing.AbstractAction;
import javax.swing.BorderFactory;
import javax.swing.InputMap;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JMenuItem;
import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import javax.swing.text.AbstractDocument;
import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

import Model.ChatLog;
import Model.Emoji;
import Model.Player;
import Model.PlayerColor;
import View.components.BoardComponent;
import View.components.EmojiIcons;
import View.components.Icons;
import View.components.Theme;

/**
 * The chat row under the piece chat (bonus B11): {@code [sender pawn] [message field] [emoji] [send]}.
 *
 * <p>It only collects what a player wants to say and passes it to its {@link Listener}; the controller decides
 * what is accepted. Rules of the design {@code B11_EmojiChat_Design.md}:
 * <ul>
 *   <li>the field holds at most {@link ChatLog#MAX_LENGTH} characters and no line breaks (R1);</li>
 *   <li>a refused message keeps its text (R2);</li>
 *   <li>Space and M typed in the field never reach the board screen's roll and sound shortcuts (R4);</li>
 *   <li>Enter keeps the focus in the field; Esc, the send button and an emoji give it back to the board, and the
 *       buttons never take the focus on a mouse click (R5).</li>
 * </ul>
 *
 * <p>Owner: Shafeek Saif (B11).
 */
public class ChatBar extends JPanel {

    /** What the row asks for; the controller answers whether it was accepted. */
    public interface Listener {

        /**
         * @param sender who writes
         * @param text   the text as typed
         * @return true if the message was accepted
         */
        boolean send(PlayerColor sender, String text);

        /**
         * @param sender who reacts
         * @param emoji  the reaction
         * @return true if the reaction was accepted
         */
        boolean react(PlayerColor sender, Emoji emoji);
    }

    /** Shown in the empty field. */
    static final String PLACEHOLDER = "Type a message…";
    /**
     * Height of the row, in pixels. Not called HEIGHT: inside the nested button and field classes, which are
     * Components, that name means {@code ImageObserver.HEIGHT} (2).
     */
    static final int ROW_HEIGHT = 34;

    private final MessageField field = new MessageField();
    private final RowButton senderButton;
    private final RowButton emojiButton;
    private final RowButton sendButton;
    private final JPopupMenu senders = new JPopupMenu();
    private final EmojiPicker picker;
    private List<Player> players = List.of();
    private PlayerColor sender;
    private Listener listener;
    private Component focusTarget;

    /** An empty row; {@link #setPlayers} and {@link #setListener} make it work. */
    public ChatBar() {
        super(new BorderLayout(6, 0));
        setName("chat.bar");
        setOpaque(false);
        senderButton = new RowButton("chat.sender", "Writing as", g -> {
            if (sender != null) {
                BoardComponent.pawnIcon(sender, 24).paintIcon(this, g, (ROW_HEIGHT - 24) / 2, (ROW_HEIGHT - 24) / 2);
            }
        });
        emojiButton = new RowButton("chat.emoji", "Emoji",
                g -> EmojiIcons.paint(g, Emoji.GRIN, (ROW_HEIGHT - 22) / 2.0, (ROW_HEIGHT - 22) / 2.0, 22));
        sendButton = new RowButton("chat.send", "Send message", g -> {
            g.setColor(Theme.ACCENT);
            g.fill(new Ellipse2D.Double(4, 4, ROW_HEIGHT - 8, ROW_HEIGHT - 8));
            Icons.paint(g, Icons.Type.ARROW_RIGHT, 10, 10, ROW_HEIGHT - 20, Color.WHITE);
        });
        picker = new EmojiPicker(this::react);
        senders.setName("chat.senders");

        senderButton.addActionListener(e -> {
            if (senderButton.isShowing()) {
                senders.show(senderButton, 0, -senders.getPreferredSize().height);
            }
        });
        emojiButton.addActionListener(e -> {
            if (emojiButton.isShowing()) {
                // Above the button and ending at its right edge: the row sits at the window's right edge, and a
                // popup that does not fit inside the window becomes a separate window that can keep the keys.
                Dimension size = picker.getPreferredSize();
                picker.show(emojiButton, emojiButton.getWidth() - size.width, -size.height);
            }
        });
        sendButton.addActionListener(e -> {
            if (send()) {
                focusBack();
            }
        });
        field.addActionListener(e -> send());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 4, 0));
        buttons.setOpaque(false);
        buttons.add(emojiButton);
        buttons.add(sendButton);
        add(senderButton, BorderLayout.WEST);
        add(field, BorderLayout.CENTER);
        add(buttons, BorderLayout.EAST);
    }

    /** @param listener asked to accept each message and reaction */
    public void setListener(Listener listener) {
        this.listener = listener;
    }

    /**
     * The players who can write. The sender becomes the first player unless it is one of them already.
     *
     * @param players the players of the game, in turn order
     */
    public void setPlayers(List<Player> players) {
        this.players = List.copyOf(players);
        senders.removeAll();
        for (Player p : this.players) {
            JMenuItem item = new JMenuItem(p.name(), BoardComponent.pawnIcon(p.color(), 18));
            item.setName("chat.sender." + p.color().name().toLowerCase(Locale.ROOT));
            item.addActionListener(e -> setSender(p.color()));
            senders.add(item);
        }
        boolean known = this.players.stream().anyMatch(p -> p.color() == sender);
        if (!known && !this.players.isEmpty()) {
            setSender(this.players.get(0).color());
        }
    }

    /** @param color the player who writes from now on */
    public void setSender(PlayerColor color) {
        sender = color;
        String tip = "Writing as " + nameOf(color);
        senderButton.setToolTipText(tip);
        senderButton.getAccessibleContext().setAccessibleName(tip);
        senderButton.repaint();
    }

    /** @return the player who writes now */
    public PlayerColor sender() {
        return sender;
    }

    /** @param target where Esc, the send button and an emoji put the focus back (the board) */
    public void setFocusTarget(Component target) {
        this.focusTarget = target;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(super.getPreferredSize().width, ROW_HEIGHT);
    }

    /** For tests: the message field. */
    JTextField field() {
        return field;
    }

    /** For tests: the emoji popup. */
    EmojiPicker picker() {
        return picker;
    }

    /** For tests: the list of players to write as. */
    JPopupMenu senders() {
        return senders;
    }

    // ------------------------------------------------------------------ actions

    /** Sends the field's text; the field is cleared only if the message was accepted. */
    private boolean send() {
        String text = field.getText();
        if (text.isBlank() || listener == null || sender == null) {
            return false;
        }
        if (!listener.send(sender, text)) {
            return false;
        }
        field.setText("");
        return true;
    }

    private void react(Emoji emoji) {
        picker.setVisible(false);
        if (listener != null && sender != null) {
            listener.react(sender, emoji);
        }
        SwingUtilities.invokeLater(this::focusBack);      // once the popup has closed
    }

    private void focusBack() {
        if (focusTarget != null) {
            focusTarget.requestFocusInWindow();
        }
    }

    private String nameOf(PlayerColor color) {
        return players.stream().filter(p -> p.color() == color).map(Player::name).findFirst()
                .orElse(color == null ? "" : color.label());
    }

    // ------------------------------------------------------------------ parts

    /** The message field: rounded, with a placeholder, and keys that never reach the board's shortcuts. */
    private final class MessageField extends JTextField {

        MessageField() {
            setName("chat.field");
            setOpaque(false);
            setFont(Theme.font(Font.PLAIN, 13f));
            setForeground(Theme.TEXT);
            setCaretColor(Theme.TEXT);
            setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            setToolTipText("Type a message: Enter sends it, Esc goes back to the board");
            getAccessibleContext().setAccessibleName("Chat message");
            ((AbstractDocument) getDocument()).setDocumentFilter(new OneLineFilter());
            // The placeholder and the focus ring depend on the focus: repaint the whole field when it changes
            // (Swing itself repaints only the caret, which leaves the placeholder cut).
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
            // R4: the board screen binds Space (roll), M (sound) and 1-4 (piece) for the whole window. A press handled here
            // is consumed, so it never reaches them; the typed character is a separate event and is still typed.
            InputMap keys = getInputMap(JComponent.WHEN_FOCUSED);
            keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_SPACE, 0), "chat.type");
            keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_M, 0), "chat.type");
            for (int digit = 1; digit <= 4; digit++) {        // 1-4 choose a piece outside the field
                keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_0 + digit, 0), "chat.type");
                keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_NUMPAD0 + digit, 0), "chat.type");
            }
            keys.put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "chat.leave");
            getActionMap().put("chat.type", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    // nothing: the key types its character
                }
            });
            getActionMap().put("chat.leave", new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    focusBack();
                }
            });
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            double arc = getHeight() - 4;
            g2.setColor(new Color(255, 255, 255, 240));
            g2.fill(new RoundRectangle2D.Double(0, 2, getWidth() - 1, getHeight() - 4, arc, arc));
            if (isFocusOwner()) {
                g2.setColor(Theme.ACCENT);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new RoundRectangle2D.Double(1, 3, getWidth() - 3, getHeight() - 6, arc, arc));
            }
            g2.dispose();
            super.paintComponent(g);
            if (getText().isEmpty() && !isFocusOwner()) {
                Graphics2D p = (Graphics2D) g.create();
                Theme.antialias(p);
                p.setFont(getFont());
                p.setColor(Theme.TEXT_MUTED);
                FontMetrics fm = p.getFontMetrics();
                p.drawString(PLACEHOLDER, getInsets().left, (getHeight() + fm.getAscent() - fm.getDescent()) / 2);
                p.dispose();
            }
        }
    }

    /** R1 in the field: line breaks and tabs become spaces, and the text never grows past the limit. */
    private static final class OneLineFilter extends DocumentFilter {

        @Override
        public void insertString(FilterBypass fb, int offset, String text, AttributeSet attrs)
                throws BadLocationException {
            replace(fb, offset, 0, text, attrs);
        }

        @Override
        public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
                throws BadLocationException {
            if (text == null) {
                super.replace(fb, offset, length, null, attrs);
                return;
            }
            String clean = text.replace('\r', ' ').replace('\n', ' ').replace('\t', ' ');
            int room = ChatLog.MAX_LENGTH - (fb.getDocument().getLength() - length);
            if (room <= 0) {
                return;
            }
            super.replace(fb, offset, length, clean.length() > room ? clean.substring(0, room) : clean, attrs);
        }
    }

    /** A round button of the row: a light disc, its picture, and the focus ring when Tab reaches it. */
    private static final class RowButton extends JButton {
        private final Consumer<Graphics2D> picture;

        RowButton(String name, String tip, Consumer<Graphics2D> picture) {
            this.picture = picture;
            setName(name);
            setToolTipText(tip);
            getAccessibleContext().setAccessibleName(tip);
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRequestFocusEnabled(false);      // R5: a click leaves the focus where it was; Tab still stops here
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            Dimension d = new Dimension(ROW_HEIGHT, ROW_HEIGHT);
            setPreferredSize(d);
            setMinimumSize(d);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            g2.setColor(new Color(255, 255, 255, getModel().isRollover() ? 70 : 38));
            g2.fill(new Ellipse2D.Double(1, 1, ROW_HEIGHT - 2, ROW_HEIGHT - 2));
            picture.accept(g2);
            if (isFocusOwner()) {
                g2.setColor(Theme.ACCENT);
                g2.setStroke(new BasicStroke(2f));
                g2.draw(new Ellipse2D.Double(1, 1, ROW_HEIGHT - 3, ROW_HEIGHT - 3));
            }
            g2.dispose();
        }
    }
}
