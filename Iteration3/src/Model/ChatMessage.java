package Model;

import java.util.Objects;

/**
 * One chat message of a game (bonus B11): a player's short text or an emoji reaction, never both.
 *
 * <p>Owner: Shafeek Saif (B11).
 *
 * @param color      the sender's colour
 * @param sender     the sender's name
 * @param timeMillis when the message was accepted, in milliseconds of the log's clock
 * @param text       the cleaned text, or {@code null} for a reaction
 * @param emoji      the reaction, or {@code null} for a text
 */
public record ChatMessage(PlayerColor color, String sender, long timeMillis, String text, Emoji emoji) {

    /**
     * @throws IllegalArgumentException if the message has both a text and an emoji, or neither
     * @throws NullPointerException     if the colour or the sender is {@code null}
     */
    public ChatMessage {
        Objects.requireNonNull(color, "color");
        Objects.requireNonNull(sender, "sender");
        if ((text == null) == (emoji == null)) {
            throw new IllegalArgumentException("a chat message holds a text or an emoji, not both or neither");
        }
    }

    /** @return true if this message is an emoji reaction */
    public boolean isReaction() {
        return emoji != null;
    }
}
