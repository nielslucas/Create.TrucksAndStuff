package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class TruckSteeringTest {
    private static final float TOLERANCE = 0.001f;

    @Test
    void straightTruckSteersZeroInEveryDirection() {
        for (float viewYRot : new float[] {0, 90, 180, -90, 270, -180}) {
            assertEquals(0, TruckSteering.steeringAngle(viewYRot + 90, viewYRot), TOLERANCE, "viewYRot " + viewYRot);
        }
    }

    @Test
    void smallTurnsPassThrough() {
        assertEquals(15, TruckSteering.steeringAngle(105, 0), TOLERANCE);
        assertEquals(-15, TruckSteering.steeringAngle(75, 0), TOLERANCE);
    }

    @Test
    void wrapsAroundTheSeam() {
        // body yaw -179 (viewYRot -269), bogey 179: 2 degrees apart, not 358
        assertEquals(-2, TruckSteering.steeringAngle(179, -269), TOLERANCE);
        assertEquals(2, TruckSteering.steeringAngle(-179, 89), TOLERANCE);
    }

    @Test
    void aBogeyFacingBackwardsSteersTheSameWay() {
        assertEquals(15, TruckSteering.steeringAngle(105 + 180, 0), TOLERANCE);
        assertEquals(-15, TruckSteering.steeringAngle(75 - 180, 0), TOLERANCE);
    }

    @Test
    void limitedToForty() {
        assertEquals(40, TruckSteering.steeringAngle(90 + 70, 0), TOLERANCE);
        assertEquals(-40, TruckSteering.steeringAngle(90 - 70, 0), TOLERANCE);
    }

    @Test
    void anglesAtTheEdges() {
        assertEquals(0, TruckSteering.steeringAngle(90 + 180, 0), TOLERANCE);
        assertEquals(0, TruckSteering.steeringAngle(90 + 720, 0), TOLERANCE);
        assertEquals(40, TruckSteering.steeringAngle(90 + 90, 0), TOLERANCE);
        assertEquals(-40, TruckSteering.steeringAngle(90 - 90, 0), TOLERANCE);
    }

    @Test
    void poseYawFacesTheBody() {
        for (float viewYRot : new float[] {0, 90, -90, 180}) {
            for (float difference : new float[] {0, 15, -15, 70}) {
                float poseYaw = TruckSteering.poseYaw(viewYRot + 90 + difference, viewYRot);
                float wrapped = ((poseYaw - TruckSteering.bodyYaw(viewYRot)) % 360 + 540) % 360 - 180;

                assertEquals(0, wrapped, TOLERANCE,
                    "viewYRot " + viewYRot + " difference " + difference);
            }
        }
    }

    @Test
    void poseYawKeepsABackwardsBogeyBackwards() {
        float poseYaw = TruckSteering.poseYaw(90 + 180 + 15, 0);
        float wrapped = ((poseYaw - 270) % 360 + 540) % 360 - 180;

        assertEquals(0, wrapped, TOLERANCE);
    }

    @Test
    void takeWithoutOfferIsZero() {
        assertEquals(0, TruckSteering.take(), TOLERANCE);
    }

    @Test
    void takeClears() {
        TruckSteering.offer(12);

        assertEquals(12, TruckSteering.take(), TOLERANCE);
        assertEquals(0, TruckSteering.take(), TOLERANCE);
    }

    @Test
    void anglesDoNotCrossThreads() throws InterruptedException {
        float[] seen = new float[1];
        Thread other = new Thread(() -> seen[0] = TruckSteering.take());

        TruckSteering.offer(25);
        other.start();
        other.join();

        assertEquals(0, seen[0], TOLERANCE);
        assertEquals(25, TruckSteering.take(), TOLERANCE);
    }
}
