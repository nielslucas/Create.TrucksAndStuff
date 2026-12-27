package net.forshen.createtrucksandstuff.ponder;

/**
 * Where a truck and its trailer are on a road that goes east, bends left and goes north. All sizes are in blocks.
 * Pure Java so it can be unit tested.
 *
 * @param bendX x where the bend starts
 * @param roadZ z of the middle of the road before the bend
 * @param radius radius of the bend
 * @param wheelbase from the truck's front axle to its rear axle
 * @param saddleDistance from the truck's front axle to its saddle
 * @param trailerLength from the kingpin to the trailer's axle
 */
record BendDrive(double bendX, double roadZ, double radius, double wheelbase, double saddleDistance,
    double trailerLength) {
    private static final int SEARCH_STEPS = 30;

    record Point(double x, double z) {
        double distanceTo(Point other) {
            return Math.hypot(other.x - x, other.z - z);
        }

        /** The angle from east towards north, in degrees, that points from the other point to this one. */
        double angleFrom(Point other) {
            return Math.toDegrees(Math.atan2(other.z - z, x - other.x));
        }
    }

    /** The front axle, the saddle, and the angles from east towards north; the steering angle is against the truck. */
    record Pose(Point front, Point saddle, double truckAngle, double trailerAngle, double steeringAngle) {
    }

    /** With the front axle this far along the road, counted from the start of the bend. */
    Pose at(double distance) {
        Point front = roadAt(distance);
        double truckAngle = front.angleFrom(roadAt(distance - wheelbase));
        double radians = Math.toRadians(truckAngle);
        Point saddle = new Point(front.x - saddleDistance * Math.cos(radians),
            front.z + saddleDistance * Math.sin(radians));
        double trailerAngle = saddle.angleFrom(trailerAxle(saddle, distance - saddleDistance));

        return new Pose(front, saddle, truckAngle, trailerAngle, roadAngleAt(distance) - truckAngle);
    }

    // the point on the road at trailer length from the saddle, found by halving the stretch it is in
    private Point trailerAxle(Point saddle, double saddleAlongRoad) {
        double near = saddleAlongRoad;
        double far = saddleAlongRoad - 2 * trailerLength;

        for (int step = 0; step < SEARCH_STEPS; step++) {
            double middle = (near + far) / 2;

            if (roadAt(middle).distanceTo(saddle) < trailerLength) {
                near = middle;
                continue;
            }

            far = middle;
        }

        return roadAt(far);
    }

    private Point roadAt(double distance) {
        if (distance < 0) {
            return new Point(bendX + distance, roadZ);
        }

        double angle = Math.min(distance / radius, Math.PI / 2);
        double pastBend = Math.max(0, distance - radius * Math.PI / 2);

        return new Point(bendX + radius * Math.sin(angle), roadZ - radius * (1 - Math.cos(angle)) - pastBend);
    }

    private double roadAngleAt(double distance) {
        return Math.toDegrees(Math.clamp(distance / radius, 0, Math.PI / 2));
    }
}
