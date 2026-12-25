package Model;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Bonus B17: plays a match and remembers the decisions. It creates the {@link GameModel} itself, so the recorded
 * seed is always the seed the game really used. Each command runs on the model first and is recorded only if the
 * model accepted it.
 *
 * <p>Owner: Mohamed Zereny.
 */
public final class MatchRecorder {

    private final GameSettings settings;
    private final long seed;
    private final QuestionBank bank;
    private final GameModel model;
    private final List<MatchRecord.Decision> decisions = new ArrayList<>();

    public MatchRecorder(GameSettings settings, long seed, QuestionBank bank) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.seed = seed;
        this.bank = Objects.requireNonNull(bank, "bank");
        this.model = new GameModel(settings, new Random(seed), bank);
    }

    /** @return the game being recorded; read it freely, but send the four commands through this recorder */
    public GameModel model() {
        return model;
    }

    /** {@link GameModel#roll()}, recorded. */
    public DiceRoll roll() {
        DiceRoll roll = model.roll();
        decisions.add(new MatchRecord.Roll(roll));
        return roll;
    }

    /** {@link GameModel#move(Piece)}, recorded. */
    public MoveResult move(Piece piece) {
        MoveResult result = model.move(piece);
        decisions.add(new MatchRecord.Move(MatchRecord.PieceRef.of(piece)));
        return result;
    }

    /** {@link GameModel#applyAnswer(QuestionResult)}, recorded. */
    public MoveResult applyAnswer(QuestionResult answer) {
        MoveResult result = model.applyAnswer(answer);
        decisions.add(new MatchRecord.Answer(answer.chosenIndex()));
        return result;
    }

    /** {@link GameModel#applySurprise(SurpriseResult)}, recorded. */
    public MoveResult applySurprise(SurpriseResult surprise) {
        // A surprise is drawn from the seed when it is first asked for. Asking here keeps the random sequence
        // the same as in the replay, and makes the model reject a result that is not the drawn surprise.
        model.pendingSurprise();
        MoveResult result = model.applySurprise(surprise);
        boolean chosen = surprise.outcome().needsOpponentPiece() && surprise.piece() != null;
        decisions.add(new MatchRecord.Surprise(chosen ? MatchRecord.PieceRef.of(surprise.piece()) : null));
        return result;
    }

    /** @return the match so far; later moves do not change it */
    public MatchRecord record() {
        return new MatchRecord(settings, seed, bank, decisions);
    }
}
