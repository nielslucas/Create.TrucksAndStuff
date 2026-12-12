package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The garage door sits on the depot's side that faces its track, and follows the station flag. */
public class DoorFacingTest {
    @Test
    void facesTheTrackOnTheLongerAxis() {
        assertEquals(DoorFacing.EAST, DoorFacing.towards(3, 1));
        assertEquals(DoorFacing.WEST, DoorFacing.towards(-3, 1));
        assertEquals(DoorFacing.SOUTH, DoorFacing.towards(1, 4));
        assertEquals(DoorFacing.NORTH, DoorFacing.towards(0, -2));
    }

    @Test
    void tieGoesToTheXAxis() {
        assertEquals(DoorFacing.EAST, DoorFacing.towards(2, 2));
        assertEquals(DoorFacing.WEST, DoorFacing.towards(-2, 2));
    }

    @Test
    void armFollowsTheFlag() {
        assertEquals(0f, DoorFacing.armAngleDegrees(0f), 1e-4f);
        assertEquals(-90f, DoorFacing.armAngleDegrees(1f), 1e-4f);
        assertEquals(0f, DoorFacing.armAngleDegrees(-0.2f), 1e-4f);
        assertEquals(-90f, DoorFacing.armAngleDegrees(1.3f), 1e-4f);
        assertTrue(DoorFacing.armAngleDegrees(0.25f) > DoorFacing.armAngleDegrees(0.5f));
        assertTrue(DoorFacing.armAngleDegrees(0.5f) > DoorFacing.armAngleDegrees(0.75f));
    }

    @Test
    void rotationTurnsASouthFacingModelTowardsTheSide() {
        assertEquals(0f, DoorFacing.SOUTH.yRotDegrees());
        assertEquals(90f, DoorFacing.EAST.yRotDegrees());
        assertEquals(180f, DoorFacing.NORTH.yRotDegrees());
        assertEquals(270f, DoorFacing.WEST.yRotDegrees());
    }
}
