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
        // carriages are built along the assembly direction, so their front faces against it
        assertEquals(3, TrailerHitch.ahead(-3, 1), TOLERANCE);
        assertEquals(-3, TrailerHitch.ahead(-3, -1), TOLERANCE);
    }

    @Test
    void standardRigKingpinAtTheTrailersFront() {
        // assembly direction south (+z, step +1), so the front faces north: kingpin 4 blocks north of the axle, z = -4
        double kingpinAhead = TrailerHitch.farthestKingpin(new double[] {TrailerHitch.ahead(-4, 1)});

        assertEquals(4, kingpinAhead, TOLERANCE);
        assertEquals(-1, TrailerHitch.tractorOffset(kingpinAhead > 0));
    }

    @Test
    void kingpinBehindTheAxleLooksBack() {
        assertEquals(1, TrailerHitch.tractorOffset(false));
    }

    @Test
    void farthestKingpinFromTheBogey() {
        assertEquals(-5, TrailerHitch.farthestKingpin(new double[] {2, -5, 4}), TOLERANCE);
    }

    @Test
    void standardRigPicksTheRearmostSaddle() {
        // assembly direction south, front north: saddles at local z 2 and 3 are 2 and 3 blocks behind the front axle
        double[] saddles = {TrailerHitch.ahead(2, 1), TrailerHitch.ahead(3, 1)};

        assertEquals(-3, TrailerHitch.nearestSaddle(saddles, true), TOLERANCE);
    }

    @Test
    void trailerInFrontPicksTheForemostSaddle() {
        assertEquals(1, TrailerHitch.nearestSaddle(new double[] {-2, 1, -1}, false), TOLERANCE);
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
