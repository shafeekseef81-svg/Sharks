package View;

import java.awt.BasicStroke;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.awt.KeyboardFocusManager;
import java.awt.Rectangle;
import java.awt.geom.Ellipse2D;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JToggleButton;
import javax.swing.Scrollable;
import javax.swing.SwingUtilities;

import View.components.CustomButton;
import View.components.Icons;
import View.components.ModalOverlay;
import View.components.StyledTextField;
import View.components.Theme;
import View.components.UiKit;
import View.ocean.GlassPanel;
import View.ocean.OceanButton;
import View.ocean.OceanChip;
import View.ocean.OceanField;
import View.ocean.OceanNotice;
import View.ocean.OceanScrollBarUI;
import View.ocean.OceanStyle;
import Model.Difficulty;
import Model.Question;
import Model.QuestionValidator;

/**
 * Add/edit form of a question (T3-04, FR-58, FR-59) with a message next to each field that needs fixing.
 *
 * <p>Based on Rakan's Assignment 3 prototype ({@code Assignment3_Prototype/src/view}). Changed for Iteration 3:
 * the messages come from {@link QuestionValidator}, and the lengths follow its limits.
 *
 * <p>In a window too low for the whole form, only the fields scroll: the title, the levels and the buttons stay in
 * view (NFR-23).
 */
public class QuestionFormDialog extends GlassPanel implements Scrollable {

    /** Values entered in the form. */
    public record FormData(String text, String[] answers, int correctIndex, Difficulty level) {
    }

    private static final int CARD_WIDTH = 680;
    /** Height of the question box: three lines of text and its padding. */
    private static final int TEXT_BOX_HEIGHT = 88;

    private final Map<Difficulty, OceanChip> levelChips = new EnumMap<>(Difficulty.class);
    private final JTextArea text = new JTextArea(3, 40);
    private final RoundedArea textBox;
    private final List<StyledTextField> answers = new ArrayList<>();
    private final List<CorrectDot> dots = new ArrayList<>();
    private final List<JLabel> answerErrors = new ArrayList<>();
    private final JLabel levelError = error();
    private final JLabel textError = error();
    private final JLabel correctError = error();
    private final JLabel problem = new OceanNotice(OceanNotice.Kind.PROBLEM, 13f);
    private String problemText = "";
    private final CustomButton save;
    private Difficulty level;
    private int correct = -1;

    public QuestionFormDialog(Question existing, Consumer<FormData> onSave, Runnable onCancel) {
        super(new BorderLayout(), true);
        setPadding(22, 26, 20, 26);
        setName("dialog.questionForm");

        JPanel head = new JPanel(new BorderLayout(12, 0));
        head.setOpaque(false);
        JLabel title = OceanStyle.heading(existing == null ? "Add Question" : "Edit Question " + existing.id(), 22f,
                OceanStyle.TEXT);
        head.add(title, BorderLayout.WEST);
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        chips.setOpaque(false);
        chips.add(UiKit.label("Level  ", Theme.font(Font.BOLD, 14f), OceanStyle.MUTED));
        ButtonGroup group = new ButtonGroup();
        for (Difficulty d : Difficulty.values()) {
            OceanChip chip = new OceanChip(d.label(), d);
            chip.setName("form.level." + d.name().toLowerCase());
            chip.setToolTipText("Difficulty level of the question");
            chip.addActionListener(e -> {
                level = d;
                levelError.setVisible(false);
            });
            group.add(chip);
            levelChips.put(d, chip);
            chips.add(UiKit.hgap(6));
            chips.add(chip);
        }
        head.add(chips, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);

        JPanel body = new Fields();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        levelError.setHorizontalAlignment(javax.swing.SwingConstants.RIGHT);
        levelError.setMaximumSize(new Dimension(Integer.MAX_VALUE, 24));
        body.add(left(levelError));
        body.add(UiKit.vgap(10));

        body.add(left(label("Question")));
        body.add(UiKit.vgap(5));
        text.setName("form.text");
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(Theme.font(Font.PLAIN, 15f));
        OceanField.setUp(text);
        // A text area keeps Tab for itself and would type it into the question; here it goes to the next field.
        KeyboardFocusManager keys = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        for (int id : new int[] {KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
                KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS}) {
            text.setFocusTraversalKeys(id, keys.getDefaultFocusTraversalKeys(id));
        }
        text.setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
        textBox = new RoundedArea(text);
        body.add(left(textBox));
        body.add(left(textError));
        body.add(UiKit.vgap(10));

        JPanel answersHead = new JPanel(new BorderLayout(12, 0));
        answersHead.setOpaque(false);
        answersHead.add(label("Answers"), BorderLayout.WEST);
        answersHead.add(UiKit.label("Click the circle next to the correct answer", Theme.font(Font.PLAIN, 13f),
                OceanStyle.MUTED), BorderLayout.EAST);
        body.add(left(answersHead));
        body.add(UiKit.vgap(5));
        ButtonGroup correctGroup = new ButtonGroup();
        for (int i = 0; i < 4; i++) {
            JPanel row = new JPanel(new GridBagLayout());
            row.setOpaque(false);
            GridBagConstraints c = new GridBagConstraints();
            c.insets = new Insets(0, 0, 0, 10);
            CorrectDot dot = new CorrectDot(i);
            dot.setName("form.correct." + i);
            int index = i;
            dot.addActionListener(e -> {
                correct = index;
                correctError.setVisible(false);
            });
            correctGroup.add(dot);
            dots.add(dot);
            row.add(dot, c);
            JLabel letter = UiKit.label(String.valueOf((char) ('A' + i)), Theme.font(Font.BOLD, 15f), OceanStyle.MUTED);
            row.add(letter, c);
            StyledTextField field = new OceanField.Text("Answer " + (char) ('A' + i), null);
            field.setName("form.answer." + i);
            field.setMaxLength(QuestionValidator.MAX_ANSWER);
            answers.add(field);
            c.weightx = 1;
            c.fill = GridBagConstraints.HORIZONTAL;
            c.insets = new Insets(0, 0, 0, 0);
            row.add(field, c);
            // A text field keeps scroll requests to itself, so the row is what brings it into view for Tab.
            field.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    row.scrollRectToVisible(new Rectangle(row.getSize()));
                }
            });
            body.add(left(row));
            JLabel err = error();
            err.setBorder(BorderFactory.createEmptyBorder(2, 74, 0, 0));
            answerErrors.add(err);
            body.add(left(err));
            body.add(UiKit.vgap(6));
        }
        body.add(left(correctError));
        JScrollPane fields = OceanScrollBarUI.apply(new JScrollPane(body,
                JScrollPane.VERTICAL_SCROLLBAR_AS_NEEDED, JScrollPane.HORIZONTAL_SCROLLBAR_NEVER));
        fields.setName("form.fields");
        add(fields, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createEmptyBorder(10, 0, 0, 0));
        footer.add(UiKit.label("All fields are required.   ", Theme.font(Font.PLAIN, 13f), OceanStyle.MUTED));
        CustomButton cancel = new OceanButton("Cancel", null, OceanButton.Kind.GLASS);
        cancel.setName("form.cancel");
        cancel.addActionListener(e -> onCancel.run());
        save = new OceanButton(existing == null ? "Add Question" : "Save Changes", Icons.Type.CHECK,
                OceanButton.Kind.GOLD);
        save.setName("form.save");
        save.addActionListener(e -> onSave.accept(data()));
        footer.add(cancel);
        footer.add(save);
        // A save problem is shown here, in the open form, not behind it (NFR-11).
        problem.setName("form.problem");
        problem.setVisible(false);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(problem, BorderLayout.NORTH);
        south.add(footer, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        if (existing != null) {
            setLevel(existing.level());
            text.setText(existing.text());
            for (int i = 0; i < 4; i++) {
                answers.get(i).setText(existing.answer(i));
            }
            setCorrect(existing.correctIndex());
        }
    }

    private static JLabel label(String s) {
        return UiKit.label(s, Theme.font(Font.BOLD, 14.5f), OceanStyle.TEXT);
    }

    /** Error line that only takes space while it shows a message. */
    private static JLabel error() {
        JLabel l = UiKit.label(" ", Theme.font(Font.BOLD, 12.5f), OceanStyle.PROBLEM);
        l.setBorder(BorderFactory.createEmptyBorder(2, 2, 0, 0));
        l.setVisible(false);
        return l;
    }

    private static void showError(JLabel label, String message) {
        label.setText(message == null ? " " : message);
        label.setVisible(message != null);
    }

    private static JComponent left(JComponent c) {
        c.setAlignmentX(Component.LEFT_ALIGNMENT);
        return c;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(CARD_WIDTH, super.getPreferredSize().height);
    }

    public FormData data() {
        String[] values = new String[4];
        for (int i = 0; i < 4; i++) {
            values[i] = answers.get(i).getText();
        }
        return new FormData(text.getText(), values, correct, level);
    }

    /** Shows a problem with saving above the buttons; the typed text stays in the form (NFR-11). */
    public void showProblem(String text) {
        problemText = text;
        UiKit.setWrapped(problem, text, CARD_WIDTH - 2 * 26 - 24 - 16 - 9);
        problem.setVisible(true);
        fitToWindow();
    }

    /** The messages change the height of the card, so the overlay places it again, now and not after the event. */
    private void fitToWindow() {
        revalidate();
        repaint();
        ModalOverlay overlay = (ModalOverlay) SwingUtilities.getAncestorOfClass(ModalOverlay.class, this);
        if (overlay != null) {
            overlay.validate();
            overlay.repaint();
        }
    }

    /** @return the save problem shown, or an empty string */
    public String problemText() {
        return problem.isVisible() ? problemText : "";
    }

    /** Shows the validation result next to the fields. */
    public void showValidation(QuestionValidator.Result v) {
        showError(levelError, v.levelError());
        showError(textError, v.textError());
        textBox.setError(v.textError() != null);
        for (int i = 0; i < 4; i++) {
            String e = v.answerErrors().get(i);
            showError(answerErrors.get(i), e);
            answers.get(i).setError(e != null);
        }
        showError(correctError, v.correctError());
        fitToWindow();
        revealFirstError();
    }

    /** Scrolls the first message, and the field above it, into view. */
    private void revealFirstError() {
        List<JLabel> errors = new ArrayList<>(List.of(levelError, textError));
        errors.addAll(answerErrors);
        errors.add(correctError);
        for (JLabel error : errors) {
            if (error.isVisible()) {
                error.scrollRectToVisible(new Rectangle(0, -TEXT_BOX_HEIGHT, 1, TEXT_BOX_HEIGHT + error.getHeight()));
                return;
            }
        }
    }

    // The overlay gives the card the height of the window at most; the fields then scroll inside the card.

    @Override
    public Dimension getPreferredScrollableViewportSize() {
        return getPreferredSize();
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return 24;
    }

    @Override
    public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
        return visible.height;
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return true;
    }

    // test helpers
    public void setLevel(Difficulty d) {
        level = d;
        levelChips.get(d).setSelected(true);
    }

    public void setQuestionText(String s) {
        text.setText(s);
    }

    public void setAnswer(int i, String s) {
        answers.get(i).setText(s);
    }

    public void setCorrect(int i) {
        correct = i;
        dots.get(i).setSelected(true);
    }

    public CustomButton saveButton() {
        return save;
    }

    /** The column of fields: as wide as the card, and scrolled when the card is lower than the fields. */
    private static final class Fields extends JPanel implements Scrollable {
        @Override
        public Dimension getPreferredScrollableViewportSize() {
            return getPreferredSize();
        }

        @Override
        public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
            return 24;
        }

        @Override
        public int getScrollableBlockIncrement(Rectangle visible, int orientation, int direction) {
            return visible.height;
        }

        @Override
        public boolean getScrollableTracksViewportWidth() {
            return true;
        }

        @Override
        public boolean getScrollableTracksViewportHeight() {
            return false;
        }
    }

    /** Text area inside a rounded field border. */
    private static final class RoundedArea extends JPanel {
        private boolean error;
        private final JTextArea area;

        RoundedArea(JTextArea area) {
            super(new BorderLayout());
            this.area = area;
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(2, 2, 2, 2));
            JScrollPane sp = OceanScrollBarUI.apply(new JScrollPane(area));
            area.setOpaque(false);
            add(sp, BorderLayout.CENTER);
            // Three lines show without a scroll bar; a longer question (up to 600 characters) scrolls inside.
            setPreferredSize(new Dimension(CARD_WIDTH - 60, TEXT_BOX_HEIGHT));
            setMaximumSize(new Dimension(Integer.MAX_VALUE, TEXT_BOX_HEIGHT));
            area.addFocusListener(new java.awt.event.FocusAdapter() {
                @Override
                public void focusGained(java.awt.event.FocusEvent e) {
                    scrollRectToVisible(new Rectangle(getSize()));   // the whole box, not only the caret's line
                    repaint();
                }

                @Override
                public void focusLost(java.awt.event.FocusEvent e) {
                    repaint();
                }
            });
        }

        void setError(boolean error) {
            this.error = error;
            repaint();
        }

        @Override
        protected void paintComponent(Graphics g) {
            OceanField.paintBox(g, this, error, area.isFocusOwner());
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            if (area.getDocument().getLength() == 0) {
                g2.setFont(area.getFont());
                g2.setColor(new Color(0x8FA6BF));
                FontMetrics fm = g2.getFontMetrics();
                g2.drawString("Type the question, e.g. \"Which UML diagram shows classes?\"", 14, 10 + fm.getAscent());
            }
            g2.dispose();
        }
    }

    /** Round "correct answer" selector. */
    private static final class CorrectDot extends JToggleButton {
        CorrectDot(int index) {
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setPreferredSize(new Dimension(30, 30));
            setToolTipText("Mark answer " + (char) ('A' + index) + " as the correct answer");
            getAccessibleContext().setAccessibleName("Correct answer " + (char) ('A' + index));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            Ellipse2D circle = new Ellipse2D.Double(3, 3, 24, 24);
            g2.setColor(isSelected() ? Theme.SUCCESS : new Color(0x020A1A));
            g2.fill(circle);
            g2.setColor(isSelected() ? OceanStyle.OK : new Color(0x9FBAD2));
            g2.setStroke(new BasicStroke(1.8f));
            g2.draw(circle);
            if (isSelected()) {
                Icons.paint(g2, Icons.Type.CHECK, 7, 7, 16, Color.WHITE);
            }
            if (isFocusOwner()) {
                g2.setColor(OceanStyle.GOLD);
                g2.draw(new Ellipse2D.Double(0.5, 0.5, 29, 29));
            }
            g2.dispose();
        }
    }
}
