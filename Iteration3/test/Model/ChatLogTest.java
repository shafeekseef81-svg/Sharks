package Model;

import static Model.PlayerColor.GREEN;
import static Model.PlayerColor.RED;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** Bonus B11: the chat log keeps players' messages and reactions, within the design's rules R1 and R2. */
class ChatLogTest {

    private final long[] now = {10_000};
    private final ChatLog log = new ChatLog(() -> now[0]);

    @Test
    @DisplayName("B11 R1: a message is trimmed, control characters become spaces, and it is cut to 80 characters")
    void cleanTrimsAndReplacesControlCharacters() {
        assertEquals("a b", ChatLog.clean("  a\nb \t"));
        assertEquals("x".repeat(80), ChatLog.clean("x".repeat(200)));
        assertEquals("tab here", ChatLog.clean("tab\there\u007F"));
    }

    @Test
    @DisplayName("B11 R1: a blank message is not sent")
    void aBlankMessageIsNotSent() {
        assertTrue(log.postText(RED, "Ann", " \n\t ").isEmpty());
        assertTrue(log.messages().isEmpty());
    }

    @Test
    @DisplayName("B11 R2: one message or reaction per second per sender")
    void oneMessageASecondPerSender() {
        assertTrue(log.postText(RED, "Ann", "hi").isPresent());
        now[0] += 999;
        assertTrue(log.postText(RED, "Ann", "again").isEmpty(), "999 ms later is too soon");
        assertTrue(log.postReaction(RED, "Ann", Emoji.LAUGH).isEmpty(), "a reaction counts too");
        now[0] += 1;
        assertTrue(log.postText(RED, "Ann", "again").isPresent(), "a full second later it is sent");
        assertEquals(List.of("hi", "again"), log.messages().stream().map(ChatMessage::text).toList());
    }

    @Test
    @DisplayName("B11 R2: one sender's limit does not hold back the others")
    void otherSendersAreNotLimited() {
        log.postText(RED, "Ann", "hi");
        assertTrue(log.postText(GREEN, "Ben", "hi").isPresent());
        assertTrue(log.postReaction(PlayerColor.BLUE, "Dan", Emoji.HEART).isPresent());
    }

    @Test
    @DisplayName("B11: listeners hear each accepted message once, in order, and never a refused one")
    void listenersHearEachAcceptedMessageOnce() {
        List<String> heard = new ArrayList<>();
        log.addListener(m -> heard.add(m.sender() + ": " + (m.isReaction() ? m.emoji().label() : m.text())));
        log.postText(RED, "Ann", "a");
        log.postText(RED, "Ann", "b");
        log.postReaction(GREEN, "Ben", Emoji.PARTY);
        assertEquals(List.of("Ann: a", "Ben: Party"), heard);
    }

    @Test
    @DisplayName("B11: a message holds a text or an emoji, never both and never neither")
    void aMessageHoldsTextOrEmojiNeverBoth() {
        assertThrows(IllegalArgumentException.class, () -> new ChatMessage(RED, "Ann", 0, "x", Emoji.SAD));
        assertThrows(IllegalArgumentException.class, () -> new ChatMessage(RED, "Ann", 0, null, null));
        ChatMessage reaction = log.postReaction(RED, "Ann", Emoji.SAD).orElseThrow();
        assertTrue(reaction.isReaction());
        assertEquals(10_000, reaction.timeMillis());
    }

    @Test
    @DisplayName("B11: the eight emojis, in order, with their accessible names")
    void eightEmojisInOrderWithLabels() {
        assertEquals(List.of("Grinning", "Thumbs up", "Wow", "Laughing", "Sad", "Party", "Shark", "Heart"),
                Arrays.stream(Emoji.values()).map(Emoji::label).toList());
    }
}
