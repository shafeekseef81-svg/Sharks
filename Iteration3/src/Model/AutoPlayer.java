package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Bonus B19: plays a game by itself, one legal decision at a time, through the same public commands a person
 * uses. It knows no rules: it only chooses among what the game offers. Used by the Sharks Lab and the rule soak
 * test. Owner: Mohamed Zereny.
 *
 * <p>The same seed for the game and for the player gives the same match again, so a failure can be replayed.
 */
public final class AutoPlayer {

    /** How one colour plays. */
    public record Style(double rightAnswerChance, PieceChoice pieces) {

        /** Picks a random piece and answers at random: one of four answers is right. */
        public static final Style GUESSING = new Style(0.25, null);
    }

    /** Chooses which piece to move; {@code movable} is never empty. */
    @FunctionalInterface
    public interface PieceChoice {
        Piece pick(GameModel game, List<Piece> movable);
    }

    /**
     * What one decision did. Every part that does not apply is {@code null}.
     *
     * @param roll   the dice, if the decision was a roll
     * @param move   the movement, if a piece or a card moved one
     * @param answer the judged answer, if the decision answered a question
     */
    public record Turn(DiceRoll roll, MoveResult move, QuestionResult answer) {
    }

    /** The commands of a game, so that a recorded match and a plain one are played the same way. */
    private interface Table {
        GameModel game();

        DiceRoll roll();

        MoveResult move(Piece piece);

        MoveResult answer(QuestionResult answer);

        MoveResult surprise(SurpriseResult surprise);
    }

    private final Random random;
    private final java.util.function.Function<PlayerColor, Style> styles;

    /** Every colour guesses. */
    public AutoPlayer(Random random) {
        this(random, color -> Style.GUESSING);
    }

    public AutoPlayer(Random random, java.util.function.Function<PlayerColor, Style> styles) {
        this.random = Objects.requireNonNull(random, "random");
        this.styles = Objects.requireNonNull(styles, "styles");
    }

    /**
     * Makes the next decision of the game.
     *
     * @throws IllegalStateException if the game is over
     */
    public Turn play(GameModel game) {
        return play(new Table() {
            @Override
            public GameModel game() {
                return game;
            }

            @Override
            public DiceRoll roll() {
                return game.roll();
            }

            @Override
            public MoveResult move(Piece piece) {
                return game.move(piece);
            }

            @Override
            public MoveResult answer(QuestionResult answer) {
                return game.applyAnswer(answer);
            }

            @Override
            public MoveResult surprise(SurpriseResult surprise) {
                return game.applySurprise(surprise);
            }
        });
    }

    /** Makes the next decision of a recorded match, so that it can be replayed later. */
    public Turn play(MatchRecorder recorder) {
        return play(new Table() {
            @Override
            public GameModel game() {
                return recorder.model();
            }

            @Override
            public DiceRoll roll() {
                return recorder.roll();
            }

            @Override
            public MoveResult move(Piece piece) {
                return recorder.move(piece);
            }

            @Override
            public MoveResult answer(QuestionResult answer) {
                return recorder.applyAnswer(answer);
            }

            @Override
            public MoveResult surprise(SurpriseResult surprise) {
                return recorder.applySurprise(surprise);
            }
        });
    }

    private Turn play(Table table) {
        GameModel game = table.game();
        if (game.isGameOver()) {
            throw new IllegalStateException("The game is over");
        }
        Style style = styles.apply(game.currentPlayer().color());
        if (game.phase() == TurnPhase.RESOLVING) {
            if (game.pendingEffect().type() == SquareType.QUESTION) {
                QuestionResult answer = game.judgeAnswer(chooseAnswer(game.pendingQuestion(), style));
                return new Turn(null, table.answer(answer), answer);
            }
            SurprisePrompt prompt = game.pendingSurprise();
            SurpriseResult result = prompt.needsChoice()
                    ? game.resolveSurprise(prompt, prompt.targets().get(random.nextInt(prompt.targets().size())))
                    : prompt.resolve();
            return new Turn(null, table.surprise(result), null);
        }
        if (game.legalMoves().isEmpty()) {
            return new Turn(table.roll(), null, null);
        }
        List<Piece> movable = new ArrayList<>(game.legalMoves().keySet());
        movable.sort(Comparator.comparingInt(Piece::index));       // a fixed order: the same seed, the same match
        Piece piece = style.pieces() == null ? movable.get(random.nextInt(movable.size()))
                : style.pieces().pick(game, movable);
        return new Turn(null, table.move(piece), null);
    }

    /** The right answer with the style's chance; otherwise one of the other choices, including no answer. */
    private int chooseAnswer(Question question, Style style) {
        if (random.nextDouble() < style.rightAnswerChance()) {
            return question.correctIndex();
        }
        List<Integer> wrong = new ArrayList<>(List.of(QuestionResult.NO_ANSWER, 0, 1, 2, 3));
        wrong.remove(Integer.valueOf(question.correctIndex()));
        return wrong.get(random.nextInt(wrong.size()));
    }
}
