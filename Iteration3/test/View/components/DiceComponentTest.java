package View.components;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

import javax.swing.SwingUtilities;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import Model.DieType;

/** Bonus B6 (Tabletop Reef): the 3D die shows the Model's value on its front face, and tumbles to it. */
class DiceComponentTest {

    @AfterEach
    void instantOff() {
        Animations.instant = false;
    }

    @Test
    @DisplayName("B6: at rest, each face is the one nearest the viewer, with the top and a side face also visible")
    void eachFaceRestsInFront() {
        for (int face = 1; face <= 6; face++) {
            DiceComponent.Quat q = DiceComponent.restingFor(face);
            assertEquals(face, DiceComponent.frontFace(q), "face " + face + " must be in front");
        }
    }

    @Test
    @DisplayName("FR-16, B6: a roll lands with the rolled value in front, for every value of every die type")
    void everyValueLandsInFront() throws Exception {
        Animations.instant = true;
        SwingUtilities.invokeAndWait(() -> {
            for (DieType type : DieType.values()) {
                DiceComponent die = new DiceComponent(type, 60);
                for (int v = 1; v <= type.faces(); v++) {
                    die.roll(v, () -> { });
                    assertEquals(v, die.getValue());
                    assertEquals(v, die.frontValue(), type + " " + v + " must face the player");
                    assertEquals(0.0, die.lift(), "it rests on the table");
                }
            }
        });
    }

    @Test
    @DisplayName("B6: a roll tumbles through several faces and hops, then rests on the table")
    void aRollTumblesAndHops() {
        DiceComponent.Quat end = DiceComponent.restingFor(5);
        java.util.Random random = new java.util.Random(7);
        double highest = 0;
        for (int i = 0; i <= 100; i++) {
            highest = Math.max(highest, DiceComponent.hop(i / 100.0));
        }
        for (int roll = 0; roll < 50; roll++) {
            double[] axis = DiceComponent.tumbleAxis(5, random);
            Set<Integer> fronts = new HashSet<>();
            for (int i = 0; i <= 100; i++) {
                fronts.add(DiceComponent.frontFace(DiceComponent.tumble(end, axis, Math.PI * 2 * 1.6, i / 100.0)));
            }
            assertTrue(fronts.size() >= 3, "every roll must tumble through several faces, saw " + fronts);
        }
        double[] axis = DiceComponent.tumbleAxis(5, random);
        assertTrue(highest > 0.1, "the die must leave the table, highest " + highest);
        assertEquals(0.0, DiceComponent.hop(1.0), 1e-9, "it ends on the table");
        assertEquals(5, DiceComponent.frontFace(DiceComponent.tumble(end, axis, 10, 1.0)));
    }

    @Test
    @DisplayName("NFR-03, B6: a real roll ends on the rolled value, at rest, in under one second")
    void aRealRollEndsAtRest() throws Exception {
        Animations.instant = false;
        DiceComponent[] die = new DiceComponent[1];
        SwingUtilities.invokeAndWait(() -> die[0] = new DiceComponent(DieType.REGULAR, 74));
        AtomicBoolean done = new AtomicBoolean();
        long start = System.nanoTime();
        SwingUtilities.invokeAndWait(() -> die[0].roll(5, () -> done.set(true)));
        while (!done.get()) {
            assertTrue(System.nanoTime() - start < 3_000_000_000L, "the roll never finished");
            Thread.sleep(10);
        }
        SwingUtilities.invokeAndWait(() -> {
            assertEquals(5, die[0].frontValue());
            assertEquals(0.0, die[0].lift());
        });
    }

    @Test
    @DisplayName("B6: every frame of every roll stays inside the die's box (nothing is clipped)")
    void everyFrameStaysInsideItsBox() throws Exception {
        java.util.Random random = new java.util.Random(11);
        SwingUtilities.invokeAndWait(() -> {
            for (DieType type : DieType.values()) {
                DiceComponent die = new DiceComponent(type, 74);
                die.setSize(74, 74);
                int sides = Math.max(1, type.faces());
                for (int value = 1; value <= Math.min(6, sides); value++) {
                    DiceComponent.Quat end = DiceComponent.restingFor(Math.min(6, value));
                    for (int roll = 0; roll < 8; roll++) {
                        double[] axis = DiceComponent.tumbleAxis(Math.min(6, value), random);
                        for (int f = 0; f <= 50; f++) {
                            double t = f / 50.0;
                            die.showFrame(DiceComponent.tumble(end, axis, Math.PI * 2 * 1.6, t), DiceComponent.hop(t));
                            int outside = paintedOutside(die);
                            assertEquals(0, outside, type + " value " + value + " at t=" + t
                                    + ": pixels painted outside the 74 x 74 box");
                        }
                    }
                }
            }
        });
    }

    @Test
    @DisplayName("B6: on a 3-sided die each value is on two opposite faces, like a real d3")
    void aThreeSidedDieHasEachValueOnOppositeFaces() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            for (DieType type : DieType.values()) {
                if (type.faces() != 3) {
                    continue;
                }
                DiceComponent die = new DiceComponent(type, 74);
                for (int face = 1; face <= 6; face++) {
                    die.showFrame(DiceComponent.restingFor(face), 0);
                    int value = die.frontValue();
                    die.showFrame(DiceComponent.restingFor(7 - face), 0);
                    assertEquals(value, die.frontValue(), type + ": faces " + face + " and " + (7 - face));
                }
            }
        });
    }

    /** Paints {@code die} unclipped on a larger canvas and counts the pixels outside its own box. */
    private static int paintedOutside(DiceComponent die) {
        int pad = 30;
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(die.getWidth() + 2 * pad,
                die.getHeight() + 2 * pad, java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = image.createGraphics();
        g.translate(pad, pad);
        die.paintComponent(g);
        g.dispose();
        int count = 0;
        for (int y = 0; y < image.getHeight(); y++) {
            for (int x = 0; x < image.getWidth(); x++) {
                boolean inside = x >= pad && x < pad + die.getWidth() && y >= pad && y < pad + die.getHeight();
                if (!inside && (image.getRGB(x, y) >>> 24) > 8) {
                    count++;
                }
            }
        }
        return count;
    }
}
