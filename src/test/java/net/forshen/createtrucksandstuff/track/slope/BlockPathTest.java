package net.forshen.createtrucksandstuff.track.slope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A path over the block grid: which block column (cell) it is in, from where to where along the path, and over which
 * grid line it came in.
 */
class BlockPathTest {
    @Test
    void straightPathEntersEachBlockOverItsEdge() {
        BlockPath path = BlockPath.of(new double[] {0, 1, 2, 3, 4}, new double[] {0.5, 0.5, 0.5, 0.5, 0.5});

        assertEquals(4, path.length, 1e-9);
        assertEquals(4, path.stretches.size());
        assertNull(path.stretches.get(0).entry());

        for (int index = 1; index < 4; index++) {
            BlockPath.Stretch stretch = path.stretches.get(index);

            assertEquals(index, stretch.cellX());
            assertEquals(0, stretch.cellZ());
            assertEquals(index, stretch.startDistance(), 1e-9);
            assertEquals(new BlockPath.Edge(BlockPath.Axis.X, index, 1), stretch.entry());
        }
    }

    @Test
    void endsOnGridLinesAddNoStrayCell() {
        BlockPath path = BlockPath.of(new double[] {0, 2}, new double[] {0.5, 0.5});

        assertEquals(List.of(0, 1), path.stretches.stream().map(BlockPath.Stretch::cellX).toList());
    }

    @Test
    void diagonalCrossesBothAxesInPathOrder() {
        // two samples only: x = 1 (half the way) and z = 1 (three quarters of the way) both fall between them
        BlockPath path = BlockPath.of(new double[] {0, 2}, new double[] {0.25, 1.25});
        double length = Math.sqrt(5);

        assertEquals(3, path.stretches.size());
        assertEquals(new BlockPath.Edge(BlockPath.Axis.X, 1, 1), path.stretches.get(1).entry());
        assertEquals(0.5 * length, path.stretches.get(1).startDistance(), 1e-9);
        assertEquals(new BlockPath.Edge(BlockPath.Axis.Z, 1, 1), path.stretches.get(2).entry());
        assertEquals(0.75 * length, path.stretches.get(2).startDistance(), 1e-9);
        assertEquals(1, path.stretches.get(2).cellX());
        assertEquals(1, path.stretches.get(2).cellZ());
    }

    @Test
    void noEmptyStretchAtACorner() {
        BlockPath path = BlockPath.of(new double[] {0.5, 1.5}, new double[] {0.5, 1.5});

        for (BlockPath.Stretch stretch : path.stretches) {
            assertTrue(stretch.endDistance() - stretch.startDistance() > 1e-9);
        }
    }

    @Test
    void negativeCoordinatesAndBackwardsTravel() {
        BlockPath path = BlockPath.of(new double[] {0.5, -1.5}, new double[] {-0.5, -0.5});

        assertEquals(List.of(0, -1, -2), path.stretches.stream().map(BlockPath.Stretch::cellX).toList());
        assertEquals(-1, path.stretches.get(0).cellZ());
        assertEquals(new BlockPath.Edge(BlockPath.Axis.X, 0, -1), path.stretches.get(1).entry());
    }

    @Test
    void distanceAndTMapOntoEachOther() {
        int samples = 65;
        double[] x = new double[samples];
        double[] z = new double[samples];

        for (int index = 0; index < samples; index++) {
            double t = index / (samples - 1.0);

            x[index] = 4 * t * t;
            z[index] = 0.5;
        }

        BlockPath path = BlockPath.of(x, z);

        assertEquals(1.0, path.distanceAt(0.5), 1e-9);
        assertEquals(0.5, path.tAt(1.0), 1e-9);
    }
}
