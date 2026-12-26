package View.ocean;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.KeyboardFocusManager;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.RoundRectangle2D;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import Model.Difficulty;
import View.components.Icons;
import View.components.Theme;

/** The table look on dark glass: roomy rows, an aqua header, gold selection and the level tags of the game. */
public final class OceanTable {

    private OceanTable() {
    }

    /** Styles the table. Tab leaves it (the arrow keys move inside), so the keyboard is never caught in it. */
    public static void style(JTable table) {
        table.setFont(Theme.font(Font.PLAIN, 14.5f));
        table.setRowHeight(40);
        table.setShowGrid(false);
        table.setIntercellSpacing(new Dimension(0, 0));
        table.setFillsViewportHeight(true);
        table.setOpaque(false);
        table.setForeground(OceanStyle.TEXT);
        table.setBackground(OceanStyle.NAVY);
        table.setDefaultRenderer(Object.class, new Cell());
        table.setDefaultRenderer(Difficulty.class, new LevelCell());
        KeyboardFocusManager keys = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        for (int id : new int[] {KeyboardFocusManager.FORWARD_TRAVERSAL_KEYS,
                KeyboardFocusManager.BACKWARD_TRAVERSAL_KEYS}) {
            table.setFocusTraversalKeys(id, keys.getDefaultFocusTraversalKeys(id));
        }
        table.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                // The selected row shows where the keyboard is, so there is always one.
                if (table.getSelectedRow() < 0 && table.getRowCount() > 0 && !e.isTemporary()
                        && e.getCause() != FocusEvent.Cause.MOUSE_EVENT) {
                    table.changeSelection(0, 0, false, false);
                }
                table.repaint();
            }

            @Override
            public void focusLost(FocusEvent e) {
                table.repaint();
            }
        });
        JTableHeader header = table.getTableHeader();
        header.setReorderingAllowed(false);
        header.setDefaultRenderer(new HeaderCell());
        header.setPreferredSize(new Dimension(0, 42));
        header.setOpaque(false);
        header.setBackground(OceanStyle.NAVY);
    }

    public static JScrollPane scroll(JTable table) {
        JScrollPane pane = OceanScrollBarUI.apply(new JScrollPane(table));
        pane.setColumnHeaderView(table.getTableHeader());
        pane.getColumnHeader().setOpaque(false);
        return pane;
    }

    /**
     * Keeps these columns wide enough for their header and every value, in the fonts of this system; the other
     * columns share what is left. For short values that mean nothing when cut, such as an ID or a time (NFR-23).
     */
    public static void keepWhole(JTable table, int... columns) {
        Runnable fit = () -> {
            for (int column : columns) {
                Component header = table.getTableHeader().getDefaultRenderer().getTableCellRendererComponent(table,
                        table.getColumnName(column), false, false, -1, column);
                int width = header.getPreferredSize().width;
                for (int row = 0; row < table.getRowCount(); row++) {
                    width = Math.max(width, table.prepareRenderer(table.getCellRenderer(row, column), row, column)
                            .getPreferredSize().width);
                }
                table.getColumnModel().getColumn(column).setMinWidth(width);
            }
        };
        table.getModel().addTableModelListener(e -> fit.run());
        fit.run();
    }

    private static void paintRow(Graphics g, JTable table, int row, int column, boolean selected, int w, int h) {
        if (selected) {
            g.setColor(new Color(255, 210, 26, table.isFocusOwner() ? 74 : 44));
            g.fillRect(0, 0, w, h);
            if (column == 0) {
                g.setColor(OceanStyle.GOLD);
                g.fillRect(0, 0, 4, h);
            }
        } else if (row % 2 == 1) {
            g.setColor(new Color(150, 205, 245, 16));
            g.fillRect(0, 0, w, h);
        }
        g.setColor(new Color(150, 195, 230, 34));
        g.fillRect(0, h - 1, w, 1);
    }

    private static final class HeaderCell extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, false, false, row, column);
            setFont(Theme.font(Font.BOLD, 13f));
            setForeground(OceanStyle.AQUA);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 6));
            // A header stands over its values: centred over centred columns.
            boolean centred = table.getColumnModel().getColumn(column).getCellRenderer() instanceof Cell c
                    && c.getHorizontalAlignment() == SwingConstants.CENTER;
            setHorizontalAlignment(centred ? SwingConstants.CENTER : SwingConstants.LEFT);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            g.setColor(new Color(120, 185, 230, 30));
            g.fillRect(0, 0, getWidth(), getHeight());
            g.setColor(Theme.alpha(OceanStyle.GOLD, 150));
            g.fillRect(0, getHeight() - 1, getWidth(), 1);
            super.paintComponent(g);
        }
    }

    /** A text cell; an empty value is a quiet dash, and a winner's cell is gold with a trophy. */
    public static class Cell extends DefaultTableCellRenderer {
        private final boolean winner;
        private JTable table;
        private int row;
        private int column;
        private boolean selected;

        public Cell() {
            this(false);
        }

        /** @param winner true for the column of the first place */
        public Cell(boolean winner) {
            this.winner = winner;
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            String text = value == null ? "" : value.toString();
            boolean empty = text.isEmpty();
            super.getTableCellRendererComponent(table, empty ? "–" : text, false, false, row, column);
            this.table = table;
            this.row = row;
            this.column = column;
            this.selected = isSelected;
            setOpaque(false);
            boolean gold = winner && !empty;
            setFont(gold ? table.getFont().deriveFont(Font.BOLD) : table.getFont());
            setIcon(gold ? Icons.get(Icons.Type.TROPHY, 15, OceanStyle.GOLD) : null);
            setForeground(empty ? new Color(0x7F96AE) : gold ? OceanStyle.GOLD : OceanStyle.TEXT);
            boolean centred = getHorizontalAlignment() == SwingConstants.CENTER;
            setBorder(BorderFactory.createEmptyBorder(0, 14, 0, centred ? 14 : 6));
            setToolTipText(empty || getPreferredSize().width <= table.getColumnModel().getColumn(column).getWidth()
                    ? null : text);
            return this;
        }

        @Override
        protected void paintComponent(Graphics g) {
            paintRow(g, table, row, column, selected, getWidth(), getHeight());
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            paintUnderText(g2);
            g2.dispose();
            super.paintComponent(g);
        }

        /** Paints between the row and the text; nothing for a plain cell. */
        void paintUnderText(Graphics2D g) {
        }
    }

    /** A rank: the first three stand on a gold, silver or bronze medal. */
    public static final class RankCell extends Cell {
        private static final Color[] MEDALS = {OceanStyle.GOLD, new Color(0xC9D3DF), new Color(0xDB9A5E)};
        private int place;

        public RankCell() {
            setHorizontalAlignment(SwingConstants.CENTER);
        }

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            super.getTableCellRendererComponent(table, value, isSelected, hasFocus, row, column);
            place = row;
            if (row < MEDALS.length) {
                setForeground(OceanStyle.NAVY);
                setFont(table.getFont().deriveFont(Font.BOLD));
            }
            return this;
        }

        @Override
        void paintUnderText(Graphics2D g) {
            if (place < MEDALS.length) {
                g.setColor(MEDALS[place]);
                g.fill(new Ellipse2D.Double(getWidth() / 2.0 - 13, getHeight() / 2.0 - 13, 26, 26));
            }
        }
    }

    /** The level tag, in the colours the board gives the level. */
    private static final class LevelCell extends JLabel implements javax.swing.table.TableCellRenderer {
        private static final int LEFT = 14;
        private static final int PADDING = 11;
        private Difficulty level;
        private JTable table;
        private int row;
        private int column;
        private boolean selected;

        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected,
                                                       boolean hasFocus, int row, int column) {
            this.level = value instanceof Difficulty d ? d : null;
            this.table = table;
            this.row = row;
            this.column = column;
            this.selected = isSelected;
            getAccessibleContext().setAccessibleName(level == null ? "" : level.label());
            return this;
        }

        private static Font tagFont() {
            return Theme.font(Font.BOLD, 12.5f);
        }

        @Override
        public Dimension getPreferredSize() {
            int text = level == null ? 0 : getFontMetrics(tagFont()).stringWidth(level.label());
            return new Dimension(LEFT + text + 2 * PADDING + 6, 24);
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            Theme.antialias(g2);
            paintRow(g2, table, row, column, selected, getWidth(), getHeight());
            if (level != null) {
                g2.setFont(tagFont());
                FontMetrics fm = g2.getFontMetrics();
                int w = fm.stringWidth(level.label()) + 2 * PADDING;
                int h = 24;
                int y = (getHeight() - h) / 2;
                g2.setColor(Theme.levelLight(level));
                g2.fill(new RoundRectangle2D.Double(LEFT, y, w, h, h, h));
                g2.setColor(Theme.mix(Theme.level(level), Color.BLACK, 0.45));
                g2.drawString(level.label(), LEFT + PADDING, y + (h + fm.getAscent() - fm.getDescent()) / 2f);
            }
            g2.dispose();
        }
    }
}
