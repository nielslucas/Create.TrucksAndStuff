package net.forshen.createtrucksandstuff.track.mesh;

import java.util.Arrays;

/**
 * A flat polyline through sampled points with the distance along it. Beyond either end the line continues straight
 * along the direction of its end segment. Pure logic: no Minecraft types.
 */
public final class RailLine {
    /** The total length of the polyline. */
    public final double length;

    private final double[] xs;
    private final double[] zs;
    private final double[] distances;

    private RailLine(double[] xs, double[] zs, double[] distances) {
        this.xs = xs;
        this.zs = zs;
        this.distances = distances;
        this.length = distances[distances.length - 1];
    }

    /**
     * The line through the samples {@code (x[n], z[n])} in order. A sample equal to the one before it is dropped; fewer
     * than two distinct points throws {@link IllegalArgumentException}.
     */
    public static RailLine of(double[] x, double[] z) {
        double[] keptX = new double[x.length];
        double[] keptZ = new double[x.length];
        double[] distances = new double[x.length];
        int count = 0;

        for (int index = 0; index < x.length; index++) {
            if (count > 0 && x[index] == keptX[count - 1] && z[index] == keptZ[count - 1]) {
                continue;
            }

            if (count > 0) {
                distances[count] =
                        distances[count - 1] + Math.hypot(x[index] - keptX[count - 1], z[index] - keptZ[count - 1]);
            }

            keptX[count] = x[index];
            keptZ[count] = z[index];
            count++;
        }

        if (count < 2) {
            throw new IllegalArgumentException("A rail line needs at least two distinct points");
        }

        return new RailLine(Arrays.copyOf(keptX, count), Arrays.copyOf(keptZ, count), Arrays.copyOf(distances, count));
    }

    /** The point {@code {x, z}} at {@code distance} along the line. */
    public double[] point(double distance) {
        int segment = segmentAt(distance);
        double[] direction = segmentDirection(segment);
        double offset = distance - distances[segment];

        return new double[] {xs[segment] + direction[0] * offset, zs[segment] + direction[1] * offset};
    }

    /** The unit direction {@code {x, z}} of the line at {@code distance}. */
    public double[] direction(double distance) {
        return segmentDirection(segmentAt(distance));
    }

    /** The segment that holds {@code distance}; the first or last one outside the line. */
    private int segmentAt(double distance) {
        int lowest = 0;
        int highest = xs.length - 2;

        while (lowest < highest) {
            int middle = (lowest + highest) >>> 1;

            if (distances[middle + 1] > distance) {
                highest = middle;
                continue;
            }

            lowest = middle + 1;
        }

        return lowest;
    }

    private double[] segmentDirection(int segment) {
        double segmentLength = distances[segment + 1] - distances[segment];

        return new double[] {
            (xs[segment + 1] - xs[segment]) / segmentLength, (zs[segment + 1] - zs[segment]) / segmentLength
        };
    }
}
