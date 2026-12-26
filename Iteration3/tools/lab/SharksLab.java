package Model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.SplittableRandom;
import java.util.function.Function;
import java.util.stream.IntStream;

/**
 * Bonus B19, Sharks Lab: lets the game play itself many thousands of times and writes what it found to a page.
 * It measures the game, not the tests: whether the rules hold, how long a match is, how much knowing the
 * answers helps, and whether a seat is favoured. The seeds are fixed, so a second run writes the same numbers.
 * Run it with {@code tools/sharks-lab.ps1} or {@code tools/sharks-lab.sh}. Owner: Mohamed Zereny.
 */
public final class SharksLab {

    private static final int SOAK_PER_SETUP = 1_000;
    private static final int SHAPE_PER_SETUP = 500;
    private static final int STUDY_MATCHES = 20_000;
    private static final int SEAT_MATCHES = 20_000;

    private static final QuestionBank BANK = QuestionBank.ofCourseQuestions();
    private final StringBuilder page = new StringBuilder();
    private boolean broken;

    public static void main(String[] args) throws IOException {
        Path out = Path.of(args.length > 0 ? args[0] : "docs/SHARKS_LAB.md");
        long start = System.nanoTime();
        SharksLab lab = new SharksLab();
        lab.introduction();
        lab.rules();
        lab.shape();
        lab.knowledge();
        lab.seats();
        Files.writeString(out, lab.page, StandardCharsets.UTF_8);
        System.out.print(lab.page);
        System.out.printf("%nWritten to %s in %.0f s.%n", out, (System.nanoTime() - start) / 1e9);
        if (lab.broken) {
            System.exit(1);                                  // a broken rule must not look like a good run
        }
    }

    private void line(String format, Object... values) {
        page.append(String.format(Locale.ROOT, format, values)).append('\n');
    }

    private static long seed(long n) {
        return new SplittableRandom(n).nextLong();
    }

    /** Match {@code g}: the colours rotate, so no colour keeps a seat. */
    private static GameModel game(Difficulty level, int players, int g, Random random) {
        List<GameSettings.PlayerSetup> setups = new ArrayList<>();
        for (int i = 0; i < players; i++) {
            setups.add(new GameSettings.PlayerSetup("P" + i, PlayerColor.values()[(i + g / players) % 4]));
        }
        return new GameModel(new GameSettings(level, setups), random, BANK);
    }

    private void introduction() {
        line("# Sharks Lab");
        line("");
        line("The game plays itself, through the same commands a person uses, and this page says what happened.");
        line("Regenerate it with `tools/sharks-lab.ps1` (or `tools/sharks-lab.sh`); the seeds are fixed, so the");
        line("numbers come out the same. The players are simulated: these numbers describe the rules of the game,");
        line("not how people behave.");
    }

    private void rules() {
        List<RuleChecker> checkers = IntStream.range(0, 9 * SOAK_PER_SETUP).parallel().mapToObj(i -> {
            Difficulty level = Difficulty.values()[i / (3 * SOAK_PER_SETUP)];
            int players = 2 + i / SOAK_PER_SETUP % 3;
            Random random = new Random(seed(i));
            RuleChecker checker = new RuleChecker();
            checker.play(game(level, players, i, random), new AutoPlayer(new Random(seed(-i - 1))), BANK,
                    level + " " + players + " players, game " + i);
            return checker;
        }).toList();
        RuleChecker all = new RuleChecker();
        checkers.forEach(all::add);

        line("");
        line("## 1. Do the rules hold?");
        line("");
        line("%,d complete games (every level, 2 to 4 players), %d rules of the SRS checked after every decision:",
                9 * SOAK_PER_SETUP, all.checked().size());
        line("**%,d checks, %d violations.**", all.checks(),
                all.violated().values().stream().mapToLong(Long::longValue).sum());
        broken = !all.violated().isEmpty();
        if (all.firstFailure() != null) {
            line("First failure: %s", all.firstFailure());
        }
        line("");
        line("| Rule | Checked |");
        line("|---|---:|");
        all.checked().forEach((rule, n) -> line("| %s | %,d |", rule.text(), n));
        line("");
        line("That the check can fail is shown by `RulesSoakTest`, which plants five faults in the game (a capture on");
        line("a protected square, a captured piece that stays, a move that drags another piece, a card that crosses a");
        line("Double Block, a piece that lands one square late) and requires each to be noticed. The other rules have");
        line("no planted fault.");
    }

    /** Rolls, dice moves, rolls with no move, questions and captures of one match. */
    private static int[] measure(Difficulty level, int players, int g) {
        Random random = new Random(seed(1_000_000L + g));
        GameModel game = game(level, players, g, random);
        AutoPlayer player = new AutoPlayer(new Random(seed(-1_000_000L - g)),
                c -> new AutoPlayer.Style(0.5, null));
        int[] n = new int[5];
        while (!game.isGameOver()) {
            boolean card = game.phase() == TurnPhase.RESOLVING;
            AutoPlayer.Turn turn = player.play(game);
            if (turn.roll() != null) {
                n[0]++;
                if (game.legalMoves().isEmpty()) {
                    n[2]++;
                }
            } else if (turn.answer() != null) {
                n[3]++;
            }
            if (turn.move() != null) {
                n[4] += turn.move().captures().size();
                if (!card) {
                    n[1]++;
                }
            }
        }
        return n;
    }

    private void shape() {
        line("");
        line("## 2. How long is a match?");
        line("");
        line("Medians of %d games per line; the players choose at random and answer half of the questions right.",
                SHAPE_PER_SETUP);
        line("");
        line("| Level | Players | Dice rolls | Piece moves | Questions | Captures | Rolls that move nothing |");
        line("|---|---:|---:|---:|---:|---:|---:|");
        for (Difficulty level : Difficulty.values()) {
            for (int players = 2; players <= 4; players++) {
                int p = players;
                List<int[]> matches = IntStream.range(0, SHAPE_PER_SETUP).parallel()
                        .mapToObj(g -> measure(level, p, g)).toList();
                long rolls = matches.stream().mapToLong(m -> m[0]).sum();
                long dead = matches.stream().mapToLong(m -> m[2]).sum();
                line("| %s | %d | %d | %d | %d | %d | %.0f%% |", level.label(), players, median(matches, 0),
                        median(matches, 1), median(matches, 3), median(matches, 4), 100.0 * dead / rolls);
            }
        }
    }

    private static int median(List<int[]> matches, int column) {
        int[] values = matches.stream().mapToInt(m -> m[column]).sorted().toArray();
        return values[values.length / 2];
    }

    /**
     * A simple, sensible way to choose a piece: finish, capture, leave the castle and reach safety, and avoid
     * stopping just in front of an opponent. It is no expert; a better one would widen the gap further.
     */
    static AutoPlayer.PieceChoice careful() {
        return (game, movable) -> movable.stream()
                .max(java.util.Comparator.comparingDouble(piece -> score(game, piece))).orElseThrow();
    }

    private static double score(GameModel game, Piece piece) {
        Board board = game.board();
        int to = game.legalMoves().get(piece).targetProgress();
        if (to >= board.finishIndex()) {
            return 100;
        }
        Cell cell = board.cellAt(piece.color(), to);
        Square square = board.squareAt(cell);
        double score = 10.0 * to / board.finishIndex() + (piece.inCastle() ? 40 : 0);
        if (square.isProtected() || square.type() == SquareType.HOME_PATH) {
            return score + 20;
        }
        boolean threatened = false;
        for (Player other : game.players()) {
            if (other.color() == piece.color()) {
                continue;
            }
            List<Piece> there = other.pieces().stream()
                    .filter(p -> p.onBoard() && board.cellAt(p.color(), p.progress()).equals(cell)).toList();
            if (there.size() == 1) {
                score += 60;                                     // a capture
            }
            for (Piece hunter : other.pieces()) {
                for (int d = 1; hunter.onBoard() && d <= 6 && hunter.progress() + d < board.finishIndex(); d++) {
                    threatened |= board.cellAt(hunter.color(), hunter.progress() + d).equals(cell);
                }
            }
        }
        return threatened ? score - 25 : score;
    }

    /**
     * The share of games one player wins, in percent, when that player answers right with {@code focusRight}
     * and picks pieces by {@code focusPieces}; everyone else guesses answers and picks by {@code otherPieces}.
     */
    private static double winShare(Difficulty level, int players, double focusRight,
                                   AutoPlayer.PieceChoice focusPieces, AutoPlayer.PieceChoice otherPieces) {
        long wins = IntStream.range(0, STUDY_MATCHES).parallel().filter(g -> {
            Random random = new Random(seed(2_000_000L + g));
            GameModel game = game(level, players, g, random);
            PlayerColor focus = game.players().get(g % players).color();
            Function<PlayerColor, AutoPlayer.Style> styles = c -> c == focus
                    ? new AutoPlayer.Style(focusRight, focusPieces)
                    : new AutoPlayer.Style(0.25, otherPieces);
            AutoPlayer player = new AutoPlayer(new Random(seed(-2_000_000L - g)), styles);
            while (!game.isGameOver()) {
                player.play(game);
            }
            return game.ranking().get(0).color() == focus;
        }).count();
        return 100.0 * wins / STUDY_MATCHES;
    }

    private void knowledge() {
        line("");
        line("## 3. What wins: knowing the answers, or choosing the right piece?");
        line("");
        line("One player gets an advantage over players who guess every answer (one right in four). The table gives");
        line("how many percentage points of win chance it adds to an even share, over %,d games per number",
                STUDY_MATCHES);
        line("(95%% of runs would fall within about %.1f points). Easy has no questions.",
                196 * Math.sqrt(0.25 / STUDY_MATCHES));
        line("");
        line("| Level | Players | Knows every answer, random pieces | Knows every answer, careful pieces for all "
                + "| Chooses pieces carefully, others at random |");
        line("|---|---:|---:|---:|---:|");
        for (Difficulty level : new Difficulty[] {Difficulty.MEDIUM, Difficulty.HARD}) {
            for (int players : new int[] {2, 4}) {
                double even = 100.0 / players;
                line("| %s | %d | %+.1f | %+.1f | %+.1f |", level.label(), players,
                        winShare(level, players, 1.0, null, null) - even,
                        winShare(level, players, 1.0, careful(), careful()) - even,
                        winShare(level, players, 0.25, careful(), null) - even);
            }
        }
    }

    private void seats() {
        line("");
        line("## 4. Is a seat favoured?");
        line("");
        line("Share of wins by turn order, four players who all play alike, %,d games per level.", SEAT_MATCHES);
        line("");
        line("| Level | 1st | 2nd | 3rd | 4th |");
        line("|---|---:|---:|---:|---:|");
        for (Difficulty level : Difficulty.values()) {
            int[] winners = IntStream.range(0, SEAT_MATCHES).parallel().map(g -> {
                Random random = new Random(seed(3_000_000L + g));
                GameModel game = game(level, 4, g, random);
                AutoPlayer player = new AutoPlayer(new Random(seed(-3_000_000L - g)));
                while (!game.isGameOver()) {
                    player.play(game);
                }
                return game.players().indexOf(game.ranking().get(0));
            }).toArray();
            double[] share = new double[4];
            Arrays.stream(winners).forEach(w -> share[w] += 100.0 / SEAT_MATCHES);
            line("| %s | %.1f%% | %.1f%% | %.1f%% | %.1f%% |", level.label(), share[0], share[1], share[2], share[3]);
        }
    }
}
