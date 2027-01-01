package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class BodyDepthTest {
    private static final double TOLERANCE = 1e-9;

    @Test
    void noneIsLevelEverywhere() {
        assertEquals(0, BodyDepth.NONE.ahead(5, 4), 0);
    }

    /** The first anchor is the front: a saddle behind it lies less deep when only the front is in the mud. */
    @Test
    void followsTheSlopeOfTheBody() {
        BodyDepth frontInMud = new BodyDepth(0.5, 0.5, 0);

        assertEquals(0.5, frontInMud.ahead(0, 4), TOLERANCE);
        assertEquals(0.25, frontInMud.ahead(-2, 4), TOLERANCE);
        assertEquals(0, frontInMud.ahead(-4, 4), TOLERANCE);
    }

    @Test
    void anchorsOnOneSpotHaveNoSlope() {
        assertEquals(0.5, new BodyDepth(0.75, 0.5, 0).ahead(3, 0), TOLERANCE);
    }

    @Test
    void trailerHasTheSaddleOnTheSideOfItsKingpin() {
        assertEquals(new BodyDepth(0.5, 0, 0), BodyDepth.trailer(0.5, 0, true));
        assertEquals(new BodyDepth(0, 0, 0.5), BodyDepth.trailer(0.5, 0, false));
    }
}
