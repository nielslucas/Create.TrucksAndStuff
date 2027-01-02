package net.forshen.createtrucksandstuff.ponder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** A truck and trailer on a road that goes east, bends left and goes north. */
class BendDriveTest {
    private static final double TOLERANCE = 0.001;
    private static final BendDrive DRIVE = new BendDrive(5, 12.5, 7.5, 5, 6, 6, 0, 0);
    private static final double BEND_LENGTH = 7.5 * Math.PI / 2;

    @Test
    void standsStraightBeforeTheBend() {
        BendDrive.Pose pose = DRIVE.at(-1);

        assertPoint(4, 12.5, pose.front());
        assertPoint(-2, 12.5, pose.saddle());
        assertEquals(0, pose.truckAngle(), TOLERANCE);
        assertEquals(0, pose.trailerAngle(), TOLERANCE);
        assertEquals(0, pose.steeringAngle(), TOLERANCE);
    }

    @Test
    void bothPointNorthFarBehindTheBend() {
        BendDrive.Pose pose = DRIVE.at(BEND_LENGTH + 20);

        assertPoint(12.5, -15, pose.front());
        assertPoint(12.5, -9, pose.saddle());
        assertEquals(90, pose.truckAngle(), TOLERANCE);
        assertEquals(90, pose.trailerAngle(), TOLERANCE);
    }

    @Test
    void theTrailerLagsBehindInTheBend() {
        BendDrive.Pose pose = DRIVE.at(BEND_LENGTH);

        assertTrue(pose.truckAngle() > pose.trailerAngle() + 20);
        assertTrue(pose.trailerAngle() > 0);
        assertTrue(pose.steeringAngle() > 0);
    }

    /** With a track size an axle runs inside the main ruts, a bigger one further; its distance to the front stays the same. */
    @Test
    void fixedAxlesCutTheCorner() {
        BendDrive drive = new BendDrive(5, 12.5, 7.5, 5, 6, 6, 5, 7.5);
        BendDrive.Pose truckInBend = drive.at(BEND_LENGTH / 2 + 5);
        BendDrive.Pose trailerInBend = drive.at(BEND_LENGTH / 2 + 11);
        double truckCut = 7.5 - fromMiddleOfBend(truckInBend.rear());
        double trailerCut = 7.5 - fromMiddleOfBend(trailerInBend.trailerAxle());

        assertEquals(5, truckInBend.front().distanceTo(truckInBend.rear()), TOLERANCE);
        assertEquals(6, trailerInBend.saddle().distanceTo(trailerInBend.trailerAxle()), TOLERANCE);
        assertTrue(truckCut > 0.5, "truck " + truckCut);
        assertTrue(trailerCut > truckCut + 0.3, "trailer " + trailerCut);
    }

    @Test
    void axlesWithoutASizeStayOnTheRoad() {
        BendDrive.Pose pose = DRIVE.at(BEND_LENGTH / 2 + 5);

        assertEquals(7.5, fromMiddleOfBend(pose.rear()), TOLERANCE);
    }

    private static double fromMiddleOfBend(BendDrive.Point point) {
        return Math.hypot(point.x() - 5, point.z() - 5);
    }

    private static void assertPoint(double x, double z, BendDrive.Point point) {
        assertEquals(x, point.x(), TOLERANCE, "x");
        assertEquals(z, point.z(), TOLERANCE, "z");
    }
}
