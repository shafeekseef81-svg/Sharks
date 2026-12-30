package Controller;

import java.util.List;

import javax.swing.SwingUtilities;
import javax.swing.Timer;

import Model.WinForecast;
import Model.GameModel;
import Model.MatchHighlights;
import Model.MatchRecord;
import Model.MatchReplayer;
import Model.MatchReplayer.KeyMoment;
import Model.Player;
import Model.QuestionResult;
import View.ReplayView;
import View.components.Animations;

/**
 * Bonus B17: plays a recorded match on the {@link ReplayView}. It uses only the {@link MatchReplayer}, never the
 * {@link GameController}, so watching a replay writes no history, database, chat or rotation data.
 *
 * <p>Two modes: the highlights (the default), which show only chosen key moments and end on a summary, and the
 * full match. Stepping or seeking by hand goes to the full match, paused.
 *
 * <p>Owner: Mohamed Zereny. All methods run on the Swing event thread.
 */
final class ReplayController implements ReplayView.Actions {

    /** Most moments in the highlights. */
    static final int MAX_HIGHLIGHTS = 14;
    /** The length the highlights aim for, shared between the moments. */
    static final int HIGHLIGHTS_MILLIS = 42_000;
    /** A moment lasts at least this long (lead-in, movement, reading) and at most {@link #MAX_MOMENT_MILLIS}. */
    static final int MIN_MOMENT_MILLIS = 3000;
    static final int MAX_MOMENT_MILLIS = 6000;
    /** The part of a moment before it happens. */
    static final int LEAD_MILLIS = 700;
    /** In the full match: time on a step without movement, with movement, and with a capture. */
    static final int STILL_MILLIS = 600;
    static final int MOVE_MILLIS = 1400;
    static final int CAPTURE_MILLIS = 2100;
    private static final int FIRST_STEP_MILLIS = 300;
    /** Simulated endings per moment of the Tide: first pass, then final. */
    private static final int ROUGH_SAMPLES = 40;
    private static final int FINE_SAMPLES = 300;

    private final ReplayView view = new ReplayView();
    private final Runnable onBack;
    private final Timer timer = new Timer(FIRST_STEP_MILLIS, e -> tick());
    private MatchReplayer replay;
    private List<KeyMoment> picks = List.of();
    private boolean highlights;
    /** The highlight being shown, and whether its lead-in is on screen. */
    private int pick;
    private boolean led;
    private int speed = 1;
    /** The running wait: its length at speed 1x, and the least it may take at any speed (reading a question). */
    private int wait;
    private int least;
    private boolean wrongOnly;
    /** Whether playback is on. The one-shot timer is briefly "not running" while its action waits to run. */
    private boolean on;
    /** B20: the Tide being worked out; raising the number abandons the one before. */
    private volatile int tideRun;

    ReplayController(Runnable onBack) {
        this.onBack = onBack;
        timer.setRepeats(false);
        view.setActions(this);
    }

    ReplayView view() {
        return view;
    }

    /**
     * Loads a match and starts its highlights.
     *
     * @throws IllegalStateException if the record cannot be replayed
     */
    void open(MatchRecord record) {
        MatchReplayer loaded = new MatchReplayer(record);
        pause();
        replay = loaded;
        picks = pickFor(replay);
        view.setMatch(replay.stepCount(), replay.keyMoments());
        view.setMomentList(listed());
        mode(true);
        startTide(record);
    }

    /** Runs on the worker thread: the rough curve, then the fine one. */
    private void workOutTide(MatchRecord record, List<Player> players, int run) {
        WinForecast forecast = new WinForecast(new MatchReplayer(record));
        for (int samples : new int[] {ROUGH_SAMPLES, FINE_SAMPLES}) {
            WinForecast.Tide tide = forecast.tide(samples, () -> run != tideRun);
            if (tide == null) {
                return;
            }
            // Turning points found in the rough curve would mostly be chance.
            WinForecast.Tide shown = samples == FINE_SAMPLES ? tide
                    : new WinForecast.Tide(tide.steps(), tide.chances(), List.of());
            SwingUtilities.invokeLater(() -> {
                if (run == tideRun) {
                    view.setTide(shown, players);
                }
            });
        }
    }

    /**
     * B20: works out the win chances off the screen thread. A rough curve appears first, then a finer one with
     * the turning points. Opening another match or leaving the screen abandons it.
     */
    private void startTide(MatchRecord record) {
        int run = ++tideRun;
        List<Player> players = replay.model().players();
        view.setTide(null, players);
        Thread worker = new Thread(() -> {
            try {
                workOutTide(record, players, run);
            } catch (RuntimeException e) {
                System.getLogger(ReplayController.class.getName()).log(System.Logger.Level.WARNING, "No Tide", e);
                SwingUtilities.invokeLater(() -> {
                    if (run == tideRun) {
                        view.setTideFailed();
                    }
                });
            }
        }, "replay-tide");
        worker.setDaemon(true);
        worker.start();
    }

    MatchReplayer replay() {
        return replay;
    }

    boolean playing() {
        return on;
    }

    boolean highlighting() {
        return highlights;
    }

    List<KeyMoment> highlightMoments() {
        return picks;
    }

    /** @return the time until the next step of the playback, at the chosen speed */
    int delayMillis() {
        return timer.getInitialDelay();
    }

    /** @return the length of one highlight, so that the whole stays near {@link #HIGHLIGHTS_MILLIS} */
    static int momentMillis(int moments) {
        return Math.max(MIN_MOMENT_MILLIS,
                Math.min(MAX_MOMENT_MILLIS, HIGHLIGHTS_MILLIS / Math.max(1, moments)));
    }

    /** @return the time needed to read a question with the chosen and the correct answer */
    static int readingMillis(QuestionResult answer) {
        if (answer == null) {
            return 0;
        }
        String chosen = answer.chosenAnswer();
        int letters = answer.question().text().length() + answer.correctAnswer().length()
                + (chosen == null ? 0 : chosen.length());
        return Math.min(9000, 2000 + 40 * letters);
    }

    /** @return the highlights of a match: fewer moments when long questions would make them pass a minute */
    static List<KeyMoment> pickFor(MatchReplayer match) {
        for (int max = MAX_HIGHLIGHTS; ; max--) {
            List<KeyMoment> chosen = MatchHighlights.pick(match.keyMoments(), max);
            if (highlightsMillis(match, chosen) <= 58_000 || max <= 8) {
                return chosen;
            }
        }
    }

    /** @return the length of these highlights at speed 1x */
    static int highlightsMillis(MatchReplayer match, List<KeyMoment> moments) {
        int each = momentMillis(moments.size());
        return moments.stream().mapToInt(m -> LEAD_MILLIS
                + Math.max(each - LEAD_MILLIS, readingMillis(match.step(m.step()).answer()))).sum();
    }

    /** @return the length of the full match at speed 1x */
    long fullMillis() {
        long total = FIRST_STEP_MILLIS;
        for (int n = 1; n <= replay.stepCount(); n++) {
            total += Math.max(millisOn(n), readingMillis(replay.step(n).answer()));
        }
        return total;
    }

    private int millisOn(int step) {
        var move = replay.step(step).move();
        return move == null ? STILL_MILLIS : move.captures().isEmpty() ? MOVE_MILLIS : CAPTURE_MILLIS;
    }

    // ------------------------------------------------------------------ what the user asks for

    @Override
    public void back() {
        pause();
        tideRun++;
        onBack.run();
    }

    @Override
    public void playPause() {
        if (playing()) {
            pause();
            return;
        }
        if (highlights && pick == picks.size()) {
            pick = 0;
            led = false;
        } else if (!highlights && replay.position() == replay.stepCount()) {
            replay.seek(0);
            draw();
        }
        start(FIRST_STEP_MILLIS, 0);
        view.setPlaying(true);
    }

    @Override
    public void mode(boolean wanted) {
        pause();
        highlights = wanted;
        pick = 0;
        led = false;
        replay.seek(0);
        draw();
        showMode();
        playPause();
    }

    /** The playback timer: the next step, or the next part of a highlight. */
    void tick() {
        if (view.animating()) {
            // A slow computer or a change of speed: the sharks reach their squares before the next step.
            timer.setInitialDelay(Animations.FRAME_MILLIS);
            timer.restart();
            return;
        }
        if (highlights) {
            tickHighlights();
        } else {
            forward();
            if (replay.position() == replay.stepCount()) {
                stopped();
            } else {
                startAfterStep();
            }
        }
    }

    private void startAfterStep() {
        start(millisOn(replay.position()), readingMillis(replay.step(replay.position()).answer()));
    }

    private void tickHighlights() {
        if (pick == picks.size()) {
            stopped();
            summary();
            return;
        }
        KeyMoment moment = picks.get(pick);
        String number = (pick + 1) + " of " + picks.size();
        if (!led) {
            replay.seek(moment.step() - 1);
            draw();
            view.hideStep();
            view.setCaption(number + " - next: "
                    + replay.model().playerOf(replay.step(moment.step()).player()).name());
            led = true;
            start(LEAD_MILLIS, 0);
        } else {
            forward();
            view.setCaption(number + " - " + moment.label());
            led = false;
            pick++;
            start(momentMillis(picks.size()) - LEAD_MILLIS,
                    readingMillis(replay.step(moment.step()).answer()));
        }
    }

    @Override
    public void step(int direction) {
        leaveHighlights();
        if (direction > 0) {
            forward();
        } else if (replay.previous()) {
            draw();
        }
    }

    @Override
    public void moment(int direction) {
        leaveHighlights();
        int at = replay.position();
        List<KeyMoment> list = listed();
        for (int i = 0; i < list.size(); i++) {
            int step = list.get(direction > 0 ? i : list.size() - 1 - i).step();
            if (direction > 0 ? step > at : step < at) {
                show(step);
                return;
            }
        }
    }

    /** From the timeline or the list; a running playback of the full match goes on from there. */
    @Override
    public void seek(int step) {
        boolean resume = playing() && !highlights;
        leaveHighlights();
        show(Math.min(step, replay.stepCount()));
        if (resume) {
            startAfterStep();
            view.setPlaying(true);
        }
    }

    @Override
    public void speed(int factor) {
        speed = factor;
        if (playing()) {
            start(wait, least);
        }
    }

    @Override
    public void wrongAnswersOnly(boolean on) {
        wrongOnly = on;
        view.setMomentList(listed());
    }

    @Override
    public void hidden() {
        pause();
        tideRun++;
    }

    // ------------------------------------------------------------------ helpers

    private void start(int millisAtNormalSpeed, int atLeast) {
        wait = millisAtNormalSpeed;
        least = atLeast;
        on = true;
        timer.setInitialDelay(Math.max(wait / speed, least));
        timer.restart();
    }

    private void stopped() {
        on = false;
        timer.stop();
        view.setPlaying(false);
    }

    private void pause() {
        stopped();
        view.stopAnimation();
    }

    /** Stepping and seeking by hand belong to the full match. */
    private void leaveHighlights() {
        pause();
        if (highlights) {
            highlights = false;
            draw();
            showMode();
        }
    }

    /** One step forward, with its movement. */
    private void forward() {
        if (replay.next()) {
            draw();
            view.animate(replay.model(), replay.step(replay.position()).move(), speed);
        }
    }

    private void show(int step) {
        replay.seek(step);
        draw();
    }

    private void draw() {
        view.draw(replay.model(), replay.position(), replay.step(replay.position()));
        view.setCaption("");
    }

    private void showMode() {
        long seconds = fullMillis() / 1000;
        view.setMode(highlights, highlightsMillis(replay, picks) / 1000 + " s",
                seconds < 90 ? seconds + " s" : Math.round(seconds / 60.0) + " min");
    }

    private List<KeyMoment> listed() {
        return replay.keyMoments().stream()
                .filter(m -> !wrongOnly || m.type() == KeyMoment.Type.ANSWER_WRONG).toList();
    }

    private void summary() {
        replay.seek(replay.stepCount());
        draw();
        GameModel game = replay.model();
        List<Player> order = game.ranking().isEmpty() ? game.players() : game.ranking();
        String[][] table = new String[order.size() + 1][];
        table[0] = new String[] {"Player", "Captures", "Right answers", "Wrong answers"};
        for (int i = 0; i < order.size(); i++) {
            Player p = order.get(i);
            table[i + 1] = new String[] {(game.isGameOver() ? (i + 1) + ". " : "") + p.name(),
                    count(p, KeyMoment.Type.CAPTURE), count(p, KeyMoment.Type.ANSWER_RIGHT),
                    count(p, KeyMoment.Type.ANSWER_WRONG)};
        }
        view.showSummary(game.isGameOver() ? order.get(0).name() + " wins!" : "Match so far", table);
        view.setCaption("Summary");
    }

    private String count(Player p, KeyMoment.Type type) {
        return String.valueOf(replay.keyMoments().stream()
                .filter(m -> m.type() == type && m.player() == p.color()).count());
    }
}
