package net.forshen.createtrucksandstuff.track.slope;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * A path (the middle of a road or one of its rails) over the block grid: the stretches it spends in each block column
 * (cell), in path order, and the grid line it crossed to come into each. Built from samples at even bezier steps, so a
 * bezier {@code t} maps straight onto a sample. Pure logic: no Minecraft types.
 */
public final class BlockPath {
    /** Shorter stretches are dropped: a path through a block corner crosses both lines at once. */
    private static final double MINIMUM_STRETCH = 1e-9;

    /** Horizontal (x/z) length along the path. */
    public final double length;
    public final List<Stretch> stretches;
    /** Horizontal distance along the path from its start, per sample. */
    private final double[] distances;

    private BlockPath(double[] distances, List<Stretch> stretches) {
        this.distances = distances;
        this.stretches = List.copyOf(stretches);
        length = distances[distances.length - 1];
    }

    /** Samples of the path at bezier {@code t = index / (samples - 1)}; at least two. */
    public static BlockPath of(double[] x, double[] z) {
        int last = x.length - 1;
        double[] distances = new double[x.length];

        for (int index = 1; index <= last; index++) {
            distances[index] = distances[index - 1] + Math.hypot(x[index] - x[index - 1], z[index] - z[index - 1]);
        }

        List<Stretch> stretches = new ArrayList<>();
        int cellX = startCell(x[0], x[1]);
        int cellZ = startCell(z[0], z[1]);
        double stretchStart = 0;
        Edge entry = null;

        for (int index = 0; index < last; index++) {
            List<Crossing> crossings = new ArrayList<>();

            addCrossings(crossings, Axis.X, x[index], x[index + 1]);
            addCrossings(crossings, Axis.Z, z[index], z[index + 1]);
            crossings.sort(Comparator.comparingDouble(Crossing::fraction));

            for (Crossing crossing : crossings) {
                double span = distances[index + 1] - distances[index];
                double distance = distances[index] + crossing.fraction * span;

                addStretch(stretches, new Stretch(cellX, cellZ, stretchStart, distance, entry));
                entry = crossing.edge;
                stretchStart = distance;
                cellX += entry.axis == Axis.X ? entry.direction : 0;
                cellZ += entry.axis == Axis.Z ? entry.direction : 0;
            }
        }

        addStretch(stretches, new Stretch(cellX, cellZ, stretchStart, distances[last], entry));

        return new BlockPath(distances, stretches);
    }

    public double distanceAt(double t) {
        double sample = Math.clamp(t, 0, 1) * (distances.length - 1);
        int lower = (int) Math.floor(sample);

        if (lower >= distances.length - 1) {
            return length;
        }

        double fraction = sample - lower;

        return distances[lower] + (distances[lower + 1] - distances[lower]) * fraction;
    }

    /** Bezier {@code t} at a distance along the path (the table only grows, so a binary search finds it). */
    public double tAt(double distance) {
        int last = distances.length - 1;

        if (distance <= 0) {
            return 0;
        }

        if (distance >= length) {
            return 1;
        }

        int low = 0;
        int high = last;

        while (high - low > 1) {
            int middle = (low + high) >>> 1;

            if (distances[middle] <= distance) {
                low = middle;
                continue;
            }

            high = middle;
        }

        double span = distances[high] - distances[low];
        double sample = span <= 0 ? low : low + (distance - distances[low]) / span;

        return sample / last;
    }

    /** The cell a path starting on {@code from} moves into: a start on a grid line belongs to the side it heads to. */
    private static int startCell(double from, double next) {
        return next < from ? (int) Math.ceil(from) - 1 : (int) Math.floor(from);
    }

    /** Grid lines {@code k} with {@code from < k <= to} (moving up) or {@code to <= k < from} (moving down). */
    private static void addCrossings(List<Crossing> crossings, Axis axis, double from, double to) {
        if (to > from) {
            for (int line = (int) Math.floor(from) + 1; line <= (int) Math.floor(to); line++) {
                crossings.add(new Crossing((line - from) / (to - from), new Edge(axis, line, 1)));
            }

            return;
        }

        if (to == from) {
            return;
        }

        for (int line = (int) Math.ceil(from) - 1; line >= (int) Math.ceil(to); line--) {
            crossings.add(new Crossing((line - from) / (to - from), new Edge(axis, line, -1)));
        }
    }

    private static void addStretch(List<Stretch> stretches, Stretch stretch) {
        if (stretch.endDistance - stretch.startDistance <= MINIMUM_STRETCH) {
            return;
        }

        stretches.add(stretch);
    }

    public enum Axis {
        X,
        Z
    }

    /**
     * A grid line: {@code x = line} for {@link Axis#X}, {@code z = line} for {@link Axis#Z}, crossed while travelling
     * in {@code direction} (+1 or -1) along that axis.
     */
    public record Edge(Axis axis, double line, int direction) {
    }

    /** The part of the path in one cell; {@code entry} is null for the first stretch. */
    public record Stretch(int cellX, int cellZ, double startDistance, double endDistance, @Nullable Edge entry) {
    }

    private record Crossing(double fraction, Edge edge) {
    }
}
