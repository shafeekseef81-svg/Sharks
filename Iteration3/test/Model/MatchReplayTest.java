package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.TreeMap;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B17: a recorded match is rebuilt exactly. Games are played automatically with seeded choices, and the
 * full state of the replay is compared with the original after every step. Owner: Mohamed Zereny.
 */
class MatchReplayTest {

    private static final int STEP_LIMIT = 20_000;

    /** An original game: its record, its state after every step and what its own events said happened. */
    private record Played(MatchRecord record, List<String> states, List<String> moments, Map<String, Integer> seen) {
    }

    private static GameSettings settings(Difficulty level, int players) {
        List<GameSettings.PlayerSetup> setups = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            setups.add(new GameSettings.PlayerSetup("P" + (i + 1), PlayerColor.values()[i]));
        }
        return new GameSettings(level, setups);
    }

    private static Played play(Difficulty level, int players, long seed) {
        return play(level, players, seed, QuestionBank.ofCourseQuestions());
    }

    private static Played play(Difficulty level, int players, long seed, QuestionBank bank) {
        MatchRecorder recorder = new MatchRecorder(settings(level, players), seed, bank);
        GameModel game = recorder.model();
        Random choices = new Random(seed * 31 + 7);
        List<String> states = new ArrayList<>();
        List<String> moments = new ArrayList<>();
        Map<String, Integer> seen = new TreeMap<>();
        int[] step = {0};
        game.addListener(e -> {
            if (e.type() == GameEvent.Type.MOVED) {
                for (int i = 0; i < e.move().captures().size(); i++) {
                    moments.add(step[0] + " CAPTURE " + e.player().color());
                }
                if (e.move().pieceFinished()) {
                    moments.add(step[0] + " PIECE_FINISHED " + e.player().color());
                }
            } else if (e.type() == GameEvent.Type.PLAYER_FINISHED) {
                moments.add(step[0] + " PLAYER_FINISHED " + e.player().color());
            } else if (e.type() == GameEvent.Type.GAME_OVER) {
                moments.add(step[0] + " GAME_OVER " + game.ranking().get(0).color());
            } else if (e.type() == GameEvent.Type.TURN_SKIPPED) {
                seen.merge("skipped turn", 1, Integer::sum);
            }
        });
        states.add(state(game));
        while (!game.isGameOver()) {
            assertTrue(++step[0] <= STEP_LIMIT, "endless game: " + level + " " + players + " seed " + seed);
            PlayerColor active = game.currentPlayer().color();
            if (game.phase() == TurnPhase.RESOLVING && game.pendingEffect().type() == SquareType.QUESTION) {
                int correct = game.pendingQuestion().correctIndex();
                int option = choices.nextInt(3) == 0 ? correct : choices.nextInt(5) - 1;
                if (option == QuestionResult.NO_ANSWER) {
                    seen.merge("no answer", 1, Integer::sum);
                }
                moments.add(step[0] + (option == correct ? " ANSWER_RIGHT " : " ANSWER_WRONG ") + active);
                recorder.applyAnswer(game.judgeAnswer(option));
            } else if (game.phase() == TurnPhase.RESOLVING) {
                SurprisePrompt prompt = game.pendingSurprise();
                seen.merge(prompt.needsChoice() ? "surprise with target" : "surprise without target", 1, Integer::sum);
                moments.add(step[0] + " SURPRISE " + active);
                recorder.applySurprise(prompt.needsChoice()
                        ? game.resolveSurprise(prompt, prompt.targets().get(choices.nextInt(prompt.targets().size())))
                        : prompt.resolve());
            } else if (!game.legalMoves().isEmpty()) {
                List<Piece> movable = new ArrayList<>(game.legalMoves().keySet());
                recorder.move(movable.get(choices.nextInt(movable.size())));
            } else {
                DiceRoll roll = recorder.roll();
                if (roll.cancelled()) {
                    seen.merge("cancelled third 6", 1, Integer::sum);
                }
                if (roll.surpriseRoll()) {
                    seen.merge("extra roll", 1, Integer::sum);
                }
            }
            states.add(state(game));
        }
        Collections.sort(moments);
        return new Played(recorder.record(), states, moments, seen);
    }

    /** The full state of a game as text; fails on an impossible piece or a repeated rank. */
    private static String state(GameModel game) {
        StringBuilder s = new StringBuilder();
        List<Integer> ranks = new ArrayList<>();
        for (Player player : game.players()) {
            s.append(player.color()).append(' ').append(player.name()).append(" rank ").append(player.rank())
                    .append(" at");
            for (Piece piece : player.pieces()) {
                assertTrue(piece.progress() >= Piece.IN_CASTLE && piece.progress() <= game.board().finishIndex(),
                        "piece out of range: " + piece + " " + piece.progress());
                s.append(' ').append(piece.progress());
            }
            s.append("; ");
            if (player.rank() > 0) {
                assertFalse(ranks.contains(player.rank()), "duplicate rank " + player.rank());
                ranks.add(player.rank());
            }
        }
        s.append("phase ").append(game.phase()).append(", current ").append(game.currentPlayer().color())
                .append(", ranking ").append(game.ranking().stream().map(Player::color).toList())
                .append(", over ").append(game.isGameOver()).append(", roll ").append(game.lastRoll())
                .append(", bonus ").append(game.hasBonusRoll()).append(", moves ");
        game.legalMoves().forEach((piece, move) ->
                s.append(piece).append("->").append(move.targetProgress()).append(' '));
        EffectQueue.Activation waiting = game.pendingEffect();
        if (waiting != null) {
            s.append(", pending ").append(waiting.type()).append(' ').append(waiting.piece()).append(' ')
                    .append(waiting.square().cell()).append(' ');
            if (waiting.type() == SquareType.QUESTION) {
                s.append(game.pendingQuestion());
            } else {
                SurprisePrompt prompt = game.pendingSurprise();
                s.append(prompt.outcome()).append(' ').append(prompt.regularRoll()).append(' ')
                        .append(prompt.targets());
            }
        }
        return s.toString();
    }

    private static String board(GameModel game) {
        return game.board().squares().stream()
                .map(q -> q.cell() + " " + q.type() + " " + q.questionLevel()).sorted().toList().toString();
    }

    private static void assertSameEveryStep(Played original, MatchReplayer replay) {
        assertEquals(original.record().decisions().size(), replay.stepCount());
        assertEquals(original.states().get(0), state(replay.model()));
        for (int n = 1; n <= replay.stepCount(); n++) {
            assertTrue(replay.next());
            assertEquals(original.states().get(n), state(replay.model()), "after step " + n);
        }
        assertFalse(replay.next(), "there is no step after the last");
    }

    private static List<String> moments(MatchReplayer replay) {
        return replay.keyMoments().stream().map(m -> m.step() + " " + m.type() + " " + m.player()).sorted().toList();
    }

    @Test
    @DisplayName("B17: Easy, Medium and Hard with 2-4 players replay identically, step by step, with key moments")
    void replaysEveryStep() {
        Map<String, Integer> seen = new TreeMap<>();
        for (Difficulty level : Difficulty.values()) {
            for (int players = 2; players <= 4; players++) {
                for (long seed = 1; seed <= 3; seed++) {
                    Played original = play(level, players, seed);
                    MatchReplayer replay = new MatchReplayer(original.record());
                    assertEquals(board(new GameModel(original.record().settings(), new Random(seed))),
                            board(replay.model()), "same board");
                    assertSameEveryStep(original, replay);
                    assertEquals(original.moments(), moments(replay), level + " " + players + " seed " + seed);
                    original.seen().forEach((k, v) -> seen.merge(k, v, Integer::sum));
                }
            }
        }
        for (String case_ : List.of("no answer", "surprise with target", "surprise without target",
                "cancelled third 6", "skipped turn", "extra roll")) {
            assertTrue(seen.getOrDefault(case_, 0) > 0, "never happened: " + case_ + " " + seen);
        }
        System.out.println("B17 exercised " + seen);
    }

    @Test
    @DisplayName("B17: seek(n) equals n steps, forwards, backwards, repeated and at both ends")
    void seeking() {
        Played original = play(Difficulty.HARD, 3, 5);
        MatchReplayer replay = new MatchReplayer(original.record());
        int last = replay.stepCount();
        for (int n : new int[] {0, last, last / 2, last / 2, 3, last - 1, 0, 0, 7, last}) {
            replay.seek(n);
            assertEquals(n, replay.position());
            assertEquals(original.states().get(n), state(replay.model()), "seek " + n);
        }
        assertTrue(replay.previous());
        assertEquals(original.states().get(last - 1), state(replay.model()));
        replay.seek(0);
        assertFalse(replay.previous());
        assertThrows(IllegalArgumentException.class, () -> replay.seek(-1));
        assertThrows(IllegalArgumentException.class, () -> replay.seek(last + 1));
    }

    @Test
    @DisplayName("B17: editing the question source afterwards does not change the replay")
    void questionBankIsASnapshot() {
        List<Question> source = new ArrayList<>(CourseQuestions.all());
        Played original = play(Difficulty.MEDIUM, 2, 4, new QuestionBank(source));
        assertTrue(original.states().stream().anyMatch(s -> s.contains("pending QUESTION")));
        Collections.reverse(source);
        source.replaceAll(q -> new Question(q.id(), q.level(), "edited " + q.text(), q.answers(),
                (q.correctIndex() + 1) % 4));
        source.remove(0);
        assertSameEveryStep(original, new MatchReplayer(original.record()));
    }

    @Test
    @DisplayName("B17: a rejected command is not recorded, and an unfinished match replays to where it stopped")
    void rejectedCommandsAndUnfinishedMatches() {
        MatchRecorder recorder = new MatchRecorder(settings(Difficulty.EASY, 2), 9, QuestionBank.ofCourseQuestions());
        Piece piece = recorder.model().players().get(0).pieces().get(0);
        assertThrows(RuntimeException.class, () -> recorder.move(piece));
        assertThrows(RuntimeException.class, () -> recorder.applyAnswer(null));
        assertThrows(RuntimeException.class, () -> recorder.applySurprise(null));
        assertTrue(recorder.record().decisions().isEmpty());
        recorder.roll();
        MatchRecord soFar = recorder.record();
        String reached = state(recorder.model());
        if (recorder.model().legalMoves().isEmpty()) {
            recorder.roll();
        } else {
            recorder.move(recorder.model().legalMoves().keySet().iterator().next());
        }
        assertEquals(1, soFar.decisions().size(), "an earlier record does not grow");
        MatchReplayer replay = new MatchReplayer(soFar);
        replay.seek(1);
        assertEquals(reached, state(replay.model()));
    }

    @Test
    @DisplayName("B17: a tampered record fails at the right step, with the reason")
    void tamperedRecords() {
        MatchRecord record = play(Difficulty.MEDIUM, 3, 2).record();
        int move = first(record, MatchRecord.Move.class);
        int answer = first(record, MatchRecord.Answer.class);
        int surprise = first(record, MatchRecord.Surprise.class);
        assertFailsAt(record, move, new MatchRecord.Move(new MatchRecord.PieceRef(PlayerColor.values()[0], 7)));
        assertFailsAt(record, move, new MatchRecord.Move(new MatchRecord.PieceRef(PlayerColor.values()[3], 0)));
        assertFailsAt(record, move, new MatchRecord.Answer(0));
        assertFailsAt(record, move, new MatchRecord.Roll(DiceRoll.regularOnly(3)));
        assertFailsAt(record, answer, new MatchRecord.Answer(4));
        // The first piece of the active player is never a legal target.
        GameModel at = at(record, surprise);
        assertFailsAt(record, surprise,
                new MatchRecord.Surprise(new MatchRecord.PieceRef(at.currentPlayer().color(), 0)));
        List<MatchRecord.Decision> extra = new ArrayList<>(record.decisions());
        extra.add(new MatchRecord.Roll(DiceRoll.regularOnly(1)));
        assertFails(record, extra, extra.size());
        // B17: a roll whose dice differ from the recorded ones must not pass silently.
        int roll = first(record, MatchRecord.Roll.class);
        DiceRoll real = ((MatchRecord.Roll) record.decisions().get(roll)).dice();
        int other = real.regular() % 6 + 1;
        assertFailsAt(record, roll, new MatchRecord.Roll(new DiceRoll(other, real.specialType(), real.special(),
                real.hasSpecial() ? other * (real.special() - 1) : other, real.surpriseRoll(), real.cancelled())));
    }

    private static int first(MatchRecord record, Class<?> type) {
        for (int i = 0; i < record.decisions().size(); i++) {
            if (type.isInstance(record.decisions().get(i))) {
                return i;
            }
        }
        throw new AssertionError("no " + type.getSimpleName() + " in the match");
    }

    private static GameModel at(MatchRecord record, int step) {
        MatchReplayer replay = new MatchReplayer(record);
        replay.seek(step);
        return replay.model();
    }

    private static void assertFailsAt(MatchRecord record, int index, MatchRecord.Decision wrong) {
        List<MatchRecord.Decision> decisions = new ArrayList<>(record.decisions());
        decisions.set(index, wrong);
        assertFails(record, decisions, index + 1);
    }

    private static void assertFails(MatchRecord record, List<MatchRecord.Decision> decisions, int step) {
        MatchRecord tampered = new MatchRecord(record.settings(), record.seed(), record.bank(), decisions);
        IllegalStateException e = assertThrows(IllegalStateException.class, () -> new MatchReplayer(tampered));
        assertTrue(e.getMessage().startsWith("Replay step " + step + " of " + decisions.size() + " ("),
                e.getMessage());
    }

    @Test
    @DisplayName("B17: every step is described; an answer step carries the question and both answers")
    void stepDetails() {
        Played original = play(Difficulty.MEDIUM, 2, 4);
        MatchReplayer replay = new MatchReplayer(original.record());
        assertEquals("Start of the match", replay.step(0).description());
        int answers = 0;
        for (int n = 1; n <= replay.stepCount(); n++) {
            MatchReplayer.Step step = replay.step(n);
            assertFalse(step.description().isBlank());
            if (original.record().decisions().get(n - 1) instanceof MatchRecord.Roll roll) {
                assertEquals(roll.dice(), step.dice());
            } else {
                assertEquals(replay.step(n - 1).dice(), step.dice(), "the roll stays shown after the turn ends");
            }
            if (original.record().decisions().get(n - 1) instanceof MatchRecord.Answer answer) {
                assertEquals(answer.option(), step.answer().chosenIndex());
                assertTrue(original.states().get(n - 1).contains(step.answer().question().toString()));
                answers++;
            } else {
                assertEquals(null, step.answer());
            }
        }
        assertTrue(answers > 0);
    }

    @Test
    @DisplayName("B17: how long rebuilding the longest Medium and Hard games takes")
    void rebuildTime() {
        for (Difficulty level : new Difficulty[] {Difficulty.MEDIUM, Difficulty.HARD}) {
            MatchRecord longest = null;
            for (long seed = 1; seed <= 8; seed++) {
                MatchRecord record = play(level, 4, seed).record();
                if (longest == null || record.decisions().size() > longest.decisions().size()) {
                    longest = record;
                }
            }
            MatchReplayer replay = new MatchReplayer(longest);
            double worstMillis = 0;
            double totalMillis = 0;
            for (int i = 0; i < 20; i++) {
                replay.seek(0);
                long start = System.nanoTime();
                replay.seek(replay.stepCount());
                double millis = (System.nanoTime() - start) / 1e6;
                worstMillis = Math.max(worstMillis, millis);
                totalMillis += millis;
            }
            System.out.printf("B17 rebuild %s, %d steps: average %.1f ms, worst %.1f ms of 20%n", level,
                    replay.stepCount(), totalMillis / 20, worstMillis);
            assertTrue(totalMillis / 20 < 1000, "a rebuild must stay quick enough for a timeline");
        }
    }
}
