package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Bonus B17: rebuilds a {@link MatchRecord} through a fresh {@link GameModel}, so every rule is the game's own.
 * Step {@code n} is the state after the first {@code n} decisions. Going back builds a new model from the seed,
 * so callers must read {@link #model()} again after moving.
 *
 * <p>The constructor plays the whole record once. A record that cannot be played fails there, naming the step;
 * the same pass collects the key moments. It only uses the model, so it writes nothing: no history, database or
 * chat.
 *
 * <p>Owner: Mohamed Zereny.
 */
public final class MatchReplayer {

    /**
     * Something worth jumping to.
     *
     * @param step   the step that shows it, for {@link #seek(int)}
     * @param type   what happened
     * @param player who it happened for
     * @param label  a short English description
     */
    public record KeyMoment(int step, Type type, PlayerColor player, String label) {
        public enum Type {
            CAPTURE, PIECE_FINISHED, PLAYER_FINISHED, SURPRISE, ANSWER_RIGHT, ANSWER_WRONG, GAME_OVER
        }
    }

    /**
     * What one step did.
     *
     * @param description one short English line
     * @param player      who made the decision, or {@code null} at the start
     * @param answer      the question, the chosen and the correct answer if the step answered one, else {@code null}
     * @param move        the movement, or {@code null}; its pieces belong to another copy of the game, so match them
     *                    by colour and index
     * @param dice        the latest roll up to this step, also after its turn ended; {@code null} before the first
     */
    public record Step(String description, PlayerColor player, QuestionResult answer, MoveResult move,
                       DiceRoll dice) {
    }

    private final MatchRecord record;
    private final List<KeyMoment> keyMoments;
    private final List<Step> steps = new ArrayList<>();
    private GameModel model;
    private int position;

    /**
     * @throws IllegalStateException if a decision of the record is impossible
     */
    public MatchReplayer(MatchRecord record) {
        this.record = Objects.requireNonNull(record, "record");
        this.keyMoments = validateAndCollect();
        rebuild();
    }

    /** @return the number of decisions; valid steps are 0 to this number */
    public int stepCount() {
        return record.decisions().size();
    }

    /** @return the number of decisions applied to {@link #model()} */
    public int position() {
        return position;
    }

    /** @return the game as it was at {@link #position()}; only for reading */
    public GameModel model() {
        return model;
    }

    /** @return what step {@code number} did; 0 is the start of the match */
    public Step step(int number) {
        return steps.get(number);
    }

    /** @return the key moments of the whole match, in order */
    public List<KeyMoment> keyMoments() {
        return keyMoments;
    }

    /** Applies the next decision. @return {@code false} at the end */
    public boolean next() {
        if (position == stepCount()) {
            return false;
        }
        apply(model, position);
        position++;
        return true;
    }

    /** Goes one step back. @return {@code false} at the start */
    public boolean previous() {
        if (position == 0) {
            return false;
        }
        seek(position - 1);
        return true;
    }

    /** Shows the state after {@code step} decisions. */
    public void seek(int step) {
        if (step < 0 || step > stepCount()) {
            throw new IllegalArgumentException("A step is 0.." + stepCount() + ", not " + step);
        }
        if (step < position) {
            rebuild();
        }
        while (position < step) {
            next();
        }
    }

    private void rebuild() {
        model = newModel();
        position = 0;
    }

    private GameModel newModel() {
        return new GameModel(record.settings(), new Random(record.seed()), record.bank());
    }

    /**
     * B20: a copy of the game as it was after {@code step} decisions, whose future is not the recorded one: from
     * here on its dice and surprises come from {@code futureSeed}; a surprise that was waiting but not yet
     * decided is not drawn here, so its recorded outcome is not carried over. The question decks keep the order
     * they were already shuffled into, so a fork may ask the same questions as the match did. That does not matter
     * to a forecast, whose players answer by chance without reading them; it would matter to anything that shows
     * the questions. Safe to call from several threads at once.
     */
    GameModel fork(int step, long futureSeed) {
        Random random = new Random(record.seed());
        GameModel game = new GameModel(record.settings(), random, record.bank());
        for (int i = 0; i < step; i++) {
            apply(game, i, i < step - 1);
        }
        random.setSeed(futureSeed);
        return game;
    }

    /** Applies decision {@code index}, then draws the next card at the same point as the live game does. */
    private Object apply(GameModel game, int index) {
        return apply(game, index, true);
    }

    private Object apply(GameModel game, int index, boolean drawNext) {
        MatchRecord.Decision decision = record.decisions().get(index);
        try {
            Object outcome = null;
            if (decision instanceof MatchRecord.Roll roll) {
                DiceRoll rolled = game.roll();
                if (!rolled.equals(roll.dice())) {
                    throw new IllegalStateException("the dice show " + rolled + ", the record has " + roll.dice());
                }
                outcome = rolled;
            } else if (decision instanceof MatchRecord.Move move) {
                game.move(piece(game, move.piece()));
            } else if (decision instanceof MatchRecord.Answer answer) {
                QuestionResult result = game.judgeAnswer(answer.option());
                game.applyAnswer(result);
                outcome = result;
            } else {
                MatchRecord.PieceRef target = ((MatchRecord.Surprise) decision).target();
                SurprisePrompt prompt = game.pendingSurprise();
                SurpriseResult result = target == null ? prompt.resolve()
                        : game.resolveSurprise(prompt, piece(game, target));
                game.applySurprise(result);
                outcome = result;
            }
            if (drawNext && game.phase() == TurnPhase.RESOLVING) {
                if (game.pendingEffect().type() == SquareType.QUESTION) {
                    game.pendingQuestion();
                } else {
                    game.pendingSurprise();
                }
            }
            return outcome;
        } catch (RuntimeException e) {
            throw new IllegalStateException("Replay step " + (index + 1) + " of " + stepCount() + " (" + decision
                    + ") is impossible: " + e.getMessage(), e);
        }
    }

    private static Piece piece(GameModel game, MatchRecord.PieceRef ref) {
        Player player = game.playerOf(ref.color());
        if (player == null || ref.index() < 0 || ref.index() >= player.pieces().size()) {
            throw new IllegalArgumentException("No piece " + ref + " is in this match");
        }
        return player.pieces().get(ref.index());
    }

    // ------------------------------------------------------------------ key moments

    private List<KeyMoment> validateAndCollect() {
        List<KeyMoment> moments = new ArrayList<>();
        GameModel game = newModel();
        List<GameEvent> events = new ArrayList<>();
        game.addListener(events::add);
        steps.add(new Step("Start of the match", null, null, null, null));
        for (int i = 0; i < stepCount(); i++) {
            int step = i + 1;
            events.clear();
            PlayerColor active = game.currentPlayer().color();
            Object outcome = apply(game, i);
            if (outcome instanceof QuestionResult answer) {
                String what = answer.chosenIndex() == QuestionResult.NO_ANSWER ? " did not answer"
                        : answer.correct() ? " answered correctly" : " answered wrong";
                moments.add(new KeyMoment(step, answer.correct() ? KeyMoment.Type.ANSWER_RIGHT
                        : KeyMoment.Type.ANSWER_WRONG, active, game.playerOf(active).name() + what));
            } else if (outcome instanceof SurpriseResult surprise) {
                moments.add(new KeyMoment(step, KeyMoment.Type.SURPRISE, active,
                        game.playerOf(active).name() + ": " + surprise.outcome().title()));
            }
            for (GameEvent event : events) {
                addMoments(moments, step, game, event);
            }
            DiceRoll dice = outcome instanceof DiceRoll rolled ? rolled : steps.get(step - 1).dice();
            steps.add(describe(game, active, outcome, events, dice));
        }
        return List.copyOf(moments);
    }

    private static Step describe(GameModel game, PlayerColor active, Object outcome, List<GameEvent> events,
                                 DiceRoll dice) {
        String name = game.playerOf(active).name();
        MoveResult move = null;
        StringBuilder after = new StringBuilder();
        for (GameEvent event : events) {
            if (event.type() == GameEvent.Type.MOVED) {
                move = event.move();
            } else if (event.type() == GameEvent.Type.TURN_PASSED || event.type() == GameEvent.Type.TURN_SKIPPED) {
                after.append(' ').append(event.message());
            }
        }
        String text;
        QuestionResult answer = null;
        if (outcome instanceof DiceRoll roll) {
            text = name + " rolled " + roll.regular() + (roll.hasSpecial()
                    ? " with " + roll.specialType().label() + " " + roll.special() + ": " + roll.movement() + " steps."
                    : ".");
        } else if (outcome instanceof QuestionResult result) {
            answer = result;
            text = name + (result.chosenIndex() == QuestionResult.NO_ANSWER ? " did not answer"
                    : result.correct() ? " answered correctly" : " answered wrong") + " ("
                    + (result.steps() > 0 ? "+" : "") + result.steps() + " steps).";
        } else if (outcome instanceof SurpriseResult surprise) {
            text = name + "'s surprise: " + surprise.outcome().title() + ".";
        } else {
            text = name + " moved " + (move == null ? "a piece" : "piece " + (move.piece().index() + 1));
            if (move != null && move.kind() == MoveResult.Kind.STEPS) {
                int squares = move.toProgress() - move.fromProgress();
                text += " by " + squares + (squares == 1 ? " square" : " squares");
                if (dice != null && dice.hasSpecial() && squares == dice.regular() && squares != dice.movement()) {
                    text += " (home path: Regular die only)";
                }
            }
            text += ".";
        }
        if (move != null) {
            for (MoveResult.Capture capture : move.captures()) {
                text += " Captured " + game.playerOf(capture.piece().color()).name() + "'s piece "
                        + (capture.piece().index() + 1) + ", which returns to its castle.";
            }
        }
        if (move != null && move.pieceFinished()) {
            text += " A piece is home.";
        }
        return new Step(text + after, active, answer, move, dice);
    }

    private static void addMoments(List<KeyMoment> moments, int step, GameModel game, GameEvent event) {
        Player player = event.player();
        if (event.type() == GameEvent.Type.MOVED) {
            for (MoveResult.Capture capture : event.move().captures()) {
                moments.add(new KeyMoment(step, KeyMoment.Type.CAPTURE, player.color(), player.name()
                        + " captured " + game.playerOf(capture.piece().color()).name() + "'s piece"));
            }
            if (event.move().pieceFinished()) {
                moments.add(new KeyMoment(step, KeyMoment.Type.PIECE_FINISHED, player.color(),
                        player.name() + " brought a piece home"));
            }
        } else if (event.type() == GameEvent.Type.PLAYER_FINISHED) {
            moments.add(new KeyMoment(step, KeyMoment.Type.PLAYER_FINISHED, player.color(),
                    player.name() + " finished in place " + player.rank()));
        } else if (event.type() == GameEvent.Type.GAME_OVER) {
            Player winner = game.ranking().get(0);
            moments.add(new KeyMoment(step, KeyMoment.Type.GAME_OVER, winner.color(),
                    "Game over: " + winner.name() + " wins"));
        }
    }
}
