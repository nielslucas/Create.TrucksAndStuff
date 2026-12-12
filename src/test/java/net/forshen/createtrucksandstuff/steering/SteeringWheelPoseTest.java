package net.forshen.createtrucksandstuff.steering;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.forshen.createtrucksandstuff.steering.SteeringWheelPose.Front;
import org.junit.jupiter.api.Test;

class SteeringWheelPoseTest {
    @Test
    void wheelFollowsTheFrontWheelsThreeTimesAsFar() {
        assertEquals(120f, SteeringWheelPose.wheelDegrees(40f, true), 1e-4);
        assertEquals(-30f, SteeringWheelPose.wheelDegrees(-10f, true), 1e-4);
    }

    @Test
    void wheelStaysStraightWithoutASteeringFrontAxle() {
        assertEquals(0f, SteeringWheelPose.wheelDegrees(25f, false), 1e-4);
    }

    @Test
    void frontBogeyIsTheLeadingOneWhenFacingForward() {
        assertEquals(Front.LEADING, SteeringWheelPose.front(true, false, true));
        assertEquals(Front.TRAILING, SteeringWheelPose.front(true, true, true));
    }

    @Test
    void sidewaysBlockHasNoFrontBogey() {
        assertEquals(Front.NONE, SteeringWheelPose.front(false, false, true));
    }

    @Test
    void oneBogeyCarriageHasNoFrontBogey() {
        assertEquals(Front.NONE, SteeringWheelPose.front(true, false, false));
    }

    @Test
    void leverForwardOnWBackOnS() {
        assertEquals(1f, SteeringWheelPose.leverTarget(true, true, false));
        assertEquals(-1f, SteeringWheelPose.leverTarget(true, false, true));
        assertEquals(0f, SteeringWheelPose.leverTarget(true, true, true));
        assertEquals(0f, SteeringWheelPose.leverTarget(true, false, false));
    }

    @Test
    void leverCentredWithoutDriver() {
        assertEquals(0f, SteeringWheelPose.leverTarget(false, true, false));
    }

    @Test
    void needleShowsSpeedAsAFractionOfTopSpeed() {
        assertEquals(0.5f, SteeringWheelPose.needleFraction(0.6, 1.2), 1e-4);
        assertEquals(0f, SteeringWheelPose.needleFraction(0, 1.2), 1e-4);
    }

    @Test
    void needleClampsAtFullScale() {
        assertEquals(1f, SteeringWheelPose.needleFraction(2.0, 1.2), 1e-4);
    }

    @Test
    void needleRestsWhenTopSpeedIsZero() {
        assertEquals(0f, SteeringWheelPose.needleFraction(0.5, 0), 1e-4);
    }
}
