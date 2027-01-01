package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** Every segment of a long line is found, and a corner belongs to the segment after it. */
class RailLineLookupTest {
    @Test
    void findsEverySegment() {
        int corners = 50;
        double[] x = new double[corners];
        double[] z = new double[corners];

        for (int index = 0; index < corners; index++) {
            x[index] = (index + 1) / 2;
            z[index] = index / 2;
        }

        RailLine line = RailLine.of(x, z);

        for (int index = 0; index < corners - 1; index++) {
            boolean alongX = index % 2 == 0;

            assertEquals(alongX ? 1 : 0, line.direction(index)[0], "at corner " + index);
            assertEquals(alongX ? 1 : 0, line.direction(index + 0.5)[0], "past corner " + index);
        }
    }
}
