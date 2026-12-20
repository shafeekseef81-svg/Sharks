package Model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * The chat of one game (bonus B11): it checks and keeps the players' messages and reactions, and tells its
 * listeners about each one it accepts. It never changes the game, and it saves nothing.
 *
 * <p>Rules (design {@code B11_EmojiChat_Design.md}, section 3): a text is cleaned and at most
 * {@value #MAX_LENGTH} characters long, a blank text is refused (R1), and each sender may post at most one
 * message or reaction per {@value #MIN_GAP_MILLIS} ms (R2).
 *
 * <p>Owner: Shafeek Saif (B11).
 */
public final class ChatLog {

    /** Longest text, in characters, after cleaning (R1). */
    public static final int MAX_LENGTH = 80;
    /** Shortest time between two messages of the same sender, in milliseconds (R2). */
    public static final long MIN_GAP_MILLIS = 1000;

    private final LongSupplier clock;
    private final List<ChatMessage> messages = new ArrayList<>();
    private final List<Consumer<ChatMessage>> listeners = new ArrayList<>();
    private final Map<PlayerColor, Long> lastPost = new EnumMap<>(PlayerColor.class);

    /** A chat that reads the wall clock. */
    public ChatLog() {
        this(System::currentTimeMillis);
    }

    /** @param clock the time in milliseconds (replaced in tests) */
    ChatLog(LongSupplier clock) {
        this.clock = clock;
    }

    /**
     * Cleans a typed text (R1): every control character becomes a space, the ends are trimmed, and the text is
     * cut to {@value #MAX_LENGTH} characters.
     *
     * @param raw the text as typed; {@code null} counts as empty
     * @return the cleaned text, possibly empty
     */
    public static String clean(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length());
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            sb.append(c < 0x20 || c == 0x7F ? ' ' : c);
        }
        String text = sb.toString().trim();
        return text.length() > MAX_LENGTH ? text.substring(0, MAX_LENGTH).trim() : text;
    }

    /**
     * Posts a player's text.
     *
     * @return the accepted message, or empty if the cleaned text is blank or the sender posted less than
     *         {@value #MIN_GAP_MILLIS} ms ago
     */
    public Optional<ChatMessage> postText(PlayerColor color, String sender, String raw) {
        String text = clean(raw);
        if (text.isEmpty()) {
            return Optional.empty();
        }
        return post(color, sender, text, null);
    }

    /**
     * Posts an emoji reaction.
     *
     * @return the accepted message, or empty if the sender posted less than {@value #MIN_GAP_MILLIS} ms ago
     */
    public Optional<ChatMessage> postReaction(PlayerColor color, String sender, Emoji emoji) {
        return post(color, sender, null, emoji);
    }

    private Optional<ChatMessage> post(PlayerColor color, String sender, String text, Emoji emoji) {
        long now = clock.getAsLong();
        Long last = lastPost.get(color);
        if (last != null && now - last < MIN_GAP_MILLIS) {
            return Optional.empty();
        }
        ChatMessage message = new ChatMessage(color, sender, now, text, emoji);
        lastPost.put(color, now);
        messages.add(message);
        for (Consumer<ChatMessage> listener : List.copyOf(listeners)) {
            listener.accept(message);
        }
        return Optional.of(message);
    }

    /** @return the accepted messages, oldest first (read-only) */
    public List<ChatMessage> messages() {
        return Collections.unmodifiableList(messages);
    }

    /** @param listener told about every message this log accepts, after it is kept */
    public void addListener(Consumer<ChatMessage> listener) {
        listeners.add(listener);
    }
}
