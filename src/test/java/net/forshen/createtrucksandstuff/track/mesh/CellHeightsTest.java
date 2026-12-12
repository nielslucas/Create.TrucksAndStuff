package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.forshen.createtrucksandstuff.track.slope.BlockPath;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import org.junit.jupiter.api.Test;

/**
 * One height per block column: the curve itself when smooth, the stepped slope's height (or the first rounded one)
 * otherwise.
 */
class CellHeightsTest {
    /** A path along x through cells (0, 0) and (1, 0), from 64 down to 63.5. */
    private static SteppedSlope slope() {
        BlockPath path = BlockPath.of(new double[] {0.5, 1.5}, new double[] {0.5, 0.5});

        return SteppedSlope.of(new double[] {64, 63.5}, path, path, path);
    }

    @Test
    void smoothKeepsTheCurveHeight() {
        CellHeights heights = CellHeights.smooth();

        assertFalse(heights.stepped());
        assertEquals(70.3, heights.height(3, 4, 70.3, 3.5, 4.5), 0);
    }

    @Test
    void unknownCellIsRoundedOnceAndKept() {
        SteppedSlope slope = slope();
        CellHeights heights = CellHeights.stepped(slope);

        assertTrue(heights.stepped());
        assertNull(slope.knownCellHeight(9, 9));
        assertEquals(70.5, heights.height(9, 9, 70.3, 9.5, 9.5), 0);
        assertEquals(70.5, heights.height(9, 9, 71.0, 9.5, 9.5), 0);
    }

    @Test
    void knownCellKeepsItsHeight() {
        CellHeights heights = CellHeights.stepped(slope());

        assertEquals(64.0, heights.height(0, 0, 70.0, 0.5, 0.5), 0);
        assertEquals(63.5, heights.height(1, 0, 70.0, 1.5, 0.5), 0);
    }

    /** A rut edge that clips a block no path enters lies level with the block its rail is in, not with the curve. */
    @Test
    void unknownCellTakesTheHeightOfTheRailsCell() {
        CellHeights heights = CellHeights.stepped(slope());

        assertEquals(63.5, heights.height(1, 1, 64.4, 1.5, 0.9), 0);
        assertEquals(63.5, heights.height(1, 1, 64.0, 0.5, 0.5), 0);
    }
}
