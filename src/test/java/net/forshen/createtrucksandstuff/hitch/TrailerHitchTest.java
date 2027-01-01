package net.forshen.createtrucksandstuff.hitch;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class TrailerHitchTest {
    private static final double TOLERANCE = 1e-9;

    // Standard rig, assembly direction south (+z, step +1), so fronts face north. The tractor's leading bogey is at
    // z 0 and its second at z 4 (bogey spacing 4); the saddle is at z 3, height 1. The kingpin sits on top of it at
    // z 3, height 2, 4 blocks north of the trailer's axle at z 7: carriage spacing 3, so the gap is 4 + 3.
    private static final int STANDARD_GAP = 4 + 3;
    private static final TrailerHitch.HitchBlock STANDARD_SADDLE =
        new TrailerHitch.HitchBlock(TrailerHitch.ahead(3, 1), 0, 1);
    private static final TrailerHitch.HitchBlock STANDARD_KINGPIN =
        new TrailerHitch.HitchBlock(TrailerHitch.ahead(-4, 1), 0, 2);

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
    void kingpinAheadLooksAtTheCarriageInFront() {
        assertEquals(-1, TrailerHitch.tractorOffset(true));
    }

    @Test
    void kingpinBehindTheAxleLooksBack() {
        assertEquals(1, TrailerHitch.tractorOffset(false));
    }

    @Test
    void standardRigLinesUp() {
        assertTrue(TrailerHitch.linesUp(STANDARD_KINGPIN, STANDARD_SADDLE, true, STANDARD_GAP));
    }

    @Test
    void kingpinOneBlockSidewaysDoesNotLineUp() {
        TrailerHitch.HitchBlock kingpin = new TrailerHitch.HitchBlock(STANDARD_KINGPIN.ahead(), 1, 2);

        assertFalse(TrailerHitch.linesUp(kingpin, STANDARD_SADDLE, true, STANDARD_GAP));
    }

    @Test
    void kingpinOneBlockTooHighDoesNotLineUp() {
        TrailerHitch.HitchBlock kingpin = new TrailerHitch.HitchBlock(STANDARD_KINGPIN.ahead(), 0, 3);

        assertFalse(TrailerHitch.linesUp(kingpin, STANDARD_SADDLE, true, STANDARD_GAP));
    }

    @Test
    void kingpinThreeBlocksOffAlongTheTrainDoesNotLineUp() {
        TrailerHitch.HitchBlock kingpin = new TrailerHitch.HitchBlock(STANDARD_KINGPIN.ahead() + 3, 0, 2);

        assertFalse(TrailerHitch.linesUp(kingpin, STANDARD_SADDLE, true, STANDARD_GAP));
    }

    @Test
    void kingpinOneBlockOffAlongTheTrainStillLinesUp() {
        TrailerHitch.HitchBlock kingpin = new TrailerHitch.HitchBlock(STANDARD_KINGPIN.ahead() + 1, 0, 2);

        assertTrue(TrailerHitch.linesUp(kingpin, STANDARD_SADDLE, true, STANDARD_GAP));
    }

    @Test
    void trailerInFrontLinesUpWithTheTractorBehind() {
        // trailer axle at z 0, kingpin 4 blocks behind it at z 4; the tractor's leading bogey at z 6 (carriage spacing
        // 6, a one-bogey trailer has bogey spacing 0), its saddle at z 4, 2 blocks ahead of that bogey
        TrailerHitch.HitchBlock kingpin = new TrailerHitch.HitchBlock(TrailerHitch.ahead(4, 1), 0, 2);
        TrailerHitch.HitchBlock saddle = new TrailerHitch.HitchBlock(TrailerHitch.ahead(-2, 1), 0, 1);
        TrailerHitch.HitchBlock farSaddle = new TrailerHitch.HitchBlock(TrailerHitch.ahead(1, 1), 0, 1);

        assertTrue(TrailerHitch.linesUp(kingpin, saddle, false, 6));
        assertFalse(TrailerHitch.linesUp(kingpin, farSaddle, false, 6));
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

    /** The trailer cuts the corner more than the saddle does, so they come closer: its body may not get shorter. */
    @Test
    void trailerKeepsItsLengthBehindTheSaddle() {
        double[] axle = TrailerHitch.pulledAxle(new double[] {10, 65, 20}, new double[] {4, 64, 20}, 8);

        assertArrayEquals(new double[] {2, 64, 20}, axle, 1e-9);
    }

    @Test
    void trailerOnItsSaddleStaysWhereItIs() {
        double[] axle = {4, 64, 20};

        assertArrayEquals(axle, TrailerHitch.pulledAxle(new double[] {4, 65, 20}, axle, 8), 1e-9);
    }
}
