package View;

import java.awt.AlphaComposite;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import javax.swing.JComponent;
import javax.swing.Timer;

import Model.Emoji;
import Model.GameEvent;
import Model.GameModel;
import Model.MoveResult;
import Model.Player;
import Model.PlayerColor;
import Model.SquareType;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.DiceComponent;
import View.components.EmojiIcons;
import View.components.Theme;
import View.components.UiKit;

/**
 * The piece chat: the pieces comment on the game in speech bubbles ("I'm out of the castle!", "Ouch, captured!").
 * It observes the {@link GameModel} like the rest of the board screen (Observer, NFR-09) and only turns events
 * into words: it decides nothing about the game (NFR-08). A line about a move appears when the move's animation
 * ends, so the chat never tells what happens before the board shows it.
 *
 * <p>Owner: Mohamed Zereny (Iteration 3, UI redesign).
 */
public class PieceChatPanel extends JComponent {

    /**
     * One bubble: who speaks and what they say.
     *
     * @param kind  a piece's line, or (bonus B11) a player's own message or emoji reaction
     * @param emoji the reaction of a {@link Kind#REACTION} line, otherwise {@code null}
     */
    public record Line(PlayerColor color, String speaker, String text, Kind kind, Emoji emoji) {

        /** Who a bubble comes from. */
        public enum Kind {
            /** A piece comments on the game (white bubble). */
            PIECE,
            /** B11: a player typed it (bubble filled with the player's colour). */
            PLAYER,
            /** B11: a player's emoji reaction. */
            REACTION
        }

        /** A piece's line. */
        public Line(PlayerColor color, String speaker, String text) {
            this(color, speaker, text, Kind.PIECE, null);
        }

        @Override
        public String toString() {
            return speaker + ": " + text;
        }
    }

    /** Bubbles kept; older ones scroll away. */
    static final int MAX_LINES = 40;
    /** B11: side of the emoji in a reaction bubble, in pixels. */
    private static final int REACTION_SIZE = 34;
    /** Fade-in of a new bubble (ms). */
    private static final int FADE_MILLIS = 220;
    /** Height (px) over which a bubble fades out at the top of the panel. */
    private static final int TOP_FADE = 40;
    /** A plain roll is commented only now and then, so the chat does not repeat itself every turn. */
    private static final double SMALL_TALK_CHANCE = 0.3;

    private static final String[] SIX = {"A six! Here we go!", "Six! Make way!", "Yes, a six!"};
    private static final String[] EXIT = {"I'm out of the castle!", "Fresh air at last!", "Out I come!"};
    private static final String[] CAPTURE = {"Gotcha, %s! Back to your castle.", "Sorry, %s, this square is mine!",
            "Caught you, %s!"};
    private static final String[] CAPTURED = {"Ouch! I'll be back...", "Hey! Not fair!", "Back to the castle again..."};
    private static final String[] STAR = {"Safe on a star.", "Nobody can touch me here."};
    private static final String[] QUESTION = {"A question square... wish me luck!", "Quiz time. I studied, I promise."};
    private static final String[] SURPRISE = {"Ooh, a surprise box!", "What's in the gift? Let's see."};
    private static final String[] LONG_MOVE = {"Wheee, %d squares!", "Zoom! %d squares in one go."};
    private static final String[] PIECE_HOME = {"Made it home! (%d/4)", "Home sweet home. (%d/4)"};
    private static final String[] SMALL_TALK = {"Come on, dice...", "Every step counts.", "Watch me go.",
            "Slow and steady."};
    private static final String[] PASS = {"Nothing I can do this time.", "No move for me. Next!"};

    private final Random random;
    private final List<Line> lines = new ArrayList<>();
    private final List<Long> shownAt = new ArrayList<>();
    private final Timer fader;
    private GameModel state;
    /** Increases with every new game, so a delayed line of an old game is dropped. */
    private int generation;
    /** Lines about the roll, said together once the die has stopped tumbling. */
    private final List<Runnable> diceLines = new ArrayList<>();

    public PieceChatPanel() {
        this(new Random());
    }

    /** @param random source for choosing among the phrasings (fixed in tests) */
    PieceChatPanel(Random random) {
        this.random = random;
        setOpaque(false);
        setName("game.chat");
        setPreferredSize(new Dimension(200, 180));
        setMinimumSize(new Dimension(120, 90));
        fader = new Timer(16, e -> {
            repaint();
            if (!fading()) {
                ((Timer) e.getSource()).stop();
            }
        });
    }

    /**
     * Starts the chat of a new game: clears the old bubbles and listens to the new model.
     *
     * @param state the model of the new game
     */
    public void bind(GameModel state) {
        this.state = state;
        generation++;
        diceLines.clear();
        lines.clear();
        shownAt.clear();
        state.addListener(this::onEvent);
        Player first = state.currentPlayer();
        add(first.color(), first.name(), "Good luck, everyone! I'll roll first.");
    }

    /** @return the bubbles, oldest first, as "Name: text" */
    public List<String> transcript() {
        return lines.stream().map(Line::toString).toList();
    }

    /** @return the bubbles, oldest first */
    public List<Line> lines() {
        return List.copyOf(lines);
    }

    // ------------------------------------------------------------------ events to words

    /**
     * Listener of the model. The chat is decoration: whatever goes wrong while it finds its words must never stop
     * the event from reaching the next listener (the controller), so a failure here only costs a bubble.
     */
    private void onEvent(GameEvent e) {
        if (state == null) {
            return;
        }
        try {
            speak(e);
        } catch (RuntimeException ignored) {
            // never let the chat break a turn
        }
    }

    private void speak(GameEvent e) {
        switch (e.type()) {
            case ROLLED -> {
                Player p = e.player();
                if (e.roll().cancelled()) {
                    afterDice(() -> say(p, "Three sixes in a row? That one doesn't count..."));
                } else if (e.roll().regular() == 6) {
                    String line = pick(SIX);
                    afterDice(() -> say(p, line));
                } else if (random.nextDouble() < SMALL_TALK_CHANCE) {
                    String line = pick(SMALL_TALK);
                    afterDice(() -> say(p, line));
                }
            }
            case MOVED -> afterAnimation(e.move(), () -> moved(e.move()));
            case TURN_PASSED -> {
                Player p = e.player();
                String line = pick(PASS);
                afterDice(() -> say(p, line));
            }
            case TURN_SKIPPED -> say(e.player(), "I have to sit this turn out...");
            case PLAYER_FINISHED -> {
                Player finished = e.player();
                afterAnimation(e.move(), () -> say(finished, "All four of us are home! Place " + finished.rank() + "."));
            }
            case GAME_OVER -> {
                List<Player> ranking = state.ranking();
                if (!ranking.isEmpty()) {
                    Player winner = ranking.get(0);
                    afterAnimation(e.move(), () -> say(winner, "Good game, everyone!"));
                }
            }
            default -> {
                // TURN_CHANGED, EFFECT_PENDING, STATE_CHANGED: nothing to say
            }
        }
    }

    private void moved(MoveResult m) {
        try {
            sayMoved(m);
        } catch (RuntimeException ignored) {
            // a delayed line runs from a timer; it must not break the game either
        }
    }

    private void sayMoved(MoveResult m) {
        Player owner = state.playerOf(m.piece().color());
        switch (m.kind()) {
            case EXIT_CASTLE -> say(owner, pick(EXIT));
            case TO_CASTLE -> say(owner, "Back to the castle? Oh no...");
            case TO_FINISH -> say(owner, "A shortcut straight to the finish!");
            default -> {
                // STEPS: see below
            }
        }
        for (MoveResult.Capture c : m.captures()) {
            Player victim = state.playerOf(c.piece().color());
            say(owner, String.format(pick(CAPTURE), victim.name()));
            say(victim, pick(CAPTURED));
        }
        if (m.pieceFinished() && !m.playerFinished()) {
            say(owner, String.format(pick(PIECE_HOME), owner.finishedCount()));
        } else if (m.kind() == MoveResult.Kind.STEPS && m.captures().isEmpty() && m.landedOn() != null) {
            SquareType type = m.landedOn().type();
            if (type == SquareType.QUESTION) {
                say(owner, pick(QUESTION));
            } else if (type == SquareType.SURPRISE) {
                say(owner, pick(SURPRISE));
            } else if (type == SquareType.PROTECTION) {
                say(owner, pick(STAR));
            } else if (m.cells().size() - 1 >= 10) {
                say(owner, String.format(pick(LONG_MOVE), m.cells().size() - 1));
            }
        }
    }

    /** About how long a shark swims out of its castle, back to it or to the finish (ms). */
    private static final int SWIM_MILLIS = 800;

    /** Runs {@code line} when the board has finished animating {@code m} (at once if there is none). */
    private void afterAnimation(MoveResult m, Runnable line) {
        int game = generation;
        int delay = 0;
        if (m != null) {
            delay = m.kind() == MoveResult.Kind.STEPS ? BoardComponent.moveMillis(m.cells().size() - 1) : SWIM_MILLIS;
            if (!m.captures().isEmpty()) {
                delay += Math.min(SWIM_MILLIS, BoardComponent.MAX_TURN_MILLIS - delay);
            }
        }
        Animations.later(delay, () -> {
            if (game == generation) {
                line.run();
            }
        });
    }

    /**
     * Runs {@code line} when the die has stopped ({@link DiceComponent#ROLL_MILLIS}): the model tells the roll
     * at once, but the chat never tells what happens before the board shows it. The lines of one roll share one
     * timer, so they keep their order.
     */
    private void afterDice(Runnable line) {
        diceLines.add(line);
        if (diceLines.size() > 1) {
            return;
        }
        int game = generation;
        Animations.later(DiceComponent.ROLL_MILLIS, () -> {
            List<Runnable> lines = new ArrayList<>(diceLines);
            diceLines.clear();
            if (game == generation) {
                lines.forEach(Runnable::run);
            }
        });
    }

    private void say(Player p, String text) {
        if (p != null) {
            add(p.color(), p.name(), text);
        }
    }

    private String pick(String[] options) {
        return options[random.nextInt(options.length)];
    }

    private void add(PlayerColor color, String speaker, String text) {
        add(new Line(color, speaker, text));
    }

    /**
     * Bonus B11: shows a player's own message, in a bubble filled with the player's colour.
     *
     * @param color the player's colour
     * @param name  the player's name
     * @param text  the message, shown exactly as given
     */
    public void addPlayerMessage(PlayerColor color, String name, String text) {
        add(new Line(color, name, text, Line.Kind.PLAYER, null));
    }

    /**
     * Bonus B11: shows a player's emoji reaction.
     *
     * @param color the player's colour
     * @param name  the player's name
     * @param emoji the reaction
     */
    public void addReaction(PlayerColor color, String name, Emoji emoji) {
        add(new Line(color, name, emoji.label(), Line.Kind.REACTION, emoji));
    }

    private void add(Line line) {
        lines.add(line);
        shownAt.add(System.currentTimeMillis());
        while (lines.size() > MAX_LINES) {
            lines.remove(0);
            shownAt.remove(0);
        }
        if (!Animations.instant && isDisplayable()) {
            fader.start();
        }
        repaint();
    }

    private boolean fading() {
        return !shownAt.isEmpty() && System.currentTimeMillis() - shownAt.get(shownAt.size() - 1) < FADE_MILLIS;
    }

    @Override
    public void removeNotify() {
        fader.stop();
        super.removeNotify();
    }

    // ------------------------------------------------------------------ painting

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        Theme.antialias(g2);
        g2.clipRect(0, 0, getWidth(), getHeight());
        Font nameFont = Theme.font(Font.BOLD, 12f);
        Font textFont = Theme.font(Font.PLAIN, 13f);
        FontMetrics nm = g2.getFontMetrics(nameFont);
        FontMetrics tm = g2.getFontMetrics(textFont);
        int avatar = 26;
        int pad = 9;
        int bubbleW = Math.max(60, getWidth() - avatar - 12);
        int y = getHeight();
        long now = System.currentTimeMillis();
        // Newest at the bottom; draw upwards until the panel is full.
        for (int i = lines.size() - 1; i >= 0 && y > 0; i--) {
            Line line = lines.get(i);
            boolean player = line.kind() == Line.Kind.PLAYER;
            boolean reaction = line.kind() == Line.Kind.REACTION;
            int textWidth = bubbleW - pad * 2 - 3;
            // B11: a player's text is drawn as typed - UiKit.ltr's direction mark would show as a thin bar - and a
            // long word is broken, so it stays inside the bubble.
            List<String> rows = reaction ? List.of()
                    : player ? wrapHard(line.text(), tm, textWidth) : wrap(UiKit.ltr(line.text()), tm, textWidth);
            int h = reaction ? pad + nm.getHeight() + REACTION_SIZE + 4
                    : pad + nm.getHeight() + rows.size() * tm.getHeight() + pad - 2;
            y -= h + 8;
            float alpha = 1f;
            long age = now - shownAt.get(i);
            if (!Animations.instant && age < FADE_MILLIS) {
                alpha = (float) Animations.easeOut(age / (double) FADE_MILLIS);
            }
            if (y < TOP_FADE && i < lines.size() - 1) {
                // The oldest bubble fades out at the top instead of being cut off sharply. B11: never the newest
                // one - in a short panel (35 px at the smallest window) it would be hard to read at once.
                alpha *= Math.max(0f, (y + h) / (float) (h + TOP_FADE));
            }
            int slide = (int) ((1 - alpha) * 10);
            Graphics2D b = (Graphics2D) g2.create();
            b.setComposite(AlphaComposite.SrcOver.derive(Math.max(0f, Math.min(1f, alpha))));
            b.translate(0, y + slide);
            BoardComponent.pawnIcon(line.color(), avatar).paintIcon(this, b, 0, Math.max(0, h - avatar - 2));
            int bx = avatar + 8;
            RoundRectangle2D bubble = new RoundRectangle2D.Double(bx, 0, bubbleW, h, 14, 14);
            b.setColor(new Color(0, 0, 0, 40));
            b.fill(new RoundRectangle2D.Double(bx + 1, 3, bubbleW, h, 14, 14));
            // B11: a player's message is filled with the player's colour, a reaction is tinted with it.
            b.setColor(player ? Theme.player(line.color())
                    : reaction ? Theme.mix(Color.WHITE, Theme.player(line.color()), 0.30) : new Color(255, 255, 255, 236));
            b.fill(bubble);
            Path2D tail = new Path2D.Double();
            tail.moveTo(bx + 1, h - 16);
            tail.lineTo(bx - 7, h - 6);
            tail.lineTo(bx + 1, h - 8);
            tail.closePath();
            b.fill(tail);
            if (!player) {
                b.setColor(Theme.player(line.color()));
                b.setStroke(new BasicStroke(3f));
                b.drawLine(bx + 2, 7, bx + 2, h - 7);
            }
            b.setFont(nameFont);
            b.setColor(player ? Theme.textOn(line.color()) : Theme.playerDark(line.color()));
            b.drawString(UiKit.ltr(line.speaker()), bx + pad + 5, pad + nm.getAscent() - 2);
            if (reaction) {
                EmojiIcons.paint(b, line.emoji(), bx + pad + 5, pad + nm.getHeight(), REACTION_SIZE);
            }
            b.setFont(textFont);
            b.setColor(player ? Theme.textOn(line.color()) : Theme.TEXT);
            int ty = pad + nm.getHeight() + tm.getAscent() - 2;
            for (String row : rows) {
                b.drawString(row, bx + pad + 5, ty);
                ty += tm.getHeight();
            }
            b.dispose();
        }
        g2.dispose();
    }

    /**
     * Bonus B11: word wrap to a pixel width that also breaks a word wider than the width (a pasted link), so a
     * player's message stays inside its bubble. Nothing is lost: the rows hold every character of the text.
     */
    static List<String> wrapHard(String text, FontMetrics fm, int width) {
        List<String> rows = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = row.length() == 0 ? word : row + " " + word;
            if (fm.stringWidth(next) <= width) {
                row.setLength(0);
                row.append(next);
                continue;
            }
            if (row.length() > 0) {
                rows.add(row.toString());
                row.setLength(0);
            }
            String rest = word;
            while (fm.stringWidth(rest) > width) {
                int n = 1;
                while (n < rest.length() && fm.stringWidth(rest.substring(0, n + 1)) <= width) {
                    n++;
                }
                if (n > 1 && n < rest.length() && Character.isLowSurrogate(rest.charAt(n))) {
                    n--;                                      // never split a character made of two chars
                }
                rows.add(rest.substring(0, n));
                rest = rest.substring(n);
            }
            row.append(rest);
        }
        if (row.length() > 0) {
            rows.add(row.toString());
        }
        return rows;
    }

    /** Word wrap to a pixel width. */
    static List<String> wrap(String text, FontMetrics fm, int width) {
        List<String> rows = new ArrayList<>();
        StringBuilder row = new StringBuilder();
        for (String word : text.split(" ")) {
            String next = row.length() == 0 ? word : row + " " + word;
            if (fm.stringWidth(next) <= width || row.length() == 0) {
                row.setLength(0);
                row.append(next);
            } else {
                rows.add(row.toString());
                row.setLength(0);
                row.append(word);
            }
        }
        if (row.length() > 0) {
            rows.add(row.toString());
        }
        return rows;
    }
}
