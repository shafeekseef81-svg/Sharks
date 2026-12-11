package View;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import Model.CourseTopic;
import Model.Difficulty;
import Model.TopicCoverage;
import View.components.CustomButton;
import View.components.CustomPanel;
import View.components.Icons;
import View.components.Theme;
import View.components.UiKit;

/**
 * The course coverage map (bonus B3, Learning Loop, part 2): questions per course topic and level. An empty
 * cell is a gap, shown in red, so the team sees which topics a level never asks about. Read-only.
 * Owner: Mohamed Zereny.
 */
public class CoverageDialog extends CustomPanel {

    /** Background of a gap cell. */
    static final Color GAP = new Color(0xFDE8E8);
    private static final int WIDTH = 660;

    private final CustomButton close;

    /** @param onClose called by Close */
    public CoverageDialog(TopicCoverage coverage, Runnable onClose) {
        this(coverage, null, onClose);
    }

    /**
     * @param answerKey bonus B5: where correct answers are stored and which are much longer; null shows none
     * @param onClose   called by Close
     */
    public CoverageDialog(TopicCoverage coverage, Model.AnswerKeyAudit.Report answerKey, Runnable onClose) {
        super(new BorderLayout(0, 14), Style.CARD);
        setPadding(22, 26, 20, 26);
        setName("dialog.coverage");

        JPanel top = new JPanel();
        top.setOpaque(false);
        top.setLayout(new BoxLayout(top, BoxLayout.Y_AXIS));
        top.add(UiKit.label("Course Coverage", Theme.font(Font.BOLD, 20f), Theme.TEXT));
        top.add(UiKit.vgap(4));
        top.add(UiKit.label("Questions per course topic and level. A red cell is a topic that level never asks.",
                Theme.font(Font.PLAIN, 13.5f), Theme.TEXT_MUTED));
        add(top, BorderLayout.NORTH);

        boolean untagged = coverage.total(null) > 0;
        JPanel grid = new JPanel(new GridBagLayout());
        grid.setOpaque(false);
        grid.setName("coverage.grid");
        int row = 0;
        put(grid, head("Topic", SwingConstants.LEFT), 0, row);
        int col = 1;
        for (Difficulty d : Difficulty.values()) {
            put(grid, head(d.label(), SwingConstants.CENTER), col++, row);
        }
        put(grid, head("Total", SwingConstants.CENTER), col, row);
        for (CourseTopic t : CourseTopic.values()) {
            addRow(grid, coverage, t, t.label(), true, ++row);
        }
        if (untagged) {
            addRow(grid, coverage, null, "No topic", false, ++row);
        }
        JPanel center = new JPanel(new BorderLayout(0, 10));
        center.setOpaque(false);
        center.add(grid, BorderLayout.CENTER);
        int gaps = coverage.gaps().size();
        JLabel summary = UiKit.label(gaps == 0 ? "Every topic is asked at every level."
                        : gaps + (gaps == 1 ? " gap" : " gaps") + " to fill with new questions.",
                Theme.font(Font.BOLD, 13.5f), gaps == 0 ? Theme.SUCCESS : Theme.DANGER);
        summary.setName("coverage.summary");
        JPanel south = new JPanel();
        south.setOpaque(false);
        south.setLayout(new BoxLayout(south, BoxLayout.Y_AXIS));
        south.add(summary);
        if (answerKey != null) {
            south.add(UiKit.vgap(8));
            JLabel positions = UiKit.label("Answer key: correct answers are stored at " + answerKey.positions() + ".",
                    Theme.font(Font.PLAIN, 13.5f), Theme.TEXT);
            positions.setName("coverage.answerKey");
            south.add(positions);
            int n = answerKey.flagged().size();
            JLabel length = UiKit.label(n == 0 ? "No correct answer is much longer than the others."
                            : "Suggestion: review " + n + (n == 1 ? " question" : " questions")
                            + " whose correct answer is much longer than the others.",
                    Theme.font(Font.PLAIN, 13.5f), n == 0 ? Theme.TEXT_MUTED : Theme.WARNING);
            length.setName("coverage.lengthTell");
            length.setToolTipText(n == 0 ? null : String.join(", ", answerKey.flagged()));
            south.add(length);
        }
        center.add(south, BorderLayout.SOUTH);
        add(center, BorderLayout.CENTER);

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        footer.setOpaque(false);
        close = new CustomButton("Close", Icons.get(Icons.Type.CHECK, 18, Color.WHITE), CustomButton.Variant.PRIMARY);
        close.setName("coverage.close");
        close.addActionListener(e -> onClose.run());
        footer.add(close);
        add(footer, BorderLayout.SOUTH);
    }

    @Override
    public java.awt.Dimension getPreferredSize() {
        return new java.awt.Dimension(WIDTH, super.getPreferredSize().height);
    }

    public CustomButton closeButton() {
        return close;
    }

    private static void addRow(JPanel grid, TopicCoverage coverage, CourseTopic topic, String label,
                               boolean gapsCount, int row) {
        put(grid, cell(label, false, SwingConstants.LEFT, null), 0, row);
        String key = topic == null ? "NONE" : topic.name();
        int col = 1;
        for (Difficulty d : Difficulty.values()) {
            int n = coverage.count(topic, d);
            put(grid, cell(String.valueOf(n), gapsCount && n == 0, SwingConstants.CENTER,
                    "coverage." + key + "." + d.name()), col++, row);
        }
        put(grid, cell(String.valueOf(coverage.total(topic)), false, SwingConstants.CENTER, null), col, row);
    }

    /** The topic column takes the width of its longest name; the count columns share the rest. */
    private static void put(JPanel grid, JComponent c, int x, int y) {
        GridBagConstraints g = new GridBagConstraints();
        g.gridx = x;
        g.gridy = y;
        g.fill = GridBagConstraints.BOTH;
        g.weightx = x == 0 ? 0 : 1;
        g.insets = new Insets(1, 1, 1, 1);
        grid.add(c, g);
    }

    private static JComponent head(String text, int align) {
        JLabel l = UiKit.label(text, Theme.font(Font.BOLD, 13.5f), Theme.TEXT_MUTED);
        l.setHorizontalAlignment(align);
        l.setBorder(BorderFactory.createEmptyBorder(4, 10, 4, 10));
        return l;
    }

    private static JComponent cell(String text, boolean gap, int align, String name) {
        JLabel l = UiKit.label(text, Theme.font(gap ? Font.BOLD : Font.PLAIN, 14f), gap ? Theme.DANGER : Theme.TEXT);
        l.setHorizontalAlignment(align);
        l.setOpaque(true);
        l.setBackground(gap ? GAP : new Color(0xF4F6FA));
        l.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        l.setName(name);
        if (gap) {
            l.setToolTipText("No question covers this topic at this level");
            l.getAccessibleContext().setAccessibleDescription("gap");
        }
        return l;
    }
}
