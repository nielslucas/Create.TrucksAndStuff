package net.forshen.createtrucksandstuff.bogey;

import net.forshen.createtrucksandstuff.bogey.AxleRoad.Point;

/**
 * Slides a road point to its new place over a few ticks, after the truck took another branch of a junction than the
 * point was on. Pure Java so it can be unit tested.
 */
final class BranchEasing {
    private static final Point NONE = new Point(0, 0, 0);
    /** The part of the offset that is left after each tick. */
    private static final double REMAINING = 0.7;
    /** An offset shorter than this, in blocks, is dropped. */
    private static final double SMALLEST_OFFSET = 0.01;

    private Point offset = NONE;

    /** Starts at the point as it was drawn last, to end at the target. */
    void start(Point drawn, Point target) {
        offset = new Point(drawn.x() - target.x(), drawn.y() - target.y(), drawn.z() - target.z());
    }

    /** Where the point is this tick; call it once per tick. */
    Point apply(Point target) {
        offset = new Point(offset.x() * REMAINING, offset.y() * REMAINING, offset.z() * REMAINING);

        if (Math.abs(offset.x()) + Math.abs(offset.y()) + Math.abs(offset.z()) < SMALLEST_OFFSET) {
            offset = NONE;

            return target;
        }

        return new Point(target.x() + offset.x(), target.y() + offset.y(), target.z() + offset.z());
    }
}
