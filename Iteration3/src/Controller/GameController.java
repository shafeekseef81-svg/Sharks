package Controller;

import java.io.IOException;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import javax.swing.Timer;

import Model.Cell;
import Model.DiceRoll;
import Model.EffectQueue;
import Model.GameClock;
import Model.GameEvent;
import Model.GameModel;
import Model.GameSettings;
import Model.HistoryStore;
import Model.MatchRecord;
import Model.MatchRecorder;
import Model.Move;
import Model.MoveResult;
import Model.Piece;
import Model.Player;
import Model.SquareType;
import Model.TurnPhase;
import View.GameBoardView;
import View.GameBoardView.StatusKind;
import View.PauseMenu;
import View.QuestionDialog;
import View.SurpriseDialog;
import View.audio.AudioDirector;
import View.audio.AudioSettingsPanel;
import View.components.Animations;
import View.components.BoardComponent;
import View.components.Icons;
import View.components.ModalOverlay;
import View.components.VisualEvents;
import View.components.Theme;

/**
 * Connects the game board screen to the game model (task N02, integration). It calls the model, runs the dice
 * and piece animations in order, and shows the model's messages. It contains no game rules: legal moves,
 * extra rolls, the rule of 6, captures, finishing and ranking are all decided in the {@code Model} package
 * (NFR-08). The model also ends turns by itself and reports it with {@link GameEvent.Type#TURN_PASSED}.
 *
 * <p><b>Pause (bonus B13).</b> Esc or the pause button opens {@link PauseMenu} over the board, stops the game
 * clock and its display, and the paused time is not counted (so the duration in the game history is the time
 * played). A pause is opened only when nothing is moving: asked for during a roll or a move, it opens as soon
 * as the move is over; asked for while a question or another card is open, it is ignored. While paused, the
 * overlay blocks the board, and rolling and moving are refused here as well.
 *
 * <p><b>Sound (bonus B22).</b> The controller reports the parts of the game to the {@link AudioDirector}: a
 * question card, the final stretch and the pause. Where it tells the board to show a moment that had no sound
 * before, it also announces that moment through {@link VisualEvents}: a new turn, the tail striking the dice,
 * the dice landing, a 6 or a multiplying special die, a Double Block and a protection square. The audio system
 * gives each moment its sound. The B8 sounds of the animations ({@code Sfx}) stay with the board.
 *
 * <p>Owner: Rakan Ziyan. All methods run on the Swing event thread.
 */
public final class GameController {

    /** Pause that lets the players read a "turn passes" message before the next turn starts. */
    static final int PASS_DELAY_MS = 1800;
    /** Pause after the last move before the results screen. */
    static final int GAME_OVER_DELAY_MS = 1000;

    private final NavigationController nav;
    private GameModel model;
    /** B17: records the running game for Match Replay; null if the game has no seed to replay from. */
    private MatchRecorder recorder;
    private GameBoardView view;
    private Timer clockTimer;
    /** True while the dice or a piece are animated, so clicks and rolls are ignored (FR-15, FR-20). */
    private boolean busy;
    /** Message of the last {@link GameEvent.Type#TURN_PASSED} event (FR-22, FR-23), or null. */
    private String passMessage;
    /** Players passed over by the surprise "skip the next turn" (Q56), announced when the next turn starts. */
    private String skipNews = "";
    /** Increases with every new game, so delayed actions of an old game do nothing. */
    private int generation;
    /** Where completed games are saved (T3-02); tests replace it with a temporary file. */
    private HistoryStore history = HistoryStore.getInstance();
    /** True once the current game is in the history, so a game is saved at most once (FR-63). */
    private boolean saved;
    /** B13: true while the pause menu is open. */
    private boolean paused;
    /** B13: a pause was asked for while the dice or a piece moved; it opens when the move is over. */
    private boolean pauseWanted;
    /** B13: the overlay of the pause menu while it is open. */
    private ModalOverlay pauseOverlay;
    /** B22: the music, ambience and moments of the game. */
    private final AudioDirector audio = AudioDirector.shared();
    /** B22: whose turn was last announced, so "roll again" announces no new turn. */
    private Player soundedTurn;

    /** @param nav the navigation controller (screens and dialogs) */
    public GameController(NavigationController nav) {
        this.nav = nav;
    }

    /**
     * Creates a new game and its board screen. The settings are already validated (FR-08) and cannot change
     * from now on (FR-09).
     *
     * @param settings validated settings
     * @param random   random source for the board and the dice
     * @return the board screen of the new game
     */
    public GameBoardView newGame(GameSettings settings, Random random) {
        return newGame(settings, random, Model.QuestionBank.ofCourseQuestions());
    }

    /** Starts a game that asks the questions of {@code bank} (the database's, T3-01). */
    public GameBoardView newGame(GameSettings settings, Random random, Model.QuestionBank bank) {
        return open(new GameModel(settings, random, bank), null);
    }

    /** B17: as above, from a seed, so that the finished match can be replayed. */
    GameBoardView newGame(GameSettings settings, long seed, Model.QuestionBank bank) {
        MatchRecorder next = new MatchRecorder(settings, seed, bank);
        return open(next.model(), next);
    }

    private GameBoardView open(GameModel game, MatchRecorder record) {
        stop();
        generation++;
        busy = false;
        passMessage = null;
        skipNews = "";
        saved = false;
        paused = false;
        pauseWanted = false;
        pauseOverlay = null;
        soundedTurn = null;
        audio.paused(false);
        model = game;
        recorder = record;
        view = new GameBoardView();
        view.setActions(this::roll, () -> nav.confirmLeaveGame(nav::showMainMenu));
        view.setPauseAction(this::togglePause);
        view.board().setPieceListener(this::pieceSelected);
        view.bind(model);
        ChatController.attach(model, view);     // bonus B11: the players' chat; it never changes the game
        model.addListener(this::onModelEvent);
        model.clock().start();
        clockTimer = new Timer(1000, e -> showClock());
        clockTimer.start();
        showClock();
        startTurn();
        return view;
    }

    /** Stops the running game: the clock and any pending delayed action. */
    public void stop() {
        generation++;
        paused = false;
        pauseWanted = false;
        pauseOverlay = null;
        audio.paused(false);
        audio.questionClosed();
        stopClock();
    }

    // ------------------------------------------------------------------ pause (bonus B13)

    /**
     * Esc or the pause button: pauses the game, or resumes it when the pause menu is the card on top. Esc on
     * another card (a question, a confirmation) is left to that card. During a move the pause waits until the
     * move is over; a second Esc before that cancels it.
     */
    void togglePause() {
        if (model == null || view == null || model.isGameOver()) {
            return;
        }
        if (paused) {
            if (ModalOverlay.top() == pauseOverlay) {
                resume();
            }
            return;
        }
        if (ModalOverlay.openCount() > 0) {
            return;
        }
        if (busy) {
            pauseWanted = !pauseWanted;
            return;
        }
        pause();
    }

    /** Opens the pause menu and stops the game clock (B13). */
    private void pause() {
        pauseWanted = false;
        paused = true;
        model.clock().pause();
        if (clockTimer != null) {
            clockTimer.stop();
        }
        showClock();
        String elapsed = GameClock.format(model.clock().elapsedMillis());
        PauseMenu menu = new PauseMenu(elapsed, this::resume, this::showRules,
                () -> nav.confirmLeaveGame(nav::showMainMenu));
        menu.setSoundSettingsAction(this::showSoundSettings);
        pauseOverlay = nav.overlay(menu);
        pauseOverlay.setOnEscape(this::resume);
        audio.paused(true);
    }

    /** Closes the pause menu and lets the clock count on from where it stopped (B13). */
    void resume() {
        if (!paused) {
            return;
        }
        paused = false;
        ModalOverlay overlay = pauseOverlay;
        pauseOverlay = null;
        if (overlay != null) {
            overlay.close();
        }
        model.clock().resume();
        if (clockTimer != null) {
            clockTimer.start();
        }
        showClock();
        view.syncSound();
        audio.paused(false);
    }

    /** The rules of B12 over the paused game; Back or Esc returns to the pause menu. */
    private void showRules() {
        ModalOverlay[] holder = new ModalOverlay[1];
        holder[0] = nav.overlay(PauseMenu.rulesCard(() -> holder[0].close()));
        holder[0].setOnEscape(() -> holder[0].close());
    }

    /** B22: the volume sliders over the paused game; Back or Esc returns to the pause menu. */
    private void showSoundSettings() {
        ModalOverlay[] holder = new ModalOverlay[1];
        holder[0] = nav.overlay(AudioSettingsPanel.card(audio, () -> holder[0].close()));
        holder[0].setOnEscape(() -> holder[0].close());
    }

    /** Called whenever the game waits for the player again: opens a pause asked for during a move. */
    private void idle() {
        if (pauseWanted && !busy && !paused && !model.isGameOver() && ModalOverlay.openCount() == 0) {
            pause();
        }
    }

    /** @return {@code true} while the pause menu is open (B13) */
    boolean isPaused() {
        return paused;
    }

    /** Stops the game time and its display, without cancelling pending actions. */
    private void stopClock() {
        if (clockTimer != null) {
            clockTimer.stop();
            clockTimer = null;
        }
        if (model != null) {
            model.clock().stop();
        }
    }

    private void onModelEvent(GameEvent event) {
        if (event.type() == GameEvent.Type.TURN_PASSED) {
            passMessage = event.message();
        }
        if (event.type() == GameEvent.Type.TURN_SKIPPED) {
            skipNews += event.message() + " "; // shown when the next turn starts (Q56)
        }
        view.refresh();
    }

    private void showClock() {
        if (model != null && view != null) {
            view.setElapsed(GameClock.format(model.clock().elapsedMillis()));
        }
    }

    // ------------------------------------------------------------------ roll (FR-15..FR-17, FR-21..FR-23)

    /** Roll button or Space key (FR-15). Ignored while busy, after the game, or while a move must be chosen. */
    void roll() {
        if (busy || paused || model.isGameOver() || !model.legalMoves().isEmpty()) {
            return;
        }
        busy = true;
        view.setControls(false, true);
        VisualEvents.fire(VisualEvents.Event.TAIL_STRIKE); // B22: the roll begins; the dice add their tumble (B8)
        Player roller = model.currentPlayer();
        passMessage = null;
        DiceRoll roll = recorder == null ? model.roll() : recorder.roll(); // every level has its dice since T2-04
        int game = generation;
        view.regularDie().roll(roll.regular(), () -> {
            if (game == generation) {
                afterRoll(roller, roll);
            }
        });
    }

    private void afterRoll(Player roller, DiceRoll roll) {
        view.showRoll(roll);
        announceRoll(roll);
        if (passMessage != null) {
            // The model already ended the turn: a cancelled third 6 (FR-22) or no legal move (FR-23).
            if (roll.cancelled()) {
                view.board().showBanner("Roll cancelled", Theme.WARNING);
            }
            view.setStatus(passMessage + " Next: " + model.currentPlayer().name() + ".", StatusKind.WARNING);
            later(PASS_DELAY_MS, this::startTurn);
            return;
        }
        Map<Piece, Move> moves = model.legalMoves();
        if (moves.isEmpty()) {
            // A 6 without a legal move still gives another roll (FR-21).
            busy = false;
            view.setControls(true, true);
            view.setStatus(noMoveStatus(roller.name(), roll), StatusKind.WARNING);
            idle();
            return;
        }
        Map<Piece, Integer> targets = new LinkedHashMap<>();
        for (Map.Entry<Piece, Move> e : moves.entrySet()) {
            targets.put(e.getKey(), e.getValue().targetProgress());
        }
        view.board().setTargets(targets);
        view.board().setInteractive(true);
        busy = false;
        boolean canExit = targets.keySet().stream().anyMatch(Piece::inCastle);
        view.setStatus(roller.name() + (canExit
                ? ": you rolled a 6. Click a glowing piece: bring one out, or move one on the board."
                : ": click a glowing piece to move it."), StatusKind.INFO);
        idle();
    }

    /**
     * The status when nothing can move and the player rolls again: after a 6 (FR-21), or because an extra roll is
     * still due (Q27). A surprise roll does not count for the rule of 6, so it is never called a 6.
     */
    static String noMoveStatus(String player, DiceRoll roll) {
        boolean six = roll.regular() == 6 && !roll.surpriseRoll();
        return player + ": no piece can move, but you " + (six ? "rolled a 6" : "have another roll") + ". Roll again!";
    }

    // ------------------------------------------------------------------ move (FR-20, FR-24, FR-26, FR-31)

    /** A highlighted piece was clicked (FR-20, FR-24). Pieces without a legal move are ignored. */
    void pieceSelected(Piece piece) {
        if (busy || paused || model.isGameOver() || !model.legalMoves().containsKey(piece)) {
            return;
        }
        busy = true;
        BoardComponent board = view.board();
        board.clearTargets();
        board.setInteractive(false);
        Player mover = model.currentPlayer();
        MoveResult result = recorder == null ? model.move(piece) : recorder.move(piece);
        int game = generation;
        animate(result, () -> {
            if (game == generation) {
                afterMove(mover, result);
            }
        });
    }

    private void animate(MoveResult r, Runnable done) {
        BoardComponent board = view.board();
        Piece p = r.piece();
        for (MoveResult.Capture c : r.captures()) {
            board.holdPiece(c.piece(), board.cellCenter(c.from()));
        }
        Runnable afterMain = () -> animateCaptures(r, done);
        switch (r.kind()) {
            case STEPS -> board.animateAlong(p, r.cells(), afterMain);
            case EXIT_CASTLE -> board.animateJump(p, board.castleSpot(p), board.cellCenter(r.cells().get(0)),
                    afterMain);
            case TO_CASTLE -> board.animateJump(p, board.cellCenter(r.fromCell()), board.castleSpot(p), afterMain);
            case TO_FINISH -> board.animateJump(p, board.cellCenter(r.fromCell()), board.finishSpot(p), afterMain);
            default -> afterMain.run();
        }
    }

    private void animateCaptures(MoveResult r, Runnable done) {
        if (r.captures().isEmpty()) {
            done.run();
            return;
        }
        BoardComponent board = view.board();
        int[] left = {r.captures().size()};
        for (MoveResult.Capture c : r.captures()) {
            board.animateJump(c.piece(), board.cellCenter(c.from()), board.castleSpot(c.piece()), () -> {
                if (--left[0] == 0) {
                    done.run();
                }
            });
        }
    }

    /**
     * B22: the dice have come to rest and show their values. A special die that multiplies the move (value 3 or
     * more: x2 and up, FR-17) or a regular 6 is announced too, one of them only. A cancelled third 6 is no reward.
     */
    private void announceRoll(DiceRoll roll) {
        VisualEvents.fire(VisualEvents.Event.DICE_LANDED);
        if (roll.cancelled()) {
            return;
        }
        if (roll.hasSpecial() && roll.special() >= 3) {
            VisualEvents.fire(VisualEvents.Event.SPECIAL_DIE);
        } else if (roll.regular() == 6) {
            VisualEvents.fire(VisualEvents.Event.SIX_ROLLED);
        }
    }

    /**
     * B22: a piece that stopped next to a piece of its own colour (a Double Block, FR-28), or else on a protection
     * square, is announced; one of them only.
     */
    private void announceLanding(MoveResult r) {
        Piece piece = r.piece();
        if (!piece.onBoard() || r.kind() == MoveResult.Kind.NONE || r.kind() == MoveResult.Kind.TO_CASTLE) {
            return;
        }
        Cell at = model.board().cellAt(piece.color(), piece.progress());
        long together = model.playerOf(piece.color()).pieces().stream()
                .filter(Piece::onBoard)
                .filter(p -> model.board().cellAt(p.color(), p.progress()).equals(at))
                .count();
        if (together >= 2) {
            VisualEvents.fire(VisualEvents.Event.DOUBLE_BLOCK);
        } else if (r.landedOn() != null && r.landedOn().type() == SquareType.PROTECTION) {
            VisualEvents.fire(VisualEvents.Event.PROTECTION);
        }
    }

    /** B22: one player needs one more piece to win (three home, one still out): the final stretch music. */
    private void checkFinalStretch() {
        for (Player p : model.players()) {
            if (!p.allFinished() && p.finishedCount() == Player.PIECES_PER_PLAYER - 1) {
                audio.finalStretch();
                return;
            }
        }
    }

    /**
     * After a dice move or an effect move ({@code r} is null when an effect moved no piece): the end of the game,
     * the next special square (T2-10), another roll, or the next turn.
     */
    private void afterMove(Player mover, MoveResult r) {
        view.refresh();
        // The piece's owner made the capture or the finish; after an effect it may be an opponent (FR-42).
        String news = r == null ? "" : announce(model.playerOf(r.piece().color()), r);
        if ((r != null && r.gameOver()) || model.isGameOver()) {
            view.setStatus(news + "Game over!", StatusKind.SUCCESS);
            gameOver();
            return;
        }
        if (r != null) {
            announceLanding(r);
        }
        checkFinalStretch();
        if (model.phase() == TurnPhase.RESOLVING) {
            resolveEffect(mover, news);
            return;
        }
        if (model.currentPlayer() == mover) {
            // Same player again: the move was made with a 6 (FR-21), or a surprise gave an extra roll (Q27).
            DiceRoll last = model.lastRoll();
            boolean six = last != null && last.regular() == 6 && !last.surpriseRoll();
            view.board().showBanner("Roll again!", Theme.player(mover.color()));
            startTurn(news + mover.name() + (six ? " rolled a 6: roll again!" : " has an extra roll: roll again!"),
                    StatusKind.SUCCESS);
        } else {
            startTurn(news, news.isEmpty() ? StatusKind.INFO : StatusKind.SUCCESS);
        }
    }

    // ------------------------------------------------------------------ special squares (T2-10, T2-11)

    /**
     * Shows the card of the waiting question or surprise square over the board (FR-34, FR-39, NFR-05). The active
     * player answers or chooses, whoever owns the piece that reached the square (FR-34, FR-40). The card has no
     * Escape action, so the turn cannot go on before the square is resolved.
     */
    private void resolveEffect(Player turnPlayer, String news) {
        busy = true;
        // The card is a break in the game already: a pause asked for during the move is dropped here instead
        // of opening after the card and its move (Mohamed's review on #192). Esc again pauses after the card.
        pauseWanted = false;
        view.board().clearTargets();
        view.board().setInteractive(false);
        view.setControls(false, true);
        EffectQueue.Activation waiting = model.pendingEffect();
        String active = model.currentPlayer().name();
        ModalOverlay[] holder = new ModalOverlay[1];
        if (waiting.square().type() == SquareType.QUESTION) {
            view.setStatus(news + active + " answers a question.", StatusKind.INFO);
            QuestionDialog card = new QuestionDialog(model.pendingQuestion(), active, model::judgeAnswer,
                    result -> {
                        holder[0].close();
                        audio.questionClosed();
                        afterEffect(turnPlayer, recorder == null ? model.applyAnswer(result)
                                : recorder.applyAnswer(result));
                    });
            holder[0] = nav.overlay(card);
            audio.questionOpened();
        } else {
            view.setStatus(news + "Surprise for " + active + "!", StatusKind.INFO);
            SurpriseDialog card = new SurpriseDialog(model.pendingSurprise(), color -> model.playerOf(color).name(),
                    model::resolveSurprise, result -> {
                        holder[0].close();
                        afterEffect(turnPlayer, recorder == null ? model.applySurprise(result)
                                : recorder.applySurprise(result));
                    });
            holder[0] = nav.overlay(card);
        }
    }

    /** Animates the move of an effect, if it moved a piece, then goes on as after a dice move (FR-42). */
    private void afterEffect(Player turnPlayer, MoveResult r) {
        int game = generation;
        Runnable next = () -> {
            if (game == generation) {
                afterMove(turnPlayer, r);
            }
        };
        if (r == null) {
            next.run();
        } else {
            animate(r, next);
        }
    }

    /** Banner and text for a capture or a finish; the decision itself was made by the model. */
    private String announce(Player mover, MoveResult r) {
        StringBuilder text = new StringBuilder();
        if (!r.captures().isEmpty()) {
            view.board().showBanner("Captured!", Theme.DANGER);
            text.append(mover.name()).append(" captured a piece; it goes back to its castle. ");
        }
        if (r.playerFinished()) {
            view.board().showBanner(mover.name() + " finished in place " + mover.rank() + "!", Theme.GOLD);
            text.append(mover.name()).append(" brought all four pieces home (place ").append(mover.rank())
                    .append("). ");
        } else if (r.pieceFinished()) {
            view.board().showBanner("Piece home!", Theme.SUCCESS);
            text.append(mover.name()).append(" brought a piece home (").append(mover.finishedCount())
                    .append("/4). ");
        }
        return text.toString();
    }

    // ------------------------------------------------------------------ turns and end of game

    private void startTurn() {
        startTurn("", StatusKind.INFO);
    }

    private void startTurn(String prefix, StatusKind kind) {
        busy = false;
        passMessage = null;
        view.board().clearTargets();
        view.board().setInteractive(false);
        view.resetDice();
        view.setControls(true, true);
        String skipped = skipNews;
        skipNews = "";
        view.setStatus(prefix + skipped + model.currentPlayer().name() + ", roll the dice.", kind);
        if (model.currentPlayer() != soundedTurn) {
            soundedTurn = model.currentPlayer();
            VisualEvents.fire(VisualEvents.Event.TURN_STARTED);
        }
        view.refresh();
        idle();
    }

    /**
     * Game over (FR-44): the clock stops and the game is saved to the history at once (FR-48, FR-63); the results
     * follow after {@link #GAME_OVER_DELAY_MS} (FR-47). Saving first means a completed game is kept even if the
     * players leave the board or close the window during that pause (review of #158). A game is saved at most
     * once. Leaving a game early never gets here, so unfinished games are not saved.
     */
    private void gameOver() {
        stopClock();
        String duration = GameClock.format(model.clock().elapsedMillis());
        String failure = saved ? null : saveToHistory(duration);
        saved = true;
        later(GAME_OVER_DELAY_MS, () -> finishGame(duration, failure));
    }

    /**
     * Shows the results (FR-47). If the save failed, a warning follows them (NFR-11).
     *
     * @param failure {@code null} if the game was saved, otherwise the reason it was not
     */
    private void finishGame(String duration, String failure) {
        stop();
        nav.showResults(model.ranking(), model.difficulty(), duration);
        if (failure != null) {
            nav.info("Game History", "The game could not be saved to the game history (" + failure + ").",
                    Icons.Type.WARNING);
        }
    }

    /** @return {@code null} when the game was saved, otherwise the reason it was not */
    private String saveToHistory(String duration) {
        List<String> names = model.ranking().stream().map(Player::name).toList();
        try {
            history.save(model.difficulty(), LocalDateTime.now(), names, duration);
            return null;
        } catch (IOException | RuntimeException e) {
            return e.getMessage() == null ? e.getClass().getSimpleName() : e.getMessage();
        }
    }

    /** Tests only: saves completed games to another history file. */
    void useHistory(HistoryStore store) {
        history = store;
    }

    /** @return where completed games are saved; the Game History screen reads the same store (T3-05) */
    HistoryStore history() {
        return history;
    }

    private void later(int delayMs, Runnable action) {
        int game = generation;
        Animations.later(delayMs, () -> {
            if (game == generation) {
                action.run();
            }
        });
    }

    /** @return B17: the record of the finished game, or {@code null} if there is none to replay */
    MatchRecord matchRecord() {
        return recorder != null && model.isGameOver() ? recorder.record() : null;
    }

    /** @return the model of the current game, or {@code null} before the first game */
    public GameModel model() {
        return model;
    }

    /** @return the board screen of the current game, or {@code null} before the first game */
    public GameBoardView view() {
        return view;
    }

    /** @return {@code true} while the dice or a piece are being animated */
    boolean isBusy() {
        return busy;
    }
}
