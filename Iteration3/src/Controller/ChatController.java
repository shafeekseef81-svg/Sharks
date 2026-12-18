package Controller;

import java.awt.Component;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

import Model.ChatLog;
import Model.ChatMessage;
import Model.Emoji;
import Model.GameEvent;
import Model.GameModel;
import Model.PlayerColor;
import View.ChatBar;
import View.GameBoardView;
import View.PieceChatPanel;
import View.components.ReactionLayer;

/**
 * The players' chat of one game (bonus B11). It joins the chat row to the game's {@link ChatLog}, and shows
 * each accepted message in the piece chat and each reaction also over the board.
 *
 * <p>It never changes the game: it only reads the players and listens for a new turn, when the sender
 * becomes the current player (design {@code B11_EmojiChat_Design.md}, R6). Attaching it never takes the
 * keyboard focus, so Space still rolls (R5).
 *
 * <p>Owner: Shafeek Saif (B11).
 */
public final class ChatController implements ChatBar.Listener {

    private final GameModel model;
    private final PieceChatPanel chat;
    private final ReactionLayer reactions;
    private final ChatLog log = new ChatLog();

    private ChatController(GameModel model, PieceChatPanel chat, ReactionLayer reactions) {
        this.model = model;
        this.chat = chat;
        this.reactions = reactions;
    }

    /**
     * Starts the chat of a new game.
     *
     * @param model       the new game
     * @param bar         the chat row
     * @param chat        the piece chat, where messages and reactions appear
     * @param reactions   the layer over the board, where reactions float
     * @param focusTarget where the row gives the focus back (the board)
     * @return the chat of this game
     */
    public static ChatController attach(GameModel model, ChatBar bar, PieceChatPanel chat, ReactionLayer reactions,
                                        Component focusTarget) {
        ChatController controller = new ChatController(model, chat, reactions);
        bar.setPlayers(model.players());
        bar.setSender(model.currentPlayer().color());
        bar.setFocusTarget(focusTarget);
        // R5: a click on the board takes the focus back from the chat field, so the next Space rolls again.
        // The board is new for every game, so this listener never outlives its game.
        focusTarget.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                focusTarget.requestFocusInWindow();
            }
        });
        bar.setListener(controller);
        reactions.setGame(model);
        controller.log.addListener(controller::show);
        model.addListener(event -> {
            if (event.type() == GameEvent.Type.TURN_CHANGED) {
                bar.setSender(model.currentPlayer().color());
            }
        });
        return controller;
    }

    /**
     * Starts the chat of a new game on its board screen.
     *
     * @param model the new game
     * @param view  its board screen, with the chat row, the piece chat and the reaction layer
     * @return the chat of this game
     */
    public static ChatController attach(GameModel model, GameBoardView view) {
        return attach(model, view.chatBar(), view.chat(), view.reactions(), view.board());
    }

    @Override
    public boolean send(PlayerColor sender, String text) {
        return log.postText(sender, model.playerOf(sender).name(), text).isPresent();
    }

    @Override
    public boolean react(PlayerColor sender, Emoji emoji) {
        return log.postReaction(sender, model.playerOf(sender).name(), emoji).isPresent();
    }

    /** For tests: the chat log of this game. */
    ChatLog log() {
        return log;
    }

    private void show(ChatMessage m) {
        if (m.isReaction()) {
            chat.addReaction(m.color(), m.sender(), m.emoji());
            reactions.show(m.color(), m.emoji());
        } else {
            chat.addPlayerMessage(m.color(), m.sender(), m.text());
        }
    }
}
