package View;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.Difficulty;
import Model.GameEvent;
import Model.GameModel;
import Model.GameSettings;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.PlayerColor;
import Model.SquareType;
import Model.SurprisePrompt;
import Model.TurnPhase;
import View.components.Animations;
import View.components.DiceComponent;
import View.components.BoardComponent;

/**
 * Tests of the piece chat of the Iteration 3 redesign: the pieces comment on real game events, the right piece
 * speaks, a line about a move waits for the move's animation, and the chat stays bounded. The chat only observes
 * the model (NFR-08, NFR-09); it runs off-screen here. Owner: Mohamed Zereny.
 */
class PieceChatPanelTest {

    private boolean instantBefore;

    @BeforeEach
    void rememberAnimationMode() {
        instantBefore = Animations.instant;
    }

    @AfterEach
    void restoreAnimationMode() {
        Animations.instant = instantBefore;
    }

    private static GameSettings players(Difficulty level, int count) {
        List<GameSettings.PlayerSetup> setup = new ArrayList<>();
        String[] names = {"Mohamed", "Rakan", "Shafeek", "Guest"};
        PlayerColor[] colors = PlayerColor.values();
        for (int i = 0; i < count; i++) {
            setup.add(new GameSettings.PlayerSetup(names[i], colors[i]));
        }
        return new GameSettings(level, setup);
    }

    /** Plays a whole game through the model the way the controller does, resolving every square. */
    private static void playToTheEnd(GameModel m) {
        int guard = 0;
        while (!m.isGameOver()) {
            assertTrue(++guard < 50_000, "the game must end");
            if (m.phase() == TurnPhase.RESOLVING) {
                if (m.pendingEffect().square().type() == SquareType.QUESTION) {
                    m.applyAnswer(m.judgeAnswer(guard % 4));
                } else {
                    SurprisePrompt prompt = m.pendingSurprise();
                    m.applySurprise(prompt.needsChoice()
                            ? m.resolveSurprise(prompt, prompt.targets().get(0)) : prompt.resolve());
                }
            } else if (m.legalMoves().isEmpty()) {
                m.roll();
            } else {
                m.move(m.legalMoves().keySet().iterator().next());
            }
        }
    }

    @Test
    @DisplayName("NFR-08: the chat does not change the game - the same seeds play the same games with and without it")
    void theChatDoesNotChangeTheGame() {
        Animations.instant = true;
        for (Difficulty level : Difficulty.values()) {
            for (long seed = 1; seed <= 3; seed++) {
                List<String> withoutChat = record(level, seed, false);
                List<String> withChat = record(level, seed, true);
                assertEquals(withoutChat, withChat, level + " seed " + seed + ": the chat changed the game");
            }
        }
    }

    /** Every event of a whole game, and the final ranking, as text. */
    private static List<String> record(Difficulty level, long seed, boolean chat) {
        GameModel m = new GameModel(players(level, 4), new Random(seed));
        List<String> log = new ArrayList<>();
        if (chat) {
            new PieceChatPanel(new Random(seed)).bind(m);
        }
        m.addListener(e -> log.add(e.type() + " " + (e.player() == null ? "-" : e.player().name())
                + (e.roll() == null ? "" : " roll " + e.roll().regular() + "/" + e.roll().special())
                + (e.move() == null ? "" : " move " + e.move().piece().color() + " " + e.move().fromProgress()
                        + "->" + e.move().toProgress() + " captures " + e.move().captures().size())));
        playToTheEnd(m);
        for (Player p : m.ranking()) {
            log.add("rank " + p.rank() + " " + p.name());
        }
        return log;
    }

    @Test
    @DisplayName("The chat opens with the first player and is cleared for a new game")
    void opensWithTheFirstPlayer() {
        Animations.instant = true;
        PieceChatPanel chat = new PieceChatPanel(new Random(1));
        GameModel first = new GameModel(players(Difficulty.EASY, 2), new Random(3));
        chat.bind(first);
        assertEquals(1, chat.lines().size());
        assertEquals(first.currentPlayer().name(), chat.lines().get(0).speaker());

        playToTheEnd(first);
        assertTrue(chat.lines().size() > 1);
        chat.bind(new GameModel(players(Difficulty.EASY, 3), new Random(4)));
        assertEquals(1, chat.lines().size(), "a new game starts a new chat");
    }

    @Test
    @DisplayName("In full Medium and Hard games the pieces talk about exits, captures, squares and the end")
    void piecesTalkAboutWhatHappens() {
        Animations.instant = true;
        for (Difficulty level : List.of(Difficulty.MEDIUM, Difficulty.HARD)) {
            for (long seed = 1; seed <= 3; seed++) {
                PieceChatPanel chat = new PieceChatPanel(new Random(seed));
                GameModel m = new GameModel(players(level, 4), new Random(seed));
                chat.bind(m);
                playToTheEnd(m);

                assertEquals(PieceChatPanel.MAX_LINES, chat.lines().size(),
                        level + " seed " + seed + ": a whole game fills the chat, and it keeps only the last bubbles");
                Player winner = m.ranking().get(0);
                assertEquals(winner.name() + ": Good game, everyone!",
                        chat.transcript().get(chat.transcript().size() - 1), level + " seed " + seed
                                + ": the winner has the last word");
                Set<String> speakers = chat.lines().stream().map(PieceChatPanel.Line::speaker)
                        .collect(Collectors.toSet());
                for (String name : speakers) {
                    assertTrue(m.players().stream().anyMatch(p -> p.name().equals(name)),
                            "only players of the game speak: " + name);
                }
                assertTrue(speakers.size() > 1, "more than one piece takes part in the conversation");
            }
        }
    }

    @Test
    @DisplayName("Each event gets its line from the right piece: exit, capture and reply, question, surprise")
    void eachEventGetsItsLine() {
        Animations.instant = true;
        int exits = 0;
        int captures = 0;
        int questions = 0;
        int surprises = 0;
        for (long seed = 1; seed <= 6; seed++) {
            PieceChatPanel chat = new PieceChatPanel(new Random(seed));
            GameModel m = new GameModel(players(Difficulty.HARD, 4), new Random(seed));
            List<MoveResult> moved = new ArrayList<>();
            List<Integer> sizeBefore = new ArrayList<>();
            // Registered before the chat, so it sees the chat as it was before the chat hears the move.
            m.addListener(e -> {
                if (e.type() == GameEvent.Type.MOVED) {
                    moved.add(e.move());
                    sizeBefore.add(chat.lines().size());
                }
            });
            chat.bind(m);
            int guard = 0;
            while (!m.isGameOver() && ++guard < 50_000 && chat.lines().size() < PieceChatPanel.MAX_LINES - 4) {
                int before = moved.size();
                step(m);
                for (int i = before; i < moved.size(); i++) {
                    MoveResult r = moved.get(i);
                    String owner = m.playerOf(r.piece().color()).name();
                    List<PieceChatPanel.Line> said = chat.lines().subList(Math.min(sizeBefore.get(i),
                            chat.lines().size()), chat.lines().size());
                    if (r.kind() == MoveResult.Kind.EXIT_CASTLE) {
                        exits++;
                        assertTrue(said.stream().anyMatch(l -> l.speaker().equals(owner)),
                                "the piece that left its castle says so");
                    }
                    for (MoveResult.Capture c : r.captures()) {
                        captures++;
                        String victim = m.playerOf(c.piece().color()).name();
                        assertTrue(said.stream().anyMatch(l -> l.speaker().equals(owner) && l.text().contains(victim)),
                                "the capturer names the captured player");
                        assertTrue(said.stream().anyMatch(l -> l.speaker().equals(victim)),
                                "the captured piece answers");
                    }
                    if (r.kind() == MoveResult.Kind.STEPS && r.captures().isEmpty() && r.landedOn() != null
                            && !r.pieceFinished()) {
                        SquareType type = r.landedOn().type();
                        if (type == SquareType.QUESTION) {
                            questions++;
                            assertTrue(said.stream().anyMatch(l -> l.speaker().equals(owner)
                                    && (l.text().contains("question") || l.text().contains("Quiz"))));
                        } else if (type == SquareType.SURPRISE) {
                            surprises++;
                            assertTrue(said.stream().anyMatch(l -> l.speaker().equals(owner)
                                    && (l.text().contains("surprise") || l.text().contains("gift"))));
                        }
                    }
                }
            }
        }
        assertTrue(exits > 0 && captures > 0 && questions > 0 && surprises > 0, "every kind was reached: exits "
                + exits + ", captures " + captures + ", questions " + questions + ", surprises " + surprises);
    }

    private static void step(GameModel m) {
        if (m.phase() == TurnPhase.RESOLVING) {
            if (m.pendingEffect().square().type() == SquareType.QUESTION) {
                m.applyAnswer(m.judgeAnswer(0));
            } else {
                SurprisePrompt prompt = m.pendingSurprise();
                m.applySurprise(prompt.needsChoice()
                        ? m.resolveSurprise(prompt, prompt.targets().get(0)) : prompt.resolve());
            }
        } else if (m.legalMoves().isEmpty()) {
            m.roll();
        } else {
            m.move(m.legalMoves().keySet().iterator().next());
        }
    }

    @Test
    @DisplayName("Lines about a roll wait for the die, and lines about a move for its animation (measured)")
    void moveLinesWaitForTheAnimation() throws Exception {
        Animations.instant = false;
        PieceChatPanel chat = new PieceChatPanel(new Random(1));
        // A game whose first roll is a 6, so the first move brings a piece out of its castle.
        GameModel m = null;
        for (long seed = 0; seed < 500 && m == null; seed++) {
            GameModel probe = new GameModel(players(Difficulty.EASY, 2), new Random(seed));
            if (probe.roll().regular() == 6) {
                m = new GameModel(players(Difficulty.EASY, 2), new Random(seed));
            }
        }
        GameModel game = m;
        onEdt(() -> chat.bind(game));
        int before = chat.lines().size();

        // The roll: "Yes, a six!" waits for the die to stop tumbling.
        onEdt(game::roll);
        assertEquals(before, chat.lines().size(), "nothing is said while the die is still tumbling");
        long rollWait = waitForLine(chat, before);
        assertTrue(rollWait >= DiceComponent.ROLL_MILLIS - TIMER_SLACK_MS,
                "the roll line came " + rollWait + " ms after the roll, before the die stopped ("
                        + DiceComponent.ROLL_MILLIS + " ms)");

        // The move: a castle exit is animated for 500 ms before the piece speaks.
        int afterRoll = chat.lines().size();
        Piece piece = game.legalMoves().keySet().iterator().next();
        onEdt(() -> game.move(piece));
        assertEquals(afterRoll, chat.lines().size(), "nothing is said while the piece is still moving");
        long moveWait = waitForLine(chat, afterRoll);
        assertTrue(moveWait >= 500 - TIMER_SLACK_MS,
                "the move line came " + moveWait + " ms after the move, before the 500 ms castle exit ended");
        assertEquals(afterRoll + 1, chat.lines().size(), "the piece speaks once it has landed");
        assertEquals(game.players().get(0).name(), chat.lines().get(afterRoll).speaker());
    }

    /** A Swing timer may fire a little early on a coarse system clock; a line said at once would come at 0 ms. */
    private static final long TIMER_SLACK_MS = 60;

    /** @return the milliseconds until the chat has more than {@code count} lines (fails after 3 s) */
    private static long waitForLine(PieceChatPanel chat, int count) throws InterruptedException {
        long start = System.nanoTime();
        long deadline = start + 3_000_000_000L;
        while (chat.lines().size() == count && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertTrue(chat.lines().size() > count, "no line within 3 s");
        return (System.nanoTime() - start) / 1_000_000;
    }

    @Test
    @DisplayName("A full chat paints in a narrow panel, wrapping long lines inside the bubble")
    void paintsAndWraps() throws Exception {
        Animations.instant = true;
        PieceChatPanel chat = new PieceChatPanel(new Random(2));
        GameModel m = new GameModel(players(Difficulty.HARD, 4), new Random(2));
        chat.bind(m);
        playToTheEnd(m);
        chat.setSize(300, 260);
        BufferedImage image = new BufferedImage(300, 260, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        chat.paint(g);
        g.dispose();
        boolean drawn = false;
        for (int x = 0; x < 300 && !drawn; x += 3) {
            for (int y = 0; y < 260 && !drawn; y += 3) {
                drawn = (image.getRGB(x, y) >>> 24) != 0;
            }
        }
        assertTrue(drawn, "the bubbles are drawn");

        java.awt.FontMetrics fm = g.getFontMetrics(View.components.Theme.font(java.awt.Font.PLAIN, 13f));
        List<String> rows = PieceChatPanel.wrap("Three sixes in a row? That one doesn't count...", fm, 120);
        assertTrue(rows.size() > 1, "a long line is wrapped");
        for (String row : rows) {
            assertTrue(fm.stringWidth(row) <= 120 || !row.contains(" "), "each row fits: " + row);
        }
        assertEquals("Three sixes in a row? That one doesn't count...", String.join(" ", rows));
        assertTrue(BoardComponent.moveMillis(6) > 0);
    }

    private static void onEdt(Runnable body) throws Exception {
        Throwable[] failure = new Throwable[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    body.run();
                } catch (Throwable t) {
                    failure[0] = t;
                }
            });
        } catch (InvocationTargetException e) {
            throw new AssertionError(e.getCause());
        }
        if (failure[0] instanceof Error e) {
            throw e;
        }
        if (failure[0] instanceof RuntimeException e) {
            throw e;
        }
    }
}
