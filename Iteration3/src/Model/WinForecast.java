package Model;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.SortedMap;
import java.util.SplittableRandom;
import java.util.TreeMap;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.ForkJoinWorkerThread;
import java.util.function.BooleanSupplier;
import java.util.stream.IntStream;

/**
 * Bonus B20, "The Tide": how likely each player was to win at any moment of a recorded match. From that moment
 * the game is finished many times over by {@link AutoPlayer}s on the real engine, so every rule counts; the
 * share of games a player wins is the chance shown.
 *
 * <p>The simulated players choose pieces at random and answer half of the questions right, so the numbers
 * describe the position, not the people. With a few hundred games a number is uncertain by a few points.
 *
 * <p>Safe to use from several threads. It only reads the record. Owner: Mohamed Zereny.
 */
public final class WinForecast {

    /** The smallest change of a player's chance that counts as a turning point. */
    public static final double SWING = 0.15;
    /** About how many moments the curve is computed for. */
    private static final int POINTS = 60;
    private static final int MAX_TURNING_POINTS = 3;

    /**
     * A decision that changed one player's chance a lot.
     *
     * @param step   the step of the replay
     * @param player the player, by turn order
     * @param before the chance before the decision, 0 to 1
     * @param after  the chance after it
     * @param what   the replay's description of the step
     */
    public record TurningPoint(int step, int player, double before, double after, String what) {
    }

    /**
     * The curve of a match.
     *
     * @param steps         the replay steps the chances were computed for, ascending, both ends included
     * @param chances       {@code chances[i][p]} is player p's chance at {@code steps[i]}
     * @param turningPoints the biggest swings, in match order
     */
    public record Tide(int[] steps, double[][] chances, List<TurningPoint> turningPoints) {
    }

    /** Low-priority threads on all but one core, so that the screen stays smooth while the games are played. */
    private static final ForkJoinPool POOL = new ForkJoinPool(
            Math.max(1, Runtime.getRuntime().availableProcessors() - 1), pool -> {
                ForkJoinWorkerThread worker = ForkJoinPool.defaultForkJoinWorkerThreadFactory.newThread(pool);
                worker.setPriority(Thread.MIN_PRIORITY);
                return worker;
            }, null, false);

    private final MatchReplayer replay;
    private final long salt;

    public WinForecast(MatchReplayer replay) {
        this(replay, 0);
    }

    /** @param salt picks another set of simulated futures; for tests */
    WinForecast(MatchReplayer replay, long salt) {
        this.replay = replay;
        this.salt = salt;
    }

    /**
     * @param step    how many decisions of the match have been made
     * @param samples how many ways the match is finished
     * @return each player's share of the wins, by turn order; the shares add up to 1
     */
    public double[] at(int step, int samples) {
        return at(step, samples, () -> false);
    }

    /** {@code null} if it was cancelled before every game was played. */
    private double[] at(int step, int samples, BooleanSupplier cancelled) {
        int players = replay.model().players().size();
        int[] winners = POOL.submit(() -> IntStream.range(0, samples).parallel().map(s -> {
            if (cancelled.getAsBoolean()) {
                return -1;
            }
            // SplittableRandom mixes the numbers: neighbouring seeds of java.util.Random give nearly the same
            // first draws, which would make all the futures answer a waiting question alike.
            SplittableRandom seeds = new SplittableRandom(salt * 31 + step * 1_000_003L + s);
            GameModel game = replay.fork(step, seeds.nextLong());
            AutoPlayer player = new AutoPlayer(new Random(seeds.nextLong()), c -> new AutoPlayer.Style(0.5, null));
            while (!game.isGameOver()) {
                player.play(game);
            }
            return game.players().indexOf(game.ranking().get(0));
        }).toArray()).join();
        if (cancelled.getAsBoolean()) {
            return null;
        }
        double[] chances = new double[players];
        for (int winner : winners) {
            chances[winner]++;
        }
        for (int p = 0; p < players; p++) {
            chances[p] /= samples;
        }
        return chances;
    }

    /**
     * The curve of the whole match. Takes seconds with a few hundred samples, so call it off the screen thread.
     *
     * @param samples   how many ways each moment is finished
     * @param cancelled asked between moments; {@code true} abandons the work
     * @return the curve, or {@code null} if it was cancelled
     */
    public Tide tide(int samples, BooleanSupplier cancelled) {
        int last = replay.stepCount();
        int stride = Math.max(1, last / POINTS);
        List<Integer> steps = new ArrayList<>();
        for (int step = 0; step < last; step += stride) {
            steps.add(step);
        }
        steps.add(last);
        List<double[]> chances = new ArrayList<>();
        SortedMap<Integer, double[]> curve = new TreeMap<>();
        for (int step : steps) {
            double[] now = at(step, samples, cancelled);
            if (now == null) {
                return null;
            }
            chances.add(now);
            curve.put(step, now);
        }
        // Look closely, one decision at a time, inside the stretches that moved the most.
        List<Integer> stretches = IntStream.range(1, steps.size()).boxed()
                .filter(i -> swing(chances.get(i - 1), chances.get(i)) >= SWING)
                .sorted(Comparator.comparingDouble((Integer i) -> swing(chances.get(i - 1), chances.get(i))).reversed())
                .limit(MAX_TURNING_POINTS).sorted().toList();
        List<TurningPoint> turningPoints = new ArrayList<>();
        for (int i : stretches) {
            double[] before = chances.get(i - 1);
            TurningPoint best = null;
            double[] bestBefore = null;
            double[] bestAfter = null;
            for (int step = steps.get(i - 1) + 1; step <= steps.get(i); step++) {
                double[] after = step == steps.get(i) ? chances.get(i) : at(step, samples, cancelled);
                if (after == null) {
                    return null;
                }
                int player = mover(before, after);
                if (best == null || Math.abs(after[player] - before[player]) > Math.abs(best.after() - best.before())) {
                    best = new TurningPoint(step, player, before[player], after[player],
                            replay.step(step).description());
                    bestBefore = before;
                    bestAfter = after;
                }
                before = after;
            }
            if (Math.abs(best.after() - best.before()) >= SWING) {
                turningPoints.add(best);
                curve.put(best.step() - 1, bestBefore);        // so that the curve jumps where the fin says
                curve.put(best.step(), bestAfter);
            }
        }
        return new Tide(curve.keySet().stream().mapToInt(Integer::intValue).toArray(),
                curve.values().toArray(double[][]::new), List.copyOf(turningPoints));
    }

    /** The player whose chance changed the most. */
    private static int mover(double[] before, double[] after) {
        int mover = 0;
        for (int p = 1; p < before.length; p++) {
            if (Math.abs(after[p] - before[p]) > Math.abs(after[mover] - before[mover])) {
                mover = p;
            }
        }
        return mover;
    }

    private static double swing(double[] before, double[] after) {
        int p = mover(before, after);
        return Math.abs(after[p] - before[p]);
    }
}
