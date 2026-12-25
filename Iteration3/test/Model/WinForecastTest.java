package Model;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.SplittableRandom;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/** B20, The Tide: each player's chance to win at a moment of a recorded match. Owner: Mohamed Zereny. */
public class WinForecastTest {

    /** A whole match of guessing players, recorded. */
    public static MatchRecord match(Difficulty level, int players, long n) {
        long seed = new SplittableRandom(n).nextLong();
        MatchRecorder recorder = new MatchRecorder(RulesSoakTest.settings(level, players), seed,
                QuestionBank.ofCourseQuestions());
        AutoPlayer player = new AutoPlayer(new Random(~seed), c -> new AutoPlayer.Style(0.5, null));
        while (!recorder.model().isGameOver()) {
            player.play(recorder);
        }
        return recorder.record();
    }

    private static final MatchRecord MATCH = match(Difficulty.MEDIUM, 3, 16);

    @Test
    @DisplayName("Chances add up to one, the winner ends at 100% and a second look gives the same numbers")
    void chancesAreSound() {
        MatchReplayer replay = new MatchReplayer(MATCH);
        WinForecast forecast = new WinForecast(replay);
        for (int step : new int[] {0, replay.stepCount() / 2, replay.stepCount()}) {
            double[] chances = forecast.at(step, 60);
            assertEquals(3, chances.length);
            assertEquals(1.0, chances[0] + chances[1] + chances[2], 1e-9);
            assertArrayEquals(chances, new WinForecast(replay).at(step, 60), "step " + step);
        }
        replay.seek(replay.stepCount());
        int winner = replay.model().players().indexOf(replay.model().ranking().get(0));
        assertEquals(1.0, forecast.at(replay.stepCount(), 10)[winner]);
    }

    @Test
    @DisplayName("Another set of simulated futures gives nearly the same chances")
    void twoSetsOfFuturesAgree() {
        MatchReplayer replay = new MatchReplayer(MATCH);
        int step = replay.stepCount() / 2;
        double[] one = new WinForecast(replay).at(step, 400);
        double[] two = new WinForecast(replay, 1234).at(step, 400);
        for (int p = 0; p < one.length; p++) {
            assertEquals(one[p], two[p], 0.12, "player " + p);
        }
    }

    @Test
    @DisplayName("A forecast starts from the same position but never peeks at a surprise that was not opened")
    void theFutureIsNotTheRecordedOne() {
        MatchReplayer replay = new MatchReplayer(MATCH);
        int step = 0;
        for (int n = 1; n <= replay.stepCount() && step == 0; n++) {
            replay.seek(n);
            if (replay.model().phase() == TurnPhase.RESOLVING
                    && replay.model().pendingEffect().type() == SquareType.SURPRISE) {
                step = n;
            }
        }
        assertTrue(step > 0, "the match has a surprise");
        Set<SurpriseOutcome> outcomes = new HashSet<>();
        for (long future = 0; future < 40; future++) {
            GameModel fork = replay.fork(step, future);
            assertEquals(progress(replay.model()), progress(fork), "the pieces stand where they stood");
            outcomes.add(fork.pendingSurprise().outcome());
        }
        assertTrue(outcomes.size() > 1, "the unopened surprise is still open: " + outcomes);
    }

    private static List<Integer> progress(GameModel game) {
        return game.players().stream().flatMap(p -> p.pieces().stream()).map(Piece::progress).toList();
    }

    @Test
    @DisplayName("Forecasts from the middle of 150 matches beat always guessing an even share")
    void forecastsAreBetterThanGuessing() {
        double forecast = 0;
        double even = 0;
        for (int n = 0; n < 150; n++) {
            MatchReplayer replay = new MatchReplayer(match(Difficulty.HARD, 3, 500 + n));
            double[] chances = new WinForecast(replay).at(replay.stepCount() * 2 / 3, 60);
            replay.seek(replay.stepCount());
            int winner = replay.model().players().indexOf(replay.model().ranking().get(0));
            for (int p = 0; p < 3; p++) {
                double won = p == winner ? 1 : 0;
                forecast += (chances[p] - won) * (chances[p] - won);
                even += (1 / 3.0 - won) * (1 / 3.0 - won);
            }
        }
        System.out.printf("B20 Brier score %.3f against %.3f for guessing%n", forecast / 150, even / 150);
        assertTrue(forecast < 0.8 * even, forecast / 150 + " is not clearly better than " + even / 150);
    }

    @Test
    @DisplayName("The Tide runs from start to end and marks the decisions that swung the match")
    void theTideMarksTurningPoints() {
        MatchReplayer replay = new MatchReplayer(MATCH);
        WinForecast.Tide tide = new WinForecast(replay).tide(100, () -> false);

        assertEquals(0, tide.steps()[0]);
        assertEquals(replay.stepCount(), tide.steps()[tide.steps().length - 1]);
        assertEquals(tide.steps().length, tide.chances().length);
        assertTrue(!tide.turningPoints().isEmpty() && tide.turningPoints().size() <= 3);
        for (WinForecast.TurningPoint point : tide.turningPoints()) {
            assertTrue(Math.abs(point.after() - point.before()) >= WinForecast.SWING, point.toString());
            assertEquals(replay.step(point.step()).description(), point.what());
            // The curve itself shows the jump, so the chances written beside it never contradict the fin.
            int at = java.util.Arrays.binarySearch(tide.steps(), point.step());
            assertTrue(at > 0 && tide.steps()[at - 1] == point.step() - 1, "both sides of " + point);
            assertEquals(point.before(), tide.chances()[at - 1][point.player()]);
            assertEquals(point.after(), tide.chances()[at][point.player()]);
        }
    }

    @Test
    @DisplayName("A cancelled Tide is abandoned")
    void cancelling() {
        assertEquals(null, new WinForecast(new MatchReplayer(MATCH)).tide(100, () -> true));
    }
}
