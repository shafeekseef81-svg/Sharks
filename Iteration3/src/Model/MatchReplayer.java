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

    private final MatchRecord record;
    private final List<KeyMoment> keyMoments;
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

    /** Applies decision {@code index}, then draws the next card at the same point as the live game does. */
    private Object apply(GameModel game, int index) {
        MatchRecord.Decision decision = record.decisions().get(index);
        try {
            Object outcome = null;
            if (decision instanceof MatchRecord.Roll) {
                game.roll();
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
            if (game.phase() == TurnPhase.RESOLVING) {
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
        }
        return List.copyOf(moments);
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
