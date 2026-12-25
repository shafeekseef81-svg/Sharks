package Model;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Bonus B19, Sharks Lab: plays a whole game and checks the game rules of the SRS after every decision, from
 * what can be observed: where the pieces are before and after, what the dice showed and which events were fired.
 * The rules are written here again from the requirements on purpose, so that a mistake in the game is not
 * repeated in its check. Used by {@link RulesSoakTest} and by {@code tools/lab}; no JUnit. Owner: Mohamed Zereny.
 */
public final class RuleChecker {

    /** The requirements that are checked. */
    public enum Rule {
        TURN_ORDER("FR-15/43 only finished or skipped players are passed over"),
        DICE_FORMULA("FR-17 the steps follow the dice of the level"),
        EXIT_BLOCKED("FR-19 no castle exit onto an opponent Double Block"),
        ROLL_MOVES_NOTHING("FR-20 a roll alone moves nothing"),
        ONLY_MOVED_PIECES("FR-20 only the moved and captured pieces change place"),
        THIRD_SIX("FR-22 exactly the third 6 in a row is cancelled"),
        LANDS_AS_SHOWN("FR-24 a piece lands where its highlight said"),
        CAPTURED_GO_HOME("FR-26 a captured piece is back in its castle"),
        CAPTURES_LONE("FR-26 a lone opponent on an open square is captured"),
        NO_OWN_CAPTURE("FR-26 nobody captures an own piece"),
        PROTECTED_SAFE("FR-27 a protected square prevents the capture"),
        SHARED_PROTECTED("FR-27 two colours share only protected squares"),
        DICE_BLOCK("FR-29 a dice move never crosses an opponent Double Block"),
        CARD_BLOCK("FR-29/41 a card move never crosses an opponent Double Block"),
        NOT_PAST_FINISH("FR-31 no piece passes the finishing square"),
        NOT_BEFORE_START("FR-32 backward movement stops at the start square"),
        HOME_PATH("FR-33 a home path holds only its own colour"),
        NO_MOVE_WHILE_WAITING("FR-34 no piece moves while a card waits"),
        QUESTION_LEVEL("FR-34 the question has the level of its square"),
        CARD_WAITS("FR-34/39 a card waits exactly while the turn is resolving"),
        ANSWER_STEPS("FR-35 an answer moves 1, 2 or 3 steps, forward only if right"),
        NO_REPEAT("FR-37 no question repeats before its level is used up"),
        FINISHED_NEVER_PLAYS("FR-43 a finished player never has the turn"),
        MATCH_ENDS("FR-44 every match ends"),
        RANKING("FR-44/45 all but one player finish, all places differ");

        private final String text;

        Rule(String text) {
            this.text = text;
        }

        public String text() {
            return text;
        }
    }

    private static final int DECISION_LIMIT = 100_000;

    private final Map<Rule, Long> checked = new EnumMap<>(Rule.class);
    private final Map<Rule, Long> violated = new EnumMap<>(Rule.class);
    private String firstFailure;

    // the match being checked
    private String match;
    private int decision;

    /** @return how many times each rule was checked */
    public Map<Rule, Long> checked() {
        return checked;
    }

    /** @return how often each broken rule was broken; empty when every check passed */
    public Map<Rule, Long> violated() {
        return violated;
    }

    /** @return the match and decision of the first violation, or null */
    public String firstFailure() {
        return firstFailure;
    }

    public long checks() {
        return checked.values().stream().mapToLong(Long::longValue).sum();
    }

    /** Adds the counts of another checker, for checkers that ran side by side. */
    public void add(RuleChecker other) {
        other.checked.forEach((r, n) -> checked.merge(r, n, Long::sum));
        other.violated.forEach((r, n) -> violated.merge(r, n, Long::sum));
        if (firstFailure == null) {
            firstFailure = other.firstFailure;
        }
    }

    private void check(boolean ok, Rule rule) {
        checked.merge(rule, 1L, Long::sum);
        if (!ok) {
            violated.merge(rule, 1L, Long::sum);
            if (firstFailure == null) {
                firstFailure = rule.text + " (" + match + ", decision " + decision + ")";
            }
        }
    }

    /**
     * Plays the game to the end and checks every decision.
     *
     * @param game   a new game
     * @param player who plays all colours
     * @param bank   the questions of the game
     * @param name   what to print when something fails, such as the seed
     */
    public void play(GameModel game, AutoPlayer player, QuestionBank bank, String name) {
        match = name;
        List<Player> skipped = new ArrayList<>();
        game.addListener(e -> {
            if (e.type() == GameEvent.Type.TURN_SKIPPED) {
                skipped.add(e.player());
            }
        });
        Map<Difficulty, Set<String>> asked = new EnumMap<>(Difficulty.class);
        int sixes = 0;
        for (decision = 1; !game.isGameOver() && decision <= DECISION_LIMIT; decision++) {
            Map<Piece, Integer> before = snapshot(game);
            Map<Piece, Move> offered = game.phase() == TurnPhase.RESOLVING ? Map.of() : game.legalMoves();
            if (game.phase() == TurnPhase.RESOLVING && game.pendingEffect().type() == SquareType.QUESTION) {
                Question question = game.pendingQuestion();
                check(question.level() == game.pendingEffect().square().questionLevel(), Rule.QUESTION_LEVEL);
                Set<String> used = asked.computeIfAbsent(question.level(), k -> new HashSet<>());
                if (used.size() == bank.count(question.level())) {
                    used.clear();
                }
                check(used.add(question.id()), Rule.NO_REPEAT);
            }
            skipped.clear();
            Player was = game.currentPlayer();

            AutoPlayer.Turn turn = player.play(game);

            if (turn.answer() != null) {
                int steps = turn.answer().steps();
                check(Math.abs(steps) == turn.answer().question().level().ordinal() + 1
                        && (steps > 0) == turn.answer().correct(), Rule.ANSWER_STEPS);
            }
            if (turn.roll() != null) {
                sixes = rolled(game, turn.roll(), before, sixes);
            } else if (turn.move() != null) {
                Move shown = offered.get(turn.move().piece());
                if (shown != null) {
                    // Where the piece really is, not only where the result says it went.
                    check(turn.move().piece().progress() == shown.targetProgress()
                            && turn.move().toProgress() == shown.targetProgress(), Rule.LANDS_AS_SHOWN);
                }
                moved(game, before, turn.move(), shown != null ? Rule.DICE_BLOCK : Rule.CARD_BLOCK);
            }
            state(game);
            if (game.currentPlayer() != was && !game.isGameOver()) {
                sixes = 0;
                turnPassed(game, was, skipped);
            }
        }
        check(game.isGameOver(), Rule.MATCH_ENDS);
        if (game.isGameOver()) {
            ranking(game);
        }
    }

    private int rolled(GameModel game, DiceRoll roll, Map<Piece, Integer> before, int sixes) {
        int expected = game.difficulty() == Difficulty.EASY ? roll.regular() : roll.regular() * (roll.special() - 1);
        if (!roll.cancelled() && !roll.surpriseRoll()) {
            check(roll.movement() == expected, Rule.DICE_FORMULA);
        }
        check(snapshot(game).equals(before), Rule.ROLL_MOVES_NOTHING);
        if (roll.surpriseRoll()) {
            return sixes;
        }
        int now = roll.regular() == 6 ? sixes + 1 : 0;
        check(roll.cancelled() == (now == 3), Rule.THIRD_SIX);
        return roll.cancelled() ? 0 : now;
    }

    private static Map<Piece, Integer> snapshot(GameModel game) {
        Map<Piece, Integer> progress = new LinkedHashMap<>();
        for (Player player : game.players()) {
            for (Piece piece : player.pieces()) {
                progress.put(piece, piece.progress());
            }
        }
        return progress;
    }

    /** How many pieces of each colour stand on each cell of the track and the home paths. */
    private static Map<Cell, Map<PlayerColor, Integer>> occupied(GameModel game, Map<Piece, Integer> progress,
                                                                 Piece except) {
        Map<Cell, Map<PlayerColor, Integer>> cells = new HashMap<>();
        progress.forEach((piece, p) -> {
            if (piece != except && p >= 0 && p < game.board().finishIndex()) {
                cells.computeIfAbsent(game.board().cellAt(piece.color(), p), k -> new EnumMap<>(PlayerColor.class))
                        .merge(piece.color(), 1, Integer::sum);
            }
        });
        return cells;
    }

    private void moved(GameModel game, Map<Piece, Integer> before, MoveResult result, Rule blockRule) {
        Piece piece = result.piece();
        Map<Cell, Map<PlayerColor, Integer>> others = occupied(game, before, piece);
        boolean walked = result.kind() == MoveResult.Kind.STEPS;
        if (walked) {
            List<Cell> path = result.cells();
            for (int i = 1; i < path.size(); i++) {
                for (var e : others.getOrDefault(path.get(i), Map.of()).entrySet()) {
                    if (e.getKey() != piece.color()) {
                        check(e.getValue() < 2, blockRule);
                    }
                }
            }
        }
        if (result.kind() == MoveResult.Kind.EXIT_CASTLE) {
            for (var e : others.getOrDefault(game.board().startCell(piece.color()), Map.of()).entrySet()) {
                if (e.getKey() != piece.color()) {
                    check(e.getValue() < 2, Rule.EXIT_BLOCKED);
                }
            }
        }
        Set<Piece> captured = new HashSet<>();
        for (MoveResult.Capture capture : result.captures()) {
            captured.add(capture.piece());
            check(capture.piece().inCastle(), Rule.CAPTURED_GO_HOME);
            check(capture.piece().color() != piece.color(), Rule.NO_OWN_CAPTURE);
        }
        boolean landed = walked || result.kind() == MoveResult.Kind.EXIT_CASTLE;
        int to = result.toProgress();
        if (landed && to >= 0 && to < game.board().finishIndex() && result.fromProgress() != to) {
            Cell cell = game.board().cellAt(piece.color(), to);
            int lone = 0;
            for (var e : others.getOrDefault(cell, Map.of()).entrySet()) {
                if (e.getKey() != piece.color() && e.getValue() == 1) {
                    lone++;
                }
            }
            if (lone > 0) {
                if (game.board().squareAt(cell).isProtected()) {
                    check(captured.isEmpty(), Rule.PROTECTED_SAFE);
                } else {
                    check(captured.size() == lone, Rule.CAPTURES_LONE);
                }
            }
        }
        before.forEach((p, progress) -> {
            if (p != piece && !captured.contains(p)) {
                check(p.progress() == progress, Rule.ONLY_MOVED_PIECES);
            }
        });
        check(to <= game.board().finishIndex(), Rule.NOT_PAST_FINISH);
        if (walked && to < result.fromProgress()) {
            check(to >= 0, Rule.NOT_BEFORE_START);
        }
    }

    /** What must hold between any two decisions. */
    private void state(GameModel game) {
        occupied(game, snapshot(game), null).forEach((cell, colours) -> {
            Square square = game.board().squareAt(cell);
            if (colours.size() > 1) {
                check(square.isProtected(), Rule.SHARED_PROTECTED);
            }
            if (square.type() == SquareType.HOME_PATH) {
                check(colours.size() == 1 && colours.containsKey(square.owner()), Rule.HOME_PATH);
            }
        });
        boolean resolving = game.phase() == TurnPhase.RESOLVING;
        check(resolving == (game.pendingEffect() != null), Rule.CARD_WAITS);
        if (resolving) {
            check(game.legalMoves().isEmpty(), Rule.NO_MOVE_WHILE_WAITING);
        }
        if (!game.isGameOver()) {
            check(!game.currentPlayer().allFinished(), Rule.FINISHED_NEVER_PLAYS);
        }
    }

    private void turnPassed(GameModel game, Player was, List<Player> skipped) {
        List<Player> order = game.players();
        for (int i = (order.indexOf(was) + 1) % order.size(); order.get(i) != game.currentPlayer();
                i = (i + 1) % order.size()) {
            check(order.get(i).allFinished() || skipped.contains(order.get(i)), Rule.TURN_ORDER);
        }
    }

    private void ranking(GameModel game) {
        List<Player> ranking = game.ranking();
        Set<Integer> places = new TreeSet<>();
        ranking.forEach(p -> places.add(p.rank()));
        int n = game.players().size();
        check(ranking.size() == n && places.size() == n && ranking.get(n - 1).finishedCount() < 4
                && ranking.get(n - 2).allFinished(), Rule.RANKING);
    }
}
