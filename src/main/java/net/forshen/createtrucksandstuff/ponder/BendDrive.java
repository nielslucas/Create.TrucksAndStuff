package net.forshen.createtrucksandstuff.ponder;

import net.forshen.createtrucksandstuff.fixedaxle.AxleLine;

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
 * @param rearSize the track size of the truck's rear axle; 0 keeps it on the main ruts
 * @param trailerSize the track size of the trailer's axle; 0 keeps it on the main ruts
 */
record BendDrive(double bendX, double roadZ, double radius, double wheelbase, double saddleDistance,
    double trailerLength, double rearSize, double trailerSize) {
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

    /** The axles, the saddle, and the angles from east towards north; the steering angle is against the truck. */
    record Pose(Point front, Point rear, Point saddle, Point trailerAxle, double truckAngle, double trailerAngle,
        double steeringAngle) {
    }

    /** With the front axle this far along the road, counted from the start of the bend. */
    Pose at(double distance) {
        Point front = roadAt(distance);
        Point rear = axleBehind(front, distance, wheelbase, rearSize);
        double truckAngle = front.angleFrom(rear);
        double radians = Math.toRadians(truckAngle);
        Point saddle = new Point(front.x - saddleDistance * Math.cos(radians),
            front.z + saddleDistance * Math.sin(radians));
        Point trailerAxle = axleBehind(saddle, distance - saddleDistance, trailerLength, trailerSize);

        return new Pose(front, rear, saddle, trailerAxle, truckAngle, saddle.angleFrom(trailerAxle),
            roadAngleAt(distance) - truckAngle);
    }

    // the place of an axle at this length behind a point, found by halving the stretch of road it is on
    private Point axleBehind(Point front, double alongRoad, double length, double size) {
        double near = alongRoad;
        double far = alongRoad - 2 * length;

        for (int step = 0; step < SEARCH_STEPS; step++) {
            double middle = (near + far) / 2;

            if (axleAt(middle, size).distanceTo(front) < length) {
                near = middle;
                continue;
            }

            far = middle;
        }

        return axleAt(far, size);
    }

    private Point axleAt(double distance, double size) {
        double[] place = AxleLine.place(offset -> {
            Point point = roadAt(distance + offset);

            return new double[] {point.x, point.z};
        }, size);

        return new Point(place[0], place[1]);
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
