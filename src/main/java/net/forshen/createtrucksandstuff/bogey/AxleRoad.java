package net.forshen.createtrucksandstuff.bogey;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * Turns points on the road under a bogey into a pose for each axle. Every axle stands between two points, as Create
 * does for a whole bogey, and neighbouring axles share a point. Pure Java so it can be unit tested.
 */
public final class AxleRoad {
    /** How far an axle can move up and down against the truck body, in blocks. */
    private static final double MAX_UP = 6 / 16d;
    private static final double MAX_DOWN = 1;
    private static final double LONGEST_STEP = 1 / 8d;
    private static final double TOLERANCE = 0.0001;

    private AxleRoad() {
    }

    /** A point on the road relative to the middle of the bogey, in blocks along the world's axes. */
    public record Point(double x, double y, double z) {
    }

    /**
     * Drives a distance in small steps, until it is covered or the road ends. Create works out one step along a bend as
     * a straight line, so a whole block at once ends up in the wrong place there.
     *
     * @param drive drives one step (backwards is negative) and returns how far it got
     * @return the distance that was covered
     */
    public static double driveInSteps(double distance, DoubleUnaryOperator drive) {
        int stepCount = (int) Math.ceil(Math.abs(distance) / LONGEST_STEP);
        double travelled = 0;

        for (int stepIndex = 0; stepIndex < stepCount; stepIndex++) {
            double step = distance / stepCount;
            double moved = drive.applyAsDouble(step);

            travelled += moved;

            if (Math.abs(step - moved) > TOLERANCE) {
                break;
            }
        }

        return travelled;
    }

    /** The points between those of the previous and the current tick. */
    public static List<Point> blend(List<Point> previous, List<Point> current, float partialTicks) {
        List<Point> points = new ArrayList<>();

        for (int index = 0; index < current.size(); index++) {
            Point from = previous.get(index);
            Point to = current.get(index);

            points.add(new Point(from.x + (to.x - from.x) * partialTicks, from.y + (to.y - from.y) * partialTicks,
                from.z + (to.z - from.z) * partialTicks));
        }

        return points;
    }

    /**
     * The pose of each axle, front first. How far an axle is beside the body is left out: axles stay straight under
     * the truck.
     *
     * @param points one more than there are axles, front first
     * @param poseYaw the yaw the bogey is drawn with, see {@link TruckSteering#poseYaw}
     * @param viewYRot the truck body's view rotation
     * @param bodySlope the truck body's slope in degrees, positive with the front up
     */
    public static List<AxlePose> poses(List<Point> points, float poseYaw, float viewYRot, float bodySlope) {
        List<AxlePose> poses = new ArrayList<>();
        double forwardX = -Math.sin(Math.toRadians(poseYaw));
        double forwardZ = -Math.cos(Math.toRadians(poseYaw));
        double bodyRise = Math.tan(Math.toRadians(bodySlope));

        for (int index = 0; index + 1 < points.size(); index++) {
            Point front = points.get(index);
            Point rear = points.get(index + 1);
            double offsetX = front.x - rear.x;
            double offsetZ = front.z - rear.z;
            double forward = (front.x + rear.x) / 2 * forwardX + (front.z + rear.z) / 2 * forwardZ;
            double bodyHeight = forward * bodyRise;
            double height = Math.max(bodyHeight - MAX_DOWN, Math.min(bodyHeight + MAX_UP, (front.y + rear.y) / 2));
            double slope = Math.toDegrees(Math.atan2(front.y - rear.y, Math.hypot(offsetX, offsetZ)));
            // the same yaw as CarriageBogey#updateAngles gives a bogey
            float axleYaw = (float) -(Math.toDegrees(Math.atan2(offsetZ, offsetX)) + 90);

            poses.add(new AxlePose((float) forward, (float) height, (float) slope,
                TruckSteering.steeringAngle(axleYaw, viewYRot)));
        }

        return poses;
    }
}
