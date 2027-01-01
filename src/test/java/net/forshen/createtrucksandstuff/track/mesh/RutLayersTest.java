package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The main ruts lie a hundredth of a block above the ground: a layer below them soon disappears into it. */
class RutLayersTest {
    private static final int BENDS = 3;
    private static final int LINES = 5;

    @Test
    void everyLineLiesAboveTheMainRuts() {
        for (int rank = 0; rank < 2 * BENDS; rank++) {
            for (int line = 0; line < 4 * LINES; line++) {
                double lift = RutLayers.lift(rank, line);

                assertTrue(lift > 0 && lift < 1 / 16.0, "rank " + rank + ", line " + line + ": " + lift);
            }
        }
    }

    @Test
    void noTwoLinesAtAForkLieAtTheSameHeight() {
        Set<Double> lifts = new HashSet<>();

        for (int rank = 0; rank < BENDS; rank++) {
            for (int line = 0; line < LINES; line++) {
                lifts.add(RutLayers.lift(rank, line));
            }
        }

        assertEquals(BENDS * LINES, lifts.size());
    }
}
