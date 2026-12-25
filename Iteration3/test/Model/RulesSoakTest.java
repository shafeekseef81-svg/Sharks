package Model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * Bonus B19, Sharks Lab: hundreds of whole games, played by the computer, with the SRS rules checked after
 * every decision; and proof that the check can fail, by planting faults in the game. Owner: Mohamed Zereny.
 */
class RulesSoakTest {

    private static final int MATCHES_PER_SETUP = 40;

    static GameSettings settings(Difficulty level, int players) {
        List<GameSettings.PlayerSetup> setups = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            setups.add(new GameSettings.PlayerSetup("P" + i, PlayerColor.values()[i]));
        }
        return new GameSettings(level, setups);
    }

    /** Far apart even for neighbouring numbers; java.util.Random gives nearly the same first draws otherwise. */
    private static long seed(long n) {
        return new SplittableRandom(n).nextLong();
    }

    @Test
    @DisplayName("No rule of the SRS is broken in 360 complete games, and every rule was put to the test")
    void theRulesHoldInWholeGames() {
        QuestionBank bank = QuestionBank.ofCourseQuestions();
        RuleChecker checker = new RuleChecker();
        long n = 0;
        for (Difficulty level : Difficulty.values()) {
            for (int players = 2; players <= 4; players++) {
                for (int match = 0; match < MATCHES_PER_SETUP; match++) {
                    long seed = seed(++n);
                    checker.play(new GameModel(settings(level, players), new Random(seed), bank),
                            new AutoPlayer(new Random(seed(-n))), bank, level + " " + players + " players, game " + n);
                }
            }
        }
        System.out.printf("B19 soak: %d games, %d rules, %,d checks%n", n, checker.checked().size(),
                checker.checks());
        assertEquals(Map.of(), checker.violated(), checker.firstFailure());
        assertEquals(EnumSet.allOf(RuleChecker.Rule.class), checker.checked().keySet(), "a rule was never checked");
    }

    // ------------------------------------------------------------------ the check must be able to fail

    @Test
    @DisplayName("A capture on a protected square is caught")
    void catchesCapturesOnProtectedSquares() {
        assertCaught(RuleChecker.Rule.PROTECTED_SAFE, (board, players, rules, home) ->
                new StandardMoveEngine(board, players, new SquareRules() {
                    @Override
                    public boolean isProtected(Square square) {
                        return false;
                    }

                    @Override
                    public List<Piece> capturesOnLanding(Piece mover, Cell target) {
                        List<Piece> lone = new ArrayList<>();
                        for (Player other : players) {
                            List<Piece> there = other.pieces().stream().filter(p -> p.onBoard()
                                    && board.cellAt(p.color(), p.progress()).equals(target)).toList();
                            if (other.color() != mover.color() && there.size() == 1) {
                                lone.add(there.get(0));
                            }
                        }
                        return lone;
                    }
                }, home));
    }

    @Test
    @DisplayName("A captured piece that stays on the board is caught")
    void catchesCapturedPiecesThatStay() {
        assertCaught(RuleChecker.Rule.CAPTURED_GO_HOME, (board, players, rules, home) ->
                new Faulty(new StandardMoveEngine(board, players, rules, home)) {
                    @Override
                    public MoveResult apply(Move move) {
                        Map<Piece, Integer> before = progressOf(players);
                        MoveResult result = real.apply(move);
                        result.captures().forEach(c -> c.piece().setProgress(before.get(c.piece())));
                        return result;
                    }
                });
    }

    @Test
    @DisplayName("A move that drags another piece along is caught")
    void catchesAMoveThatDragsAnotherPiece() {
        assertCaught(RuleChecker.Rule.ONLY_MOVED_PIECES, (board, players, rules, home) ->
                new Faulty(new StandardMoveEngine(board, players, rules, home)) {
                    @Override
                    public MoveResult apply(Move move) {
                        MoveResult result = real.apply(move);
                        players.stream().filter(p -> p.color() == move.piece().color()).flatMap(p -> p.pieces().stream())
                                .filter(p -> p != move.piece() && p.onBoard() && p.progress() + 2 < p.finishIndex())
                                .findFirst().ifPresent(p -> p.setProgress(p.progress() + 1));
                        return result;
                    }
                });
    }

    @Test
    @DisplayName("A card move that runs through a Double Block is caught")
    void catchesCardsThatCrossABlock() {
        assertCaught(RuleChecker.Rule.CARD_BLOCK, (board, players, rules, home) ->
                new Faulty(new StandardMoveEngine(board, players, rules, home)) {
                    @Override
                    public boolean isPassable(Cell cell, Player player) {
                        return true;              // the card effects ask this; dice moves have their own check
                    }
                });
    }

    @Test
    @DisplayName("A piece that ends up one square past the highlighted one is caught")
    void catchesAPieceThatLandsElsewhere() {
        assertCaught(RuleChecker.Rule.LANDS_AS_SHOWN, (board, players, rules, home) ->
                new Faulty(new StandardMoveEngine(board, players, rules, home)) {
                    @Override
                    public MoveResult apply(Move move) {
                        MoveResult result = real.apply(move);
                        Piece piece = move.piece();
                        if (piece.progress() + 1 < piece.finishIndex()) {
                            piece.setProgress(piece.progress() + 1);
                        }
                        return result;
                    }
                });
    }

    private static void assertCaught(RuleChecker.Rule rule, GameModel.EngineFactory brokenEngine) {
        RuleChecker checker = new RuleChecker();
        for (int n = 1; n <= 80 && !checker.violated().containsKey(rule); n++) {
            Random random = new Random(seed(n));
            playUntilItBreaks(checker, new GameModel(settings(Difficulty.MEDIUM, 4), random,
                    new RandomDice(random), System::currentTimeMillis, brokenEngine), n);
        }
        assertTrue(checker.violated().containsKey(rule), "the planted fault was not noticed: " + checker.violated());
    }

    private static void playUntilItBreaks(RuleChecker checker, GameModel game, int n) {
        try {
            checker.play(game, new AutoPlayer(new Random(seed(-n))), QuestionBank.ofCourseQuestions(), "faulty " + n);
        } catch (RuntimeException e) {
            // A broken game may also crash later on; what was noticed before that still counts.
        }
    }

    private static Map<Piece, Integer> progressOf(List<Player> players) {
        Map<Piece, Integer> progress = new java.util.HashMap<>();
        players.forEach(p -> p.pieces().forEach(piece -> progress.put(piece, piece.progress())));
        return progress;
    }

    /** A move engine that behaves like the real one except where a test overrides it. */
    private static class Faulty implements MoveEngine {
        final MoveEngine real;

        Faulty(MoveEngine real) {
            this.real = real;
        }

        @Override
        public Map<Piece, Move> legalMoves(Player player, DiceRoll roll) {
            return real.legalMoves(player, roll);
        }

        @Override
        public MoveResult apply(Move move) {
            return real.apply(move);
        }

        @Override
        public boolean isPassable(Cell cell, Player player) {
            return real.isPassable(cell, player);
        }
    }
}
