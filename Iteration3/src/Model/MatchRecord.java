package Model;

import java.util.List;
import java.util.Objects;

/**
 * Bonus B17, Match Replay: everything needed to rebuild a match through {@link GameModel} - the settings, the
 * seed of its {@link java.util.Random}, the questions it was played with and the players' decisions in order.
 * Everything else (dice, board, questions dealt, surprises) follows from the seed. It holds values only, never a
 * live {@link Player} or {@link Piece}. A match may be unfinished.
 *
 * <p>Owner: Mohamed Zereny.
 *
 * @param settings  the settings of the match
 * @param seed      the seed of the game's random source
 * @param bank      the questions of that match ({@link QuestionBank} cannot change)
 * @param decisions the decisions, in the order they were made
 */
public record MatchRecord(GameSettings settings, long seed, QuestionBank bank, List<Decision> decisions) {

    public MatchRecord {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(bank, "bank");
        decisions = List.copyOf(decisions);
    }

    /** One decision of a player. */
    public sealed interface Decision { }

    /** The dice were rolled. The values are kept so that a replay which rolls differently fails. */
    public record Roll(DiceRoll dice) implements Decision {
        public Roll {
            Objects.requireNonNull(dice, "dice");
        }
    }

    /** A piece was moved. */
    public record Move(PieceRef piece) implements Decision {
        public Move {
            Objects.requireNonNull(piece, "piece");
        }
    }

    /**
     * A question was answered.
     *
     * @param option the answer's index in the stored question (not its position on the card), or
     *               {@link QuestionResult#NO_ANSWER}
     */
    public record Answer(int option) implements Decision { }

    /**
     * A surprise was resolved.
     *
     * @param target the opponent piece the player chose, or {@code null} if the surprise offered no choice
     */
    public record Surprise(PieceRef target) implements Decision { }

    /** A piece by colour and index, as {@link Piece#color()} and {@link Piece#index()}. */
    public record PieceRef(PlayerColor color, int index) {
        public PieceRef {
            Objects.requireNonNull(color, "color");
        }

        static PieceRef of(Piece piece) {
            return new PieceRef(piece.color(), piece.index());
        }
    }
}
