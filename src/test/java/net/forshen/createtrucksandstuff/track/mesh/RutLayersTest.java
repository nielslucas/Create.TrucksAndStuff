package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import net.forshen.createtrucksandstuff.track.mesh.RutLayers.Ruts;
import org.junit.jupiter.api.Test;

class RutLayersTest {
    private static final int POINTS = 41;
    /** How much higher the ruts of straight roads lie than those of a bend: along z, along x and both diagonals. */
    private static final double[] STRAIGHT = {0.0125 - 0.009375, 0.015625 - 0.009375, 0.01875 - 0.009375,
        0.021875 - 0.009375};
    /** Less than this flickers from about thirty blocks away. */
    private static final double CLEARLY_APART = 0.0025;

    @Test
    void everyLayerIsClearOfTheStraightRutsAndTheOtherLayers() {
        for (int layer = 0; layer < 12; layer++) {
            double lift = RutLayers.lift(layer);

            for (double straight : STRAIGHT) {
                assertTrue(Math.abs(lift - straight) > CLEARLY_APART, "layer " + layer + " at a straight rut");
            }

            assertTrue(RutLayers.lift(layer + 1) - lift > CLEARLY_APART, "layer " + layer);
            assertTrue(lift < 1 / 16.0, "layer " + layer + " floats");
        }
    }

    @Test
    void aBendOnItsOwnStaysLow() {
        assertEquals(RutLayers.MAIN, road(0, 0, 0, RutLayers.MAIN, List.of()).layer());
    }

    /** Like many bends from one point: all of them lie on each other there. */
    @Test
    void roadsThatFanOutAllGetTheirOwnLayer() {
        List<Ruts> placed = new ArrayList<>();

        for (int road = 0; road < 7; road++) {
            placed.add(road(0, 0.2 * road, 64, RutLayers.MAIN, placed));
        }

        assertEquals(7, placed.stream().map(Ruts::layer).distinct().count());
    }

    @Test
    void roadsThatDoNotTouchShareALayer() {
        Ruts first = road(0, 0, 64, RutLayers.FIRST_RAISED, List.of());

        assertEquals(first.layer(), road(20, 0, 64, RutLayers.FIRST_RAISED, List.of(first)).layer());
        assertEquals(first.layer(), road(0, 1, 70, RutLayers.FIRST_RAISED, List.of(first)).layer(), "a bridge");
    }

    @Test
    void crossingRoadsTouch() {
        Ruts first = road(0, 0, 64, RutLayers.FIRST_RAISED, List.of());

        assertEquals(first.layer() + 1, road(-10, 1, 64, RutLayers.FIRST_RAISED, List.of(first)).layer());
    }

    /** Twenty blocks of road from z = 0, that goes this far sideways for each block. */
    private static Ruts road(double startX, double slant, double height, int lowest, List<Ruts> others) {
        double[][] first = new double[2][POINTS];
        double[][] second = new double[2][POINTS];
        double[] y = new double[POINTS];

        for (int index = 0; index < POINTS; index++) {
            double along = index / 2.0;

            first[0][index] = startX + slant * along - 1.12;
            second[0][index] = startX + slant * along + 1.12;
            first[1][index] = along;
            second[1][index] = along;
            y[index] = height;
        }

        return RutLayers.place(first, second, y, lowest, others);
    }
}
