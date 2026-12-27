package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Where each axle of a bogey is drawn, and the drive shafts between them. */
class AxlePoseTest {
    private static final float TOLERANCE = 0.001f;
    private static final float SHAFT_HEIGHT = 1.375f;

    @Test
    void rigidAxlesStandInARow() {
        List<AxlePose> poses = AxlePose.rigid(new float[] {-2, 0, 2}, 12);

        assertEquals(3, poses.size());
        assertEquals(2, poses.get(0).forward(), TOLERANCE);
        assertEquals(-2, poses.get(2).forward(), TOLERANCE);

        for (AxlePose pose : poses) {
            assertEquals(0, pose.height(), TOLERANCE);
            assertEquals(0, pose.slope(), TOLERANCE);
            assertEquals(12, pose.steeringAngle(), TOLERANCE);
        }
    }

    @Test
    void rigidShaftIsStraight() {
        List<ShaftPose> shafts = ShaftPose.between(AxlePose.rigid(new float[] {-1, 1}, 0), SHAFT_HEIGHT);

        assertEquals(1, shafts.size());
        assertShaft(SHAFT_HEIGHT, 0, 0, 1, shafts.get(0));
    }

    @Test
    void shaftReachesARaisedAxle() {
        List<AxlePose> poses = List.of(new AxlePose(1, 0.25f, 0, 0), new AxlePose(-1, 0, 0, 0));

        assertShaft(1.5f, 0, 14.036f, 1.0308f, ShaftPose.between(poses, SHAFT_HEIGHT).get(0));
    }

    @Test
    void shaftOnAnEvenSlopeStaysOneBlockLong() {
        float cosine = (float) Math.cos(Math.toRadians(30));
        List<AxlePose> poses = List.of(new AxlePose(cosine, 0.5f, 30, 0), new AxlePose(-cosine, -0.5f, 30, 0));
        ShaftPose shaft = ShaftPose.between(poses, SHAFT_HEIGHT).get(0);

        assertEquals(30, shaft.slope(), TOLERANCE);
        assertEquals(1, shaft.length(), TOLERANCE);
    }

    @Test
    void oneAxleHasNoShaft() {
        assertTrue(ShaftPose.between(AxlePose.rigid(new float[] {0}, 0), SHAFT_HEIGHT).isEmpty());
    }

    @Test
    void blendIsBetweenTheTwoTicks() {
        List<AxlePose> previous = List.of(new AxlePose(1, 0, 4, -10));
        List<AxlePose> current = List.of(new AxlePose(3, 1, 8, 10));

        assertEquals(List.of(new AxlePose(1.5f, 0.25f, 5, -5)), AxlePose.blend(previous, current, 0.25f));
    }

    @Test
    void blendWithAnotherNumberOfAxlesGivesTheCurrentOnes() {
        List<AxlePose> current = AxlePose.rigid(new float[] {-1, 1}, 0);

        assertEquals(current, AxlePose.blend(List.of(), current, 0.5f));
    }

    private static void assertShaft(float y, float z, float slope, float length, ShaftPose shaft) {
        assertEquals(y, shaft.y(), TOLERANCE, "y");
        assertEquals(z, shaft.z(), TOLERANCE, "z");
        assertEquals(slope, shaft.slope(), TOLERANCE, "slope");
        assertEquals(length, shaft.length(), TOLERANCE, "length");
    }
}
