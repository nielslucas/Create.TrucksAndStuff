package net.forshen.createtrucksandstuff.fixedaxle;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** The one number that says how far a fixed axle cuts a corner. */
class TrackSizeTest {
    private static final double EXACT = 1e-9;

    @Test
    void roundsToHalfBlocks() {
        assertEquals(5, TrackSize.rounded(5.2), EXACT);
        assertEquals(9.5, TrackSize.rounded(9.3), EXACT);
    }

    @Test
    void saddleAboveTheRearAxleAddsTheWholeTruck() {
        assertEquals(Math.sqrt(89), TrackSize.trailer(5, 0, 8), EXACT);
    }

    @Test
    void saddleAboveTheFrontAxleAddsNothing() {
        assertEquals(8, TrackSize.trailer(5, 5, 8), EXACT);
    }

    @Test
    void steeringTruckAddsNothing() {
        assertEquals(8, TrackSize.trailer(0, 0, 8), EXACT);
    }

    @Test
    void saddleFarOutsideTheAxlesAddsNothing() {
        assertEquals(8, TrackSize.trailer(3, 5, 8), EXACT);
    }
}
