package net.forshen.createtrucksandstuff.track.slope;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.jetbrains.annotations.Nullable;

/**
 * Height profile of a stepped road slope that follows the blocks under it: every block column (cell) the road passes
 * over gets one height, rounded to half a block, the same for the middle of the road and both rails. Each path is split
 * into runs of equal height, so each rail steps where it crosses its own block edge. The truck drives the middle path
 * and rolls over each step on a 45 degree ramp centred on the edge. Pure logic: no Minecraft types.
 */
public final class SteppedSlope {
    public static final double STEP = 0.5;

    /** The middle of the road: what the truck drives. */
    public final SteppedPath middle;

    private final Map<Long, Double> cellHeights;

    private SteppedSlope(SteppedPath middle, Map<Long, Double> cellHeights) {
        this.middle = middle;
        this.cellHeights = cellHeights;
    }

    /** Heights {@code y} of the curve per sample, and the three paths sampled at the same bezier {@code t}. */
    public static SteppedSlope of(double[] y, BlockPath middle, BlockPath firstRail, BlockPath secondRail) {
        List<BlockPath> paths = List.of(middle, firstRail, secondRail);
        Map<Long, Double> cellHeights = new HashMap<>();

        // the ends keep their exact heights, so the curve meets the track beyond it
        for (BlockPath path : paths) {
            if (path.stretches.isEmpty()) {
                continue;
            }

            cellHeights.putIfAbsent(cellKey(path.stretches.getFirst()), y[0]);
            cellHeights.putIfAbsent(cellKey(path.stretches.getLast()), y[y.length - 1]);
        }

        for (BlockPath path : paths) {
            for (BlockPath.Stretch stretch : path.stretches) {
                double middleDistance = (stretch.startDistance() + stretch.endDistance()) / 2;
                double middleY = interpolate(y, path.tAt(middleDistance) * (y.length - 1));

                // rounded in absolute height, so both copies Create keeps of a curve (one per direction) agree
                cellHeights.putIfAbsent(cellKey(stretch), Math.round(middleY / STEP) * STEP);
            }
        }

        return new SteppedSlope(steppedPath(middle, cellHeights), cellHeights);
    }

    /** The height of a block column one of the three paths enters, or null when none does. */
    public @Nullable Double knownCellHeight(int cellX, int cellZ) {
        return cellHeights.get(cellKey(cellX, cellZ));
    }

    /**
     * Stepped height of the middle path at bezier {@code t}: the height of its run, or part way up the 45 degree ramp
     * a wheel rolls over a step, as long as the step is high and centred on the edge. The drawn step stays square.
     */
    public double heightAt(double t) {
        List<Run> runs = middle.runs;
        double distance = middle.path.distanceAt(t);
        int index = 0;

        while (index < runs.size() - 1 && distance >= runs.get(index).endDistance) {
            index++;
        }

        Run run = runs.get(index);
        boolean hasEdgeBefore = index > 0;
        boolean hasEdgeAfter = index < runs.size() - 1;
        boolean edgeBeforeIsNearer = distance - run.startDistance <= run.endDistance - distance;
        int edgeRun = hasEdgeBefore && (edgeBeforeIsNearer || !hasEdgeAfter) ? index : index + 1;

        if (edgeRun >= runs.size()) {
            return run.height;
        }

        Run after = runs.get(edgeRun);
        double halfRamp = Math.abs(after.step) / 2;

        if (Math.abs(distance - after.startDistance) >= halfRamp) {
            return run.height;
        }

        double fraction = (distance - (after.startDistance - halfRamp)) / (2 * halfRamp);
        double before = after.height - after.step;

        return before + after.step * fraction;
    }

    private static SteppedPath steppedPath(BlockPath path, Map<Long, Double> cellHeights) {
        List<Run> runs = new ArrayList<>();

        for (BlockPath.Stretch stretch : path.stretches) {
            double height = cellHeights.get(cellKey(stretch));

            if (runs.isEmpty()) {
                runs.add(new Run(stretch.startDistance(), stretch.endDistance(), height, 0, null));
                continue;
            }

            Run previous = runs.getLast();

            if (previous.height == height) {
                runs.set(runs.size() - 1,
                    new Run(previous.startDistance, stretch.endDistance(), height, previous.step, previous.startEdge));
                continue;
            }

            runs.add(new Run(stretch.startDistance(), stretch.endDistance(), height, height - previous.height,
                stretch.entry()));
        }

        return new SteppedPath(path, List.copyOf(runs));
    }

    private static long cellKey(BlockPath.Stretch stretch) {
        return cellKey(stretch.cellX(), stretch.cellZ());
    }

    private static long cellKey(int cellX, int cellZ) {
        return ((long) cellX << 32) ^ (cellZ & 0xFFFFFFFFL);
    }

    private static double interpolate(double[] values, double sample) {
        int lower = (int) Math.floor(sample);

        if (lower >= values.length - 1) {
            return values[values.length - 1];
        }

        double fraction = sample - lower;

        return values[lower] + (values[lower + 1] - values[lower]) * fraction;
    }

    /** One path over the blocks, split into runs of equal height. */
    public record SteppedPath(BlockPath path, List<Run> runs) {}

    /**
     * Stretches of one path at one height. {@code step} is the height change from the run before (0 for the first);
     * {@code startEdge} the grid line where it starts (null for the first).
     */
    public record Run(double startDistance, double endDistance, double height, double step,
        BlockPath.@Nullable Edge startEdge) {
    }
}
