package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.awt.Font;

import javax.swing.JLabel;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import View.components.Theme;
import View.components.UiKit;

/**
 * Tests for {@link UiKit#setWrapped}, the HTML label used for wrapped text (status line, question and
 * surprise cards). Owner: Shafeek Saif.
 *
 * <p>Swing's HTML renderer draws the left-to-right mark (U+200E) as a thin vertical bar when the text has no
 * right-to-left letters (found while checking #111 on 25/11/2026). The mark is still needed when the text
 * has a Hebrew player name, because without it the words and punctuation are reordered.
 */
class UiKitWrapTest {

    private static final char LRM = '‎';
    private static final String SHAFEEK = "שפיק";
    private static final String MOHAMED = "מוחמד";

    private static String wrapped(String text) {
        JLabel label = UiKit.wrap(text, 300, Theme.font(Font.PLAIN, 14f), Color.BLACK);
        return label.getText();
    }

    @Test
    @DisplayName("English text gets no left-to-right mark, so no thin bar is drawn before it")
    void englishTextHasNoMark() {
        String html = wrapped("Roll the dice to start your turn.");
        assertFalse(html.indexOf(LRM) >= 0, html);
        assertTrue(html.contains(">Roll the dice to start your turn.<"), html);
    }

    @Test
    @DisplayName("Text that starts with a Hebrew player name keeps the mark, so it stays left-to-right")
    void hebrewNameFirstKeepsMark() {
        String html = wrapped(SHAFEEK + " rolled 5 and moves 5 squares.");
        assertTrue(html.contains(">" + LRM + SHAFEEK + " rolled 5"), html);
    }

    @Test
    @DisplayName("An English sentence with a Hebrew name inside keeps the mark")
    void hebrewNameInsideKeepsMark() {
        String html = wrapped("This square was reached by " + MOHAMED + "'s piece during " + SHAFEEK + "'s turn.");
        assertTrue(html.contains(">" + LRM + "This square was reached by " + MOHAMED), html);
    }

    @Test
    @DisplayName("The mark is not doubled, and empty or null text gives an empty label")
    void noDoubleMarkAndEmptyText() {
        String html = wrapped(UiKit.ltr(SHAFEEK + " answers"));
        assertEquals(1, html.chars().filter(c -> c == LRM).count(), html);
        assertTrue(wrapped(null).contains("px'></div>"), wrapped(null));
        assertTrue(wrapped("").contains("px'></div>"), wrapped(""));
    }

    @Test
    @DisplayName("ltr() marks only text with Hebrew letters: chat bubbles and banners drawn with Java2D show no bar")
    void ltrMarksOnlyRightToLeftText() {
        assertEquals("Roll again!", UiKit.ltr("Roll again!"), "English-only text needs no mark");
        assertEquals("‎" + SHAFEEK + " answers", UiKit.ltr(SHAFEEK + " answers"));
        assertEquals("‎" + SHAFEEK, UiKit.ltr(UiKit.ltr(SHAFEEK)), "the mark is never added twice");
    }
}
