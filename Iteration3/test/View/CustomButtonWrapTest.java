package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Dimension;
import java.awt.FontMetrics;
import java.awt.Insets;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.components.CustomButton;

/**
 * Tests for {@link CustomButton#setWrapWidth}, the label that breaks into lines on the question card's answer
 * buttons. Owner: Shafeek Saif.
 *
 * <p>The button paints its label by hand on one line. On {@code iteration-2} {@code fb6d66b} the correct answer
 * of Q-036 (671 px) was painted on a 502 px button and ran past its right edge. Only the answer buttons set a
 * wrap width; every other button in the game keeps one line and its old size.
 */
class CustomButtonWrapTest {

    /** The correct answer of Q-036, as the card shows it. */
    private static final String LONG = "A.  Verification: are we building the product right? "
            + "Validation: are we building the right product?";
    private static final int WIDTH = 460;

    private static CustomButton button(String text, int wrapWidth) {
        CustomButton button = new CustomButton(text, CustomButton.Variant.SECONDARY);
        button.setWrapWidth(wrapWidth);
        return button;
    }

    private static int width(CustomButton button, String text) {
        return button.getFontMetrics(button.getFont()).stringWidth(text);
    }

    @Test
    @DisplayName("Without a wrap width a long label stays on one line, as on every button outside the card")
    void noWrapWidthKeepsOneLine() {
        CustomButton plain = new CustomButton(LONG, CustomButton.Variant.SECONDARY);
        assertEquals(List.of(LONG), plain.lines());
        assertTrue(width(plain, LONG) > WIDTH, "the test label must be wider than the wrap width");
    }

    @Test
    @DisplayName("A label that fits stays on one line, with the same size as before")
    void labelThatFitsIsUnchanged() {
        String text = "B.  They mean exactly the same thing";
        CustomButton wrapped = button(text, WIDTH);
        CustomButton plain = new CustomButton(text, CustomButton.Variant.SECONDARY);
        assertEquals(List.of(text), wrapped.lines());
        assertEquals(plain.getPreferredSize(), wrapped.getPreferredSize());
    }

    @Test
    @DisplayName("A label wider than the wrap width breaks at spaces into lines that fit, losing no word")
    void longLabelBreaksIntoLinesThatFit() {
        CustomButton button = button(LONG, WIDTH);
        List<String> lines = button.lines();
        assertTrue(lines.size() > 1, "the label was not broken: " + lines);
        for (String line : lines) {
            assertTrue(width(button, line) <= WIDTH, "line wider than " + WIDTH + " px: '" + line + "'");
        }
        assertEquals(words(LONG), words(String.join(" ", lines)));
        assertTrue(lines.get(0).startsWith("A.  "), "the answer letter must stay at the start: " + lines);
    }

    @Test
    @DisplayName("A broken label makes the button taller, not wider, so every line has room")
    void brokenLabelGrowsInHeight() {
        CustomButton button = button(LONG, WIDTH);
        Dimension size = button.getPreferredSize();
        Insets in = button.getInsets();
        FontMetrics fm = button.getFontMetrics(button.getFont());
        assertTrue(size.width <= in.left + WIDTH + in.right, "the button grew wider: " + size.width);
        assertTrue(size.height >= in.top + button.lines().size() * fm.getHeight() + in.bottom,
                "no room for " + button.lines().size() + " lines in " + size.height + " px");
        assertTrue(size.height > new CustomButton("A.  Short", CustomButton.Variant.SECONDARY)
                .getPreferredSize().height, "a two-line button must be taller than a one-line one");
    }

    @Test
    @DisplayName("A single word wider than the wrap width keeps a line of its own instead of being lost")
    void wordWiderThanTheWrapWidthKeepsItsLine() {
        String word = "Supercalifragilisticexpialidocious";
        CustomButton button = button("A.  " + word + " end", 120);
        assertTrue(button.lines().contains(word), "the long word was split or dropped: " + button.lines());
    }

    private static List<String> words(String text) {
        return Arrays.stream(text.split(" ")).filter(w -> !w.isEmpty()).toList();
    }
}
