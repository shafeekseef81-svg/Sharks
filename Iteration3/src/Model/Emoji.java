package Model;

/**
 * The eight emojis a player can react with (bonus B11). The game draws them itself, so they look the same on
 * every system; the label is the emoji's accessible name and its text in the chat transcript.
 *
 * <p>Owner: Shafeek Saif (B11).
 */
public enum Emoji {
    GRIN("Grinning"),
    THUMBS_UP("Thumbs up"),
    WOW("Wow"),
    LAUGH("Laughing"),
    SAD("Sad"),
    PARTY("Party"),
    SHARK("Shark"),
    HEART("Heart");

    private final String label;

    Emoji(String label) {
        this.label = label;
    }

    /** @return the accessible name, e.g. "Laughing" */
    public String label() {
        return label;
    }
}
