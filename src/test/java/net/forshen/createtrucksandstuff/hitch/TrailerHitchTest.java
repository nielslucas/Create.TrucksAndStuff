package net.forshen.createtrucksandstuff.hitch;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrailerHitchTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void saddlePointBehindTheFrontAxle() {
        double[] saddle = TrailerHitch.saddlePoint(new double[] {0, 0, 0}, new double[] {0, 0, 0},
            new double[] {0, 0, 4}, -3);

        assertArrayEquals(new double[] {0, 0, 3}, saddle, TOLERANCE);
    }

    @Test
    void saddlePointOnAOneBogeyTractor() {
        double[] saddle = TrailerHitch.saddlePoint(new double[] {0, 0, 0}, new double[] {0, 0, -1},
            new double[] {0, 0, 1}, -2);

        assertArrayEquals(new double[] {0, 0, 2}, saddle, TOLERANCE);
    }

    @Test
    void saddlePointOnADiagonal() {
        double[] saddle = TrailerHitch.saddlePoint(new double[] {0, 0, 0}, new double[] {0, 0, 0},
            new double[] {3, 0, 4}, -5);

        assertArrayEquals(new double[] {3, 0, 4}, saddle, TOLERANCE);
    }

    @Test
    void saddlePointFollowsASlope() {
        double[] saddle = TrailerHitch.saddlePoint(new double[] {0, 1, 0}, new double[] {0, 1, 0},
            new double[] {0, 0, 4}, -2);

        assertTrue(saddle[1] > 0 && saddle[1] < 1, "y " + saddle[1]);
        assertArrayEquals(new double[] {0, 1 - 2 / Math.sqrt(17), 8 / Math.sqrt(17)}, saddle, TOLERANCE);
    }

    @Test
    void aheadFollowsTheAssemblyDirection() {
        assertEquals(-3, TrailerHitch.ahead(-3, 1), TOLERANCE);
        assertEquals(3, TrailerHitch.ahead(-3, -1), TOLERANCE);
    }

    @Test
    void trailerAnchorsKeepTheSaddleOnTheKingpinSide() {
        double[] saddle = {0, 0, 3};
        double[] axle = {0, 0, 9};

        double[][] kingpinAhead = TrailerHitch.trailerAnchors(saddle, axle, true);
        double[][] kingpinBehind = TrailerHitch.trailerAnchors(saddle, axle, false);

        assertSame(saddle, kingpinAhead[0]);
        assertSame(axle, kingpinAhead[1]);
        assertSame(axle, kingpinBehind[0]);
        assertSame(saddle, kingpinBehind[1]);
    }
}
