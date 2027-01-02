package net.forshen.createtrucksandstuff.ponder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A truck drives from soft ground onto deep ground that starts at x 8: the front axle goes down first. */
class SinkingDriveTest {
    private static final double TOLERANCE = 1e-9;
    private static final SinkingDrive DRIVE = new SinkingDrive(8, 0.5, 0.75, 5);

    @Test
    void standsLevelOnSoftGround() {
        assertEquals(0.5, DRIVE.rearDepth(1.5), TOLERANCE);
        assertEquals(0, DRIVE.tilt(1.5), TOLERANCE);
    }

    @Test
    void standsLevelAndLowerOnDeepGround() {
        assertEquals(0.75, DRIVE.rearDepth(8.5), TOLERANCE);
        assertEquals(0, DRIVE.tilt(8.5), TOLERANCE);
    }

    /** Ponder turns the east side up for a positive angle, and the front is to the east. */
    @Test
    void frontDipsWhileOnlyTheFrontAxleIsDeep() {
        assertEquals(-Math.toDegrees(Math.atan(0.25 / 5)), DRIVE.tilt(5), TOLERANCE);
    }

    @Test
    void goesDownWithoutAStep() {
        for (double rear = 1.5; rear < 8.5; rear += 0.1) {
            assertTrue(Math.abs(DRIVE.rearDepth(rear + 0.1) - DRIVE.rearDepth(rear)) < 0.05, "at " + rear);
        }
    }
}
