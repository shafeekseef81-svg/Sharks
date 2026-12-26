package View;

import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.Arrays;
import java.util.Collections;
import java.util.Random;
import javax.swing.AbstractAction;
import javax.swing.KeyStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import Model.CourseNotes;
import Model.Question;
import Model.QuestionResult;
import View.components.BugHunt;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.Icons;
import View.components.ModalOverlay;
import View.components.Theme;
import View.components.UiKit;

/**
 * The card that asks one educational question and then shows how it went (SRS FR-34, FR-35, FR-36; NFR-05).
 * Task T2-11, owner: Mohamed Zereny.
 *
 * <p><b>What it does.</b> It shows the level of the square, whose turn it is, the question and its four
 * answers (FR-34). The player clicks one answer; the card then shows whether that was right, which answer was
 * the right one, and how far the piece moves because of it (FR-36). A <i>Continue</i> button hands the result
 * back to the caller.
 *
 * <p><b>What it does not do (MVC, NFR-08).</b> It does not know which answer is correct, it does not work out
 * how far the piece moves, and it moves nothing. Judging the answer is {@link Model.QuestionFactory#judge}
 * in the Model, which the caller passes in as a {@link Judge}; this card only displays the
 * {@link QuestionResult} it gets back. Carrying the movement out is the effect queue of T2-10, and the turn is
 * T2-13.
 *
 * <p><b>Answering nothing (Product Owner decision D3, approved 21/11/2026).</b> Beside the four answers the
 * card shows an explicit <b>No Answer</b> button, styled {@code SECONDARY} so that it is visible on the
 * white card and shows a visible keyboard focus ring. It submits {@link QuestionResult#NO_ANSWER} through the
 * same {@link Judge} as every other answer, so FR-35 - not answering counts as a wrong answer, and the piece
 * moves backward by the level of the question - is decided by the Model and never by this class. There is
 * deliberately <b>no timer</b>, and closing the card is not an answer: only pressing this button is.
 *
 * <p><b>One answer only.</b> The first click wins. Every answer button and the No Answer button are disabled
 * as soon as one is pressed,
 * and {@link #submit(int)} refuses a second call, so a double click or a stray key cannot answer twice or
 * judge the same question again (FR-37 counts a question as asked once).
 *
 * <p>Built to be shown inside a {@link View.components.ModalOverlay}, like {@link ConfirmDialog}. No window of
 * its own is created, so it can also be laid out in a headless test.
 */
public class QuestionDialog extends CustomPanel {

    /** Width of the card in pixels. */
    private static final int CARD_WIDTH = 620;

    /** Name of this card, for tests and for {@code findByName} lookups. */
    public static final String NAME = "dialog.question";

    /** Name prefix of the four answer buttons: {@code question.answer.0} to {@code question.answer.3}. */
    public static final String ANSWER_NAME = "question.answer.";

    /** Name of the button that closes the card after the answer was shown. */
    public static final String CONTINUE_NAME = "question.continue";

    /**
     * Name of the button that answers nothing (Product Owner decision D3, approved 21/11/2026). FR-35 counts
     * not answering as a wrong answer, so this submits {@link QuestionResult#NO_ANSWER} to the Model rule
     * exactly as an answer button submits its own index.
     */
    public static final String NO_ANSWER_NAME = "question.noAnswer";

    /**
     * Turns the player's choice into the result of the question. Implemented in the Model by
     * {@link Model.QuestionFactory#judge(Question, int)}; the caller passes it in so that no rule lives in
     * the view.
     */
    public interface Judge {

        /**
         * @param chosenIndex the answer the player clicked, 0 to 3, or {@link QuestionResult#NO_ANSWER}
         * @return what came of it (FR-35, FR-36)
         */
        QuestionResult judge(int chosenIndex);
    }

    private final Question question;
    private final Judge judge;
    private final Consumer<QuestionResult> onContinue;
    /** Indexed by the stored answer index, not by where the answer is shown. */
    private final List<CustomButton> answers = new ArrayList<>();
    /** Bonus B4: {@code order[p]} is the stored answer shown at position p. */
    private final int[] order;
    private final JPanel feedback = new JPanel();
    private final CustomButton continueButton = new CustomButton("Continue", CustomButton.Variant.PRIMARY);
    private final CustomButton noAnswerButton = new CustomButton("No Answer", CustomButton.Variant.SECONDARY);
    private final JPanel noAnswerRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
    private QuestionResult result;
    private boolean continued;

    /**
     * @param question the question to ask, from the factory of T2-08 (FR-34)
     * @param playerName the name of the player who answers; FR-34 gives the answer to the active player
     * @param judge the Model rule that judges the answer
     * @param onContinue called once, with the result, when the player closes the card
     * @throws NullPointerException if an argument is null
     */
    public QuestionDialog(Question question, String playerName, Judge judge,
                          Consumer<QuestionResult> onContinue) {
        this(question, playerName, judge, onContinue, randomOrder(new Random()));
    }

    /**
     * Bonus B4: a card that shows the answers in {@code order}. Position {@code p} shows stored answer
     * {@code order[p]} with the letter {@code 'A' + p}; choosing it submits the stored index {@code order[p]}, so
     * the Model, the History and the statistics see exactly what they saw before. Tests pass a fixed order.
     *
     * @param order a permutation of 0..3
     * @throws IllegalArgumentException if {@code order} is not a permutation of 0..3
     */
    QuestionDialog(Question question, String playerName, Judge judge, Consumer<QuestionResult> onContinue,
                   int[] order) {
        super(new BorderLayout(0, 8), Style.CARD);
        this.order = checkedOrder(order);
        this.question = Objects.requireNonNull(question, "question");
        this.judge = Objects.requireNonNull(judge, "judge");
        this.onContinue = Objects.requireNonNull(onContinue, "onContinue");
        Objects.requireNonNull(playerName, "playerName");
        setPadding(16, 26, 14, 26);
        setName(NAME);

        add(header(playerName), BorderLayout.NORTH);
        add(body(), BorderLayout.CENTER);
        add(footer(), BorderLayout.SOUTH);
    }

    /** The crest takes the level's colour, then the verdict's. */
    @Override
    protected void paintComponent(java.awt.Graphics g) {
        super.paintComponent(g);
        View.components.CardCrest.paint(g, getSize(), getInsets().left - 26, result == null
                ? Theme.level(question.level()) : result.correct() ? Theme.SUCCESS : Theme.DANGER);
    }

    private JPanel header(String playerName) {
        JPanel row = new JPanel(new BorderLayout(14, 0));
        row.setOpaque(false);
        row.add(new ConfirmDialog.IconBadge(Icons.Type.QUESTION, Theme.level(question.level())),
                BorderLayout.WEST);

        JPanel texts = new JPanel();
        texts.setOpaque(false);
        texts.setLayout(new BoxLayout(texts, BoxLayout.Y_AXIS));
        texts.add(UiKit.label("Question square", Theme.font(Font.BOLD, 19f), Theme.TEXT));
        texts.add(UiKit.vgap(3));
        JPanel tags = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        tags.setOpaque(false);
        tags.setAlignmentX(LEFT_ALIGNMENT);        // like the two lines around it, or the column zigzags
        JLabel level = UiKit.pill(question.level().label(), Theme.level(question.level()), Color.WHITE);
        level.setName("question.level");
        tags.add(level);
        JLabel steps = UiKit.label(question.steps() + (question.steps() == 1 ? " step" : " steps") + " at stake",
                Theme.font(Font.PLAIN, 13.5f), Theme.TEXT_MUTED);
        steps.setName("question.steps");
        steps.setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 0));
        tags.add(steps);
        texts.add(tags);
        texts.add(UiKit.vgap(3));
        JLabel turn = UiKit.label(UiKit.ltr(playerName + " answers"),
                Theme.font(Font.PLAIN, 14f), Theme.TEXT_MUTED);
        turn.setName("question.player");
        texts.add(turn);
        row.add(texts, BorderLayout.CENTER);
        return row;
    }

    private JPanel body() {
        JPanel column = new JPanel();
        column.setOpaque(false);
        column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));

        JLabel text = UiKit.wrap(question.text(), CARD_WIDTH - 60, Theme.font(Font.BOLD, 16f), Theme.TEXT);
        text.setName("question.text");
        column.add(text);
        column.add(UiKit.vgap(10));

        // Each answer is as tall as its own text: one long answer must not make all four tall (B18: the answered
        // card has to fit the smallest window).
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setName("question.answers");
        CustomButton[] shown = new CustomButton[Question.ANSWER_COUNT];
        for (int i = 0; i < Question.ANSWER_COUNT; i++) {
            final int index = i;
            int position = positionOf(i);
            // B4: the letter belongs to the position, the name and the submitted index to the stored answer.
            CustomButton button = new CustomButton((char) ('A' + position) + ".  " + question.answer(i),
                    CustomButton.Variant.SECONDARY);
            button.getAccessibleContext().setAccessibleName("Answer " + (char) ('A' + position) + ": "
                    + question.answer(i));
            button.setName(ANSWER_NAME + i);
            button.setHorizontalAlignment(javax.swing.SwingConstants.LEFT);
            button.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));   // four of them have to fit
            // An answer wider than the card breaks into lines, like the question text above it (FR-34). Without
            // this, the correct answer of Q-036 ran past the button's right edge and could not be read.
            Insets padding = button.getInsets();
            button.setWrapWidth(CARD_WIDTH - 60 - padding.left - padding.right);
            button.addActionListener(e -> submit(index));
            answers.add(button);
            shown[position] = button;
        }
        GridBagConstraints row = new GridBagConstraints();
        row.gridx = 0;
        row.weightx = 1;
        row.fill = GridBagConstraints.HORIZONTAL;
        for (CustomButton button : shown) {
            grid.add(button, row);
            row.insets = new Insets(8, 0, 0, 0);
        }
        bindAnswerKeys();
        // Every row of the column is left-aligned like the question text: in a BoxLayout, a centred row next to a
        // left-aligned one shifts the text right and cuts its lines off (the card has a fixed width).
        grid.setAlignmentX(LEFT_ALIGNMENT);
        column.add(grid);

        // D3: an explicit way to answer nothing. FR-35 counts it as a wrong answer, and the Model decides
        // that - this button only submits QuestionResult.NO_ANSWER, exactly as an answer button submits its
        // own index. It is a JButton, so Tab reaches it and Space presses it. Enter does NOT: the button's
        // only key binding is SPACE (WHEN_FOCUSED), it is not the root pane's default button, and no Enter
        // binding is added here, because no requirement asks for one.
        //
        // SECONDARY, not GHOST. GHOST is for dark backgrounds: it paints no fill, white text
        // (Theme.TEXT_ON_DARK), a white border and a white focus ring, so on this white card
        // (Theme.SURFACE) the whole button was invisible - present, focusable and working, but unpaintable
        // to the eye. SECONDARY paints a white fill with a Theme.BORDER outline, Theme.TEXT label and a
        // Theme.ACCENT focus ring, all of which contrast against the card. CustomButton itself is unchanged,
        // so the dark-background GHOST button in MainMenuView keeps its styling.
        noAnswerButton.setName(NO_ANSWER_NAME);
        noAnswerButton.setToolTipText("Answer nothing. This counts as a wrong answer.");
        noAnswerButton.getAccessibleContext().setAccessibleDescription(
                "Answer nothing. This counts as a wrong answer and moves the piece backward.");
        noAnswerButton.addActionListener(e -> submit(QuestionResult.NO_ANSWER));
        noAnswerRow.setOpaque(false);
        noAnswerRow.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        noAnswerRow.add(noAnswerButton);
        noAnswerRow.setAlignmentX(LEFT_ALIGNMENT);
        column.add(noAnswerRow);

        feedback.setOpaque(false);
        feedback.setLayout(new BoxLayout(feedback, BoxLayout.Y_AXIS));
        feedback.setName("question.feedback");
        feedback.setVisible(false);
        column.add(UiKit.vgap(8));
        column.add(feedback);
        return column;
    }

    private JPanel footer() {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        row.setOpaque(false);
        continueButton.setName(CONTINUE_NAME);
        continueButton.setVisible(false);
        continueButton.addActionListener(e -> {
            if (result != null && !continued) {
                continued = true;
                continueButton.setEnabled(false);
                onContinue.accept(result);
            }
        });
        row.add(continueButton);
        return row;
    }

    /**
     * Answers the question, as clicking an answer button does. A controller may call it with
     * {@link QuestionResult#NO_ANSWER} when the player does not answer, which FR-35 counts as a wrong answer.
     *
     * <p>The first call wins: later calls are ignored, so the question is never judged twice.
     *
     * @param chosenIndex the answer, 0 to 3, or {@link QuestionResult#NO_ANSWER}
     * @throws IllegalStateException if the Model rule returned no result
     */
    public void submit(int chosenIndex) {
        if (result != null) {
            return;
        }
        QuestionResult judged = judge.judge(chosenIndex);
        if (judged == null) {
            throw new IllegalStateException("The Model judged " + question.id() + " as nothing");
        }
        result = judged;
        View.components.VisualEvents.fire(judged.correct() ? View.components.VisualEvents.Type.ANSWER_CORRECT
                : View.components.VisualEvents.Type.ANSWER_WRONG);
        for (CustomButton button : answers) {
            button.setEnabled(false);
        }
        noAnswerButton.setEnabled(false);          // D3: no second submission, by any route
        noAnswerRow.setVisible(false);             // B18: it has nothing left to do, and the room is needed
        showFeedback(chosenIndex, judged);
        continueButton.setVisible(true);
        continueButton.setText(judged.correct() ? "Great, continue" : "Continue");
        revalidate();
        repaint();
        ModalOverlay.fit(this);
    }

    private void showFeedback(int chosenIndex, QuestionResult judged) {
        View.components.Sfx.play(judged.correct() ? View.components.Sfx.Sound.CORRECT : View.components.Sfx.Sound.WRONG);
        Color accent = judged.correct() ? Theme.SUCCESS_STRONG : Theme.DANGER_STRONG;
        if (chosenIndex >= 0 && chosenIndex < answers.size()) {
            mark(chosenIndex, judged.correct(), judged.correct() ? "your answer, correct" : "your answer, not correct");
        }
        if (!judged.correct()) {
            mark(question.correctIndex(), true, "the correct answer");
        }

        JLabel verdict = UiKit.label(judged.correct() ? "Correct!" : "Not correct",
                Theme.font(Font.BOLD, 16f), accent);
        verdict.setIcon(Icons.get(judged.correct() ? Icons.Type.CHECK : Icons.Type.CROSS, 17, accent));
        verdict.setIconTextGap(8);
        verdict.setName("question.verdict");
        BugHunt hunt = new BugHunt(judged.correct());              // B18: the shark eats the bug, or it gets away
        hunt.setName("question.bugHunt");
        JPanel verdictRow = new JPanel(new BorderLayout(10, 0));
        verdictRow.setOpaque(false);
        verdictRow.add(verdict, BorderLayout.WEST);
        verdictRow.add(hunt, BorderLayout.EAST);
        verdictRow.setAlignmentX(LEFT_ALIGNMENT);
        feedback.add(verdictRow);
        hunt.play();

        feedback.add(UiKit.vgap(5));
        JLabel correct = UiKit.wrap("The correct answer is: " + judged.correctAnswer(),
                CARD_WIDTH - 60, Theme.font(Font.PLAIN, 14f), Theme.TEXT);
        correct.setName("question.correctAnswer");
        feedback.add(correct);

        feedback.add(UiKit.vgap(4));
        int steps = judged.steps();
        JLabel movement = UiKit.wrap(movementText(steps), CARD_WIDTH - 60,
                Theme.font(Font.PLAIN, 14f), Theme.TEXT_MUTED);
        movement.setName("question.movement");
        feedback.add(movement);
        CourseNotes.of(question).ifPresent(note -> {               // B18: why the right answer is right
            feedback.add(UiKit.vgap(8));
            JLabel why = UiKit.wrap("Why: " + note.why(), CARD_WIDTH - 60, Theme.font(Font.PLAIN, 13.5f),
                    Theme.TEXT);
            why.setName("question.why");
            feedback.add(why);
        });
        feedback.setVisible(true);
    }

    /** Colours the button of a stored answer and tells a screen reader what the colour means. */
    private void mark(int stored, boolean right, String meaning) {
        CustomButton button = answers.get(stored);
        button.setVerdict(right);
        button.getAccessibleContext().setAccessibleName(
                button.getAccessibleContext().getAccessibleName() + " - " + meaning);
    }

    /** Reads the signed steps the Model produced; it does not work them out. */
    private static String movementText(int steps) {
        int size = Math.abs(steps);
        String squares = size == 1 ? "square" : "squares";
        return steps > 0
                ? "The shark ate the bug! Your piece moves " + size + " " + squares + " forward."
                : "The bug got away. Your piece moves " + size + " " + squares + " backward.";
    }

    /** @return the result of the question, or null while it has not been answered */
    /**
     * Bonus B4: A-D and 1-4 (also on the number pad) choose the answer shown at that position. The keys are
     * bound on this card for {@code WHEN_ANCESTOR_OF_FOCUSED_COMPONENT}, so they act only while the focus is
     * inside the card - never in another dialog or window - and they go through {@link #submit}, which accepts
     * only the first answer. Enter stays unbound (D3).
     */
    private void bindAnswerKeys() {
        int[][] keys = {
                {KeyEvent.VK_A, KeyEvent.VK_1, KeyEvent.VK_NUMPAD1},
                {KeyEvent.VK_B, KeyEvent.VK_2, KeyEvent.VK_NUMPAD2},
                {KeyEvent.VK_C, KeyEvent.VK_3, KeyEvent.VK_NUMPAD3},
                {KeyEvent.VK_D, KeyEvent.VK_4, KeyEvent.VK_NUMPAD4}};
        for (int position = 0; position < keys.length; position++) {
            final int stored = order[position];
            String name = "answer.position." + position;
            for (int key : keys[position]) {
                getInputMap(WHEN_ANCESTOR_OF_FOCUSED_COMPONENT).put(KeyStroke.getKeyStroke(key, 0), name);
            }
            getActionMap().put(name, new AbstractAction() {
                @Override
                public void actionPerformed(ActionEvent e) {
                    if (result == null && answers.get(stored).isEnabled()) {
                        submit(stored);
                    }
                }
            });
        }
    }

    /** @return a uniformly random order of the four answers (bonus B4) */
    static int[] randomOrder(Random random) {
        List<Integer> list = new ArrayList<>(List.of(0, 1, 2, 3));
        Collections.shuffle(list, random);
        return list.stream().mapToInt(Integer::intValue).toArray();
    }

    private static int[] checkedOrder(int[] order) {
        Objects.requireNonNull(order, "order");
        int[] copy = order.clone();
        boolean[] seen = new boolean[Question.ANSWER_COUNT];
        if (copy.length != Question.ANSWER_COUNT) {
            throw new IllegalArgumentException("An order needs " + Question.ANSWER_COUNT + " positions");
        }
        for (int stored : copy) {
            if (stored < 0 || stored >= seen.length || seen[stored]) {
                throw new IllegalArgumentException("Not a permutation of 0-3: " + Arrays.toString(copy));
            }
            seen[stored] = true;
        }
        return copy;
    }

    private int positionOf(int stored) {
        for (int p = 0; p < order.length; p++) {
            if (order[p] == stored) {
                return p;
            }
        }
        throw new IllegalStateException();
    }

    /** @return the stored answer shown at each position, A to D (bonus B4) */
    int[] displayOrder() {
        return order.clone();
    }

    public QuestionResult result() {
        return result;
    }

    /** @return true once the question has been answered, so it cannot be answered again */
    public boolean answered() {
        return result != null;
    }

    /** @return the question this card asks */
    public Question question() {
        return question;
    }

    /**
     * @param index 0 to 3
     * @return the button of that answer, for tests and for keyboard shortcuts
     */
    public CustomButton answerButton(int index) {
        return answers.get(index);
    }

    /**
     * @return the button that answers nothing (D3); it submits {@link QuestionResult#NO_ANSWER} and is
     *         disabled once the question has been answered
     */
    public CustomButton noAnswerButton() {
        return noAnswerButton;
    }

    /** @return the button that closes the card; it is hidden until the question has been answered */
    public CustomButton continueButton() {
        return continueButton;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(CARD_WIDTH, super.getPreferredSize().height);
    }
}
