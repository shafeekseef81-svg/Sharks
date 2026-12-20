package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.lang.reflect.InvocationTargetException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import javax.swing.JComponent;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.table.DefaultTableModel;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.DieType;
import Model.Difficulty;
import Model.PlayerColor;

/**
 * Behaviour tests of the View widgets that had none: {@link DiceComponent}, {@link StyledTextField},
 * {@link ToggleChip}, {@link ColorSwatch} and {@link StyledTable}. They run off-screen (no window is shown).
 * Owner: Mohamed Zereny (View).
 *
 * <p>The die is also timed with its real Swing-timer animation for <b>NFR-03</b> ("the dice result is shown within
 * 1 second, including the animation"), which until now was only stated in a comment (0.62 s by design) and never
 * measured ({@code Assignment3_Prototype/PROTOTYPE_TRACEABILITY.md}, NFR-03).
 */
class WidgetBehaviourTest {

    private boolean instantBefore;

    @BeforeEach
    void rememberAnimationMode() {
        instantBefore = Animations.instant;
    }

    @AfterEach
    void restoreAnimationMode() {
        Animations.instant = instantBefore;
    }

    // ------------------------------------------------------------------ DiceComponent (NFR-03)

    @Test
    @DisplayName("NFR-03: a real die roll shows its result in under 1 s, and the animation only shows legal faces")
    void dieRollShowsTheResultWithinOneSecond() throws Exception {
        Animations.instant = false;
        DiceComponent die = onEdt(() -> new DiceComponent(DieType.BOOST, 74));
        List<Integer> seen = new ArrayList<>();
        AtomicInteger done = new AtomicInteger();
        long[] finishedAt = {0};

        long start = System.nanoTime();
        onEdt(() -> {
            die.roll(2, () -> {
                finishedAt[0] = System.nanoTime();
                done.incrementAndGet();
            });
            return null;
        });
        long deadline = start + 3_000_000_000L;
        while (done.get() == 0) {
            assertTrue(System.nanoTime() < deadline, "the roll never finished");
            seen.add(onEdt(die::getValue));
            Thread.sleep(10);
        }
        long millis = (finishedAt[0] - start) / 1_000_000;

        assertTrue(millis < 1000, "NFR-03: the result took " + millis + " ms");
        assertEquals(2, (int) onEdt(die::getValue), "the die ends on the rolled value");
        assertEquals(1, done.get(), "the caller is told exactly once");
        for (int face : seen) {
            assertTrue(face >= 0 && face <= DieType.BOOST.faces(),
                    "a Boost die (3 faces) only shows 0-3 while tumbling, saw " + face);
        }
    }

    @Test
    @DisplayName("FR-16: in instant mode the die lands on the value at once and keeps its type")
    void instantRollLandsOnTheValue() throws Exception {
        Animations.instant = true;
        onEdt(() -> {
            DiceComponent die = new DiceComponent(DieType.REGULAR, 60);
            assertEquals(0, die.getValue(), "an unrolled die is empty");
            int[] calls = {0};
            die.roll(6, () -> calls[0]++);
            assertEquals(6, die.getValue());
            assertEquals(1, calls[0]);
            die.setType(DieType.ULTRA_BOOST);
            assertSame(DieType.ULTRA_BOOST, die.getType());
            assertEquals(60, die.getPreferredSize().width);
            assertEquals(60, die.getPreferredSize().height);
            return null;
        });
    }

    @Test
    @DisplayName("Every die type and face paints without error, and different faces look different")
    void everyFacePaints() throws Exception {
        onEdt(() -> {
            for (DieType type : DieType.values()) {
                DiceComponent die = new DiceComponent(type, 60);
                die.setSize(60, 60);
                die.setDimmed(false);
                List<int[]> faces = new ArrayList<>();
                for (int v = 0; v <= type.faces(); v++) {
                    die.setValue(v);
                    faces.add(paint(die));
                }
                for (int a = 0; a < faces.size(); a++) {
                    for (int b = a + 1; b < faces.size(); b++) {
                        assertFalse(Arrays.equals(faces.get(a), faces.get(b)),
                                type + ": faces " + a + " and " + b + " look the same");
                    }
                }
            }
            return null;
        });
    }

    // ------------------------------------------------------------------ StyledTextField (FR-06 names, FR-08 errors)

    @Test
    @DisplayName("FR-06: a name field limited to 12 characters cuts longer input and turns a line break into a space")
    void nameFieldKeepsItsLimit() throws Exception {
        onEdt(() -> {
            StyledTextField field = new StyledTextField("Player name (1-12 characters)", null);
            field.setMaxLength(Model.GameSettings.MAX_NAME_LENGTH);
            field.setText("Mohamed Zereny the PO");
            assertEquals("Mohamed Zere", field.getText(), "pasted text is cut at 12 characters");

            field.setText("Ra\nkan");
            assertEquals("Ra kan", field.getText(), "a pasted line break becomes a space");

            field.setText("12345678901");
            field.replaceSelection("XYZ");
            assertEquals(12, field.getText().length(), "typing stops at the limit");
            field.selectAll();
            field.replaceSelection("Shafeek");
            assertEquals("Shafeek", field.getText(), "replacing a selection frees its room");
            return null;
        });
    }

    @Test
    @DisplayName("FR-08: the error state of a field is kept and shown with a different border")
    void fieldShowsItsErrorState() throws Exception {
        onEdt(() -> {
            StyledTextField field = new StyledTextField("Name", Icons.get(Icons.Type.USER, 18,
                    Theme.TEXT_MUTED));
            field.setSize(240, 42);
            assertFalse(field.hasError());
            int[] normal = paint(field);
            field.setError(true);
            assertTrue(field.hasError());
            assertFalse(Arrays.equals(normal, paint(field)), "the error border is visible");
            field.setError(false);
            assertTrue(Arrays.equals(normal, paint(field)), "clearing the error restores the look");
            assertTrue(field.getPreferredSize().height >= 42, "the field stays tall enough to click");

            StyledTextField.Password password = new StyledTextField.Password("Password", null);
            password.setSize(240, 42);
            int[] plain = paint(password);
            password.setError(true);
            assertFalse(Arrays.equals(plain, paint(password)), "the password field shows errors too");
            return null;
        });
    }

    // ------------------------------------------------------------------ ToggleChip, ColorSwatch

    @Test
    @DisplayName("A toggle chip toggles on click, looks different when selected, and keeps a clickable size")
    void toggleChipToggles() throws Exception {
        onEdt(() -> {
            ToggleChip chip = new ToggleChip("3 players", false);
            chip.setSize(chip.getPreferredSize());
            assertTrue(chip.getPreferredSize().width >= 48 && chip.getPreferredSize().height >= 36);
            int[] off = paint(chip);
            chip.doClick();
            assertTrue(chip.isSelected());
            assertFalse(Arrays.equals(off, paint(chip)), "the selected chip is drawn differently");
            chip.doClick();
            assertFalse(chip.isSelected());

            ToggleChip dark = new ToggleChip("x", true);
            dark.setSize(dark.getPreferredSize());
            dark.setSelected(true);
            paint(dark); // the dark variant paints too
            return null;
        });
    }

    @Test
    @DisplayName("FR-07: each colour swatch names its colour for screen readers and tooltips, and paints when taken")
    void colorSwatchNamesItsColour() throws Exception {
        onEdt(() -> {
            for (PlayerColor color : PlayerColor.values()) {
                ColorSwatch swatch = new ColorSwatch(color);
                assertSame(color, swatch.playerColor());
                assertEquals(color.label(), swatch.getToolTipText());
                assertEquals(color.label(), swatch.getAccessibleContext().getAccessibleName());
                swatch.setSize(swatch.getPreferredSize());
                int[] free = paint(swatch);
                swatch.setEnabled(false);
                assertFalse(Arrays.equals(free, paint(swatch)), color + ": a taken colour looks different");
            }
            return null;
        });
    }

    // ------------------------------------------------------------------ StyledTable

    @Test
    @DisplayName("A styled table keeps its column order, uses roomy rows and renders difficulty cells")
    void styledTableRenders() throws Exception {
        onEdt(() -> {
            DefaultTableModel model = new DefaultTableModel(new Object[] {"Player", "Level"}, 0) {
                @Override
                public Class<?> getColumnClass(int column) {
                    return column == 1 ? Difficulty.class : String.class;
                }
            };
            for (Difficulty d : Difficulty.values()) {
                model.addRow(new Object[] {"Rakan", d});
            }
            JTable table = new JTable(model);
            StyledTable.style(table);
            assertEquals(38, table.getRowHeight());
            assertFalse(table.getTableHeader().getReorderingAllowed(), "columns cannot be dragged out of order");
            for (int row = 0; row < table.getRowCount(); row++) {
                for (int col = 0; col < table.getColumnCount(); col++) {
                    JComponent cell = (JComponent) table.prepareRenderer(table.getCellRenderer(row, col), row, col);
                    cell.setSize(120, 38);
                    paint(cell);
                }
            }
            assertTrue(StyledTable.scroll(table).getViewport().getView() == table);
            return null;
        });
    }

    // ------------------------------------------------------------------ helpers

    /** Paints a component into an image and returns its pixels. */
    private static int[] paint(JComponent c) {
        int w = Math.max(1, c.getWidth());
        int h = Math.max(1, c.getHeight());
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        try {
            c.paint(g);
        } finally {
            g.dispose();
        }
        return image.getRGB(0, 0, w, h, null, 0, w);
    }

    private static <T> T onEdt(java.util.concurrent.Callable<T> body) throws Exception {
        List<T> out = new ArrayList<>(1);
        Throwable[] failure = new Throwable[1];
        try {
            SwingUtilities.invokeAndWait(() -> {
                try {
                    out.add(body.call());
                } catch (Throwable t) {
                    failure[0] = t;
                }
            });
        } catch (InvocationTargetException e) {
            throw new AssertionError(e.getCause());
        }
        if (failure[0] instanceof Error e) {
            throw e;
        }
        if (failure[0] instanceof Exception e) {
            throw e;
        }
        return out.get(0);
    }
}
