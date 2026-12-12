package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/** A rail line: distances, interpolation, straight extrapolation past the ends, repeated samples. */
class RailLineTest {
    private static final double EPSILON = 1e-9;

    @Test
    void interpolatesBetweenSamples() {
        RailLine line = RailLine.of(new double[] {0, 0, 3}, new double[] {0, 2, 2});

        assertEquals(5, line.length, EPSILON);
        assertArrayEquals(new double[] {0, 1}, line.point(1), EPSILON);
        assertArrayEquals(new double[] {1, 2}, line.point(3), EPSILON);
        assertArrayEquals(new double[] {0, 1}, line.direction(1), EPSILON);
        assertArrayEquals(new double[] {1, 0}, line.direction(3), EPSILON);
    }

    @Test
    void extrapolatesStraightAlongTheEndSegments() {
        RailLine line = RailLine.of(new double[] {0, 0, 3}, new double[] {0, 2, 2});

        assertArrayEquals(new double[] {0, -1}, line.point(-1), EPSILON);
        assertArrayEquals(new double[] {0, 1}, line.direction(-1), EPSILON);
        assertArrayEquals(new double[] {4, 2}, line.point(6), EPSILON);
        assertArrayEquals(new double[] {1, 0}, line.direction(6), EPSILON);
    }

    @Test
    void repeatedSamplesAreDropped() {
        RailLine line = RailLine.of(new double[] {0, 0, 0}, new double[] {0, 2, 2});

        assertEquals(2, line.length, EPSILON);
        assertArrayEquals(new double[] {0, 3}, line.point(3), EPSILON);
        assertArrayEquals(new double[] {0, 1}, line.direction(5), EPSILON);
    }

    @Test
    void fewerThanTwoDistinctPointsThrows() {
        assertThrows(IllegalArgumentException.class, () -> RailLine.of(new double[] {1, 1}, new double[] {2, 2}));
        assertThrows(IllegalArgumentException.class, () -> RailLine.of(new double[] {1}, new double[] {2}));
    }
}
