package net.forshen.createtrucksandstuff.fixedaxle;

/**
 * Where a fixed axle runs: the average of the road around it. In a bend that is inside the road, about as far as a real
 * trailer cuts the corner, and it is the same in both directions. Driving and drawing the ruts both ask it here, so the
 * wheels are always on their ruts. Pure Java so it can be unit tested.
 */
public final class AxleLine {
    private static final double LONGEST_STEP = 0.5;
    private static final double REACH_PER_SIZE = Math.sqrt(3);

    /** The middle of the road as {x, z}, by the distance from the axle's own place on it (backwards is negative). */
    @FunctionalInterface
    public interface Road {
        double[] at(double distance);
    }

    private AxleLine() {
    }

    /** How much road counts, before and behind the axle; with it, a long bend gives size² / (2 * radius) inwards. */
    public static double reach(double size) {
        return REACH_PER_SIZE * size;
    }

    /** The place {x, z} of an axle with this track size. */
    public static double[] place(Road road, double size) {
        double reach = reach(size);
        int steps = (int) Math.ceil(reach / LONGEST_STEP);

        if (steps == 0) {
            return road.at(0);
        }

        double totalX = 0;
        double totalZ = 0;

        for (int step = -steps; step <= steps; step++) {
            double[] point = road.at(reach * step / steps);
            double weight = Math.abs(step) == steps ? 0.5 : 1;

            totalX += point[0] * weight;
            totalZ += point[1] * weight;
        }

        return new double[] {totalX / (2 * steps), totalZ / (2 * steps)};
    }
}
