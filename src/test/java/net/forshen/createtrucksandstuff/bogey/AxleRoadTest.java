package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import net.forshen.createtrucksandstuff.bogey.AxleRoad.Point;
import org.junit.jupiter.api.Test;

/** From points on the road to the pose of each axle. North is yaw 0, and a bogey's yaw is its body's viewYRot + 90. */
class AxleRoadTest {
    private static final float TOLERANCE = 0.001f;
    private static final float NORTH_VIEW = -90;

    @Test
    void flatRoadEqualsRigid() {
        // pose yaw, forward x, forward z
        double[][] directions = {{0, 0, -1}, {-90, 1, 0}, {-180, 0, 1}, {-270, -1, 0}};

        for (double[] direction : directions) {
            float yaw = (float) direction[0];
            List<Point> points = new ArrayList<>();

            for (int forward = 3; forward >= -3; forward -= 2) {
                points.add(new Point(direction[1] * forward, 0, direction[2] * forward));
            }

            assertPoses(AxlePose.rigid(new float[] {-2, 0, 2}, 0), AxleRoad.poses(points, yaw, yaw - 90, 0));
        }
    }

    @Test
    void frontAxleGetsTheFrontPoint() {
        List<AxlePose> poses = AxleRoad.poses(northbound(1, 0, 0, 0), 0, NORTH_VIEW, 0);

        assertPose(new AxlePose(2, 0.375f, 26.565f, 0), poses.get(0));
        assertPose(new AxlePose(0, 0, 0, 0), poses.get(1));
        assertPose(new AxlePose(-2, 0, 0, 0), poses.get(2));
    }

    @Test
    void limitsTravelDown() {
        assertEquals(-1, AxleRoad.poses(northbound(-2, -2, 0, 0), 0, NORTH_VIEW, 0).get(0).height(), TOLERANCE);
    }

    @Test
    void limitsFollowTheBody() {
        List<AxlePose> poses = AxleRoad.poses(northbound(3, 1, -1, -3), 0, NORTH_VIEW, 45);

        assertPose(new AxlePose(2, 2, 45, 0), poses.get(0));
        assertPose(new AxlePose(0, 0, 45, 0), poses.get(1));
        assertPose(new AxlePose(-2, -2, 45, 0), poses.get(2));
    }

    @Test
    void eachAxleSteersByItself() {
        double turn = Math.toRadians(10);
        List<Point> points = List.of(new Point(2 * Math.sin(turn), 0, -1 - 2 * Math.cos(turn)), new Point(0, 0, -1),
            new Point(0, 0, 1), new Point(0, 0, 3));
        List<AxlePose> poses = AxleRoad.poses(points, 0, NORTH_VIEW, 0);

        assertEquals(-10, poses.get(0).steeringAngle(), TOLERANCE);
        assertEquals(0, poses.get(2).steeringAngle(), TOLERANCE);
    }

    @Test
    void sidewaysIsDropped() {
        List<Point> shifted = northbound(0, 0, 0, 0).stream()
            .map(point -> new Point(point.x() + 0.5, point.y(), point.z()))
            .toList();

        assertPoses(AxlePose.rigid(new float[] {-2, 0, 2}, 0), AxleRoad.poses(shifted, 0, NORTH_VIEW, 0));
    }

    @Test
    void blendIsHalfway() {
        List<Point> blended = AxleRoad.blend(List.of(new Point(0, 0, 0)), List.of(new Point(2, 1, -4)), 0.5f);

        assertEquals(List.of(new Point(1, 0.5, -2)), blended);
    }

    @Test
    void drivesInSmallSteps() {
        List<Double> steps = new ArrayList<>();
        double travelled = AxleRoad.driveInSteps(-3, step -> {
            steps.add(step);

            return step;
        });

        assertEquals(-3, travelled, TOLERANCE);
        assertEquals(24, steps.size());
        steps.forEach(step -> assertEquals(-0.125, step, TOLERANCE));
    }

    @Test
    void stopsWhereTheRoadEnds() {
        double[] roadLeft = {1.3};
        double travelled = AxleRoad.driveInSteps(3, step -> {
            double moved = Math.min(step, roadLeft[0]);

            roadLeft[0] -= moved;

            return moved;
        });

        assertEquals(1.3, travelled, TOLERANCE);
    }

    @Test
    void standingStillTakesNoSteps() {
        assertEquals(0, AxleRoad.driveInSteps(0, step -> 1), TOLERANCE);
    }

    /** Four road points of three axles heading north, front first, at the given heights. */
    private static List<Point> northbound(double... heights) {
        List<Point> points = new ArrayList<>();

        for (int index = 0; index < heights.length; index++) {
            points.add(new Point(0, heights[index], -3 + 2 * index));
        }

        return points;
    }

    private static void assertPoses(List<AxlePose> expected, List<AxlePose> actual) {
        assertEquals(expected.size(), actual.size());

        for (int index = 0; index < expected.size(); index++) {
            assertPose(expected.get(index), actual.get(index));
        }
    }

    private static void assertPose(AxlePose expected, AxlePose actual) {
        assertEquals(expected.forward(), actual.forward(), TOLERANCE, "forward");
        assertEquals(expected.height(), actual.height(), TOLERANCE, "height");
        assertEquals(expected.slope(), actual.slope(), TOLERANCE, "slope");
        assertEquals(expected.steeringAngle(), actual.steeringAngle(), TOLERANCE, "steering");
    }
}
