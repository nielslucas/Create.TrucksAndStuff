package net.forshen.createtrucksandstuff.track.slope;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A road slope follows the blocks under it: every block column gets one height, rounded to half a block, the same for
 * both ruts and the truck. The heights come from Create's smooth curve, sampled at even bezier steps.
 */
class SteppedSlopeTest {
    private static final double RAIL_OFFSET = 1.12125;
    private static final double MIDDLE_Z = 0.5;

    @Test
    void straightSlopeStepsOnBlockEdges() {
        double[][] rows = straightSamples(8, 64, 1, 257);
        SteppedSlope slope = slope(rows);
        SteppedSlope.SteppedPath path = slope.middle;

        assertEquals(List.of(64.0, 64.5, 65.0), heights(path));
        assertEquals(3, path.runs().get(1).startDistance(), 1e-6);
        assertEquals(5, path.runs().get(2).startDistance(), 1e-6);
        assertEquals(0.5, path.runs().get(1).step(), 0);
        assertEquals(BlockPath.Axis.X, path.runs().get(1).startEdge().axis());

        for (BlockPath rail : List.of(firstRail(rows), secondRail(rows))) {
            assertEquals(List.of(64.0, 64.5, 65.0), heights(slope, rail));
        }
    }

    @Test
    void rampAt45DegreesCentredOnTheEdge() {
        SteppedSlope slope = straight(8, 64, 1, 257);
        BlockPath middle = slope.middle.path();

        assertEquals(64.0, slope.heightAt(middle.tAt(2.7)), 1e-9);
        assertEquals(64.15, slope.heightAt(middle.tAt(2.9)), 1e-6);
        assertEquals(64.25, slope.heightAt(middle.tAt(3.0)), 1e-6);
        assertEquals(64.35, slope.heightAt(middle.tAt(3.1)), 1e-6);
        assertEquals(64.5, slope.heightAt(middle.tAt(3.3)), 1e-9);
    }

    @Test
    void endsKeepTheirExactHeight() {
        SteppedSlope slope = straight(8, 64, 1, 257);
        BlockPath middle = slope.middle.path();

        assertEquals(64.0, slope.heightAt(0), 0);
        assertEquals(65.0, slope.heightAt(1), 0);
        assertEquals(64.0, slope.heightAt(middle.tAt(0.03)), 0);
        assertEquals(65.0, slope.heightAt(middle.tAt(7.97)), 0);
    }

    @Test
    void descendingCurveStepsDown() {
        assertEquals(List.of(65.0, 64.5, 64.0), heights(straight(8, 65, -1, 257).middle));
    }

    @Test
    void shortSteepCurveGetsOneBigStep() {
        SteppedSlope slope = straight(2, 64, 1, 65);

        assertEquals(List.of(64.0, 65.0), heights(slope.middle));
        assertEquals(64.5, slope.heightAt(0.5), 1e-6);
    }

    @Test
    void reversedCurveGivesMirroredSteps() {
        for (double[] lengthAndRise : new double[][] {{8, 1}, {12, 2}, {12, 3}}) {
            double[][] samples = straightSamples(lengthAndRise[0], 64, lengthAndRise[1], 257);
            SteppedSlope forward = slope(samples);
            double[][] reversed = new double[samples.length][];

            for (int index = 0; index < samples.length; index++) {
                reversed[index] = reverse(samples[index]);
            }

            // travelling the other way, the rail on the first side is the forward second rail
            double[] firstRailZ = reversed[4];

            reversed[4] = reversed[6];
            reversed[6] = firstRailZ;

            SteppedSlope backward = slope(reversed);

            assertEquals(heights(forward.middle).reversed(), heights(backward.middle));
            assertEquals(heights(forward, secondRail(samples)).reversed(), heights(backward, firstRail(reversed)));
        }
    }

    @Test
    void bendRailsStepAtTheirOwnBlockEdges() {
        double[][] rows = bendRows(2);
        SteppedSlope slope = slope(rows);
        SteppedSlope.SteppedPath middle = slope.middle;

        assertEquals(64.0, heights(middle).getFirst(), 0);
        assertEquals(66.0, heights(middle).getLast(), 0);

        for (SteppedSlope.Run run : middle.runs().subList(1, middle.runs().size())) {
            assertNotNull(run.startEdge());
        }

        for (BlockPath rail : List.of(firstRail(rows), secondRail(rows))) {
            assertEquals(64.0, heights(slope, rail).getFirst(), 0);
            assertEquals(66.0, heights(slope, rail).getLast(), 0);
        }

        assertTrue(Math.abs(tOfFirstStep(slope, firstRail(rows)) - tOfFirstStep(slope, secondRail(rows))) > 0.02);
    }

    @Test
    void ruttedBlocksHaveTheHeightTheWheelsDriveOn() {
        double[][] rows = bendRows(2);
        SteppedSlope forward = slope(rows);
        double[][] reversedRows = new double[rows.length][];

        for (int index = 0; index < rows.length; index++) {
            reversedRows[index] = reverse(rows[index]);
        }

        SteppedSlope backward = slope(reversedRows);

        for (BlockPath.Stretch stretch : forward.middle.path().stretches) {
            double middleDistance = (stretch.startDistance() + stretch.endDistance()) / 2;

            assertEquals(runAt(forward.middle, middleDistance).height(), heightOfStretch(forward, stretch), 0,
                "cell " + stretch.cellX() + ", " + stretch.cellZ());
        }

        // Create keeps one copy of a curve per direction: both must draw and drive every block at one height
        for (BlockPath path : List.of(forward.middle.path(), firstRail(rows), secondRail(rows))) {
            for (BlockPath.Stretch stretch : path.stretches) {
                Double height = forward.knownCellHeight(stretch.cellX(), stretch.cellZ());

                assertNotNull(height, "cell " + stretch.cellX() + ", " + stretch.cellZ());
                assertEquals(height, backward.knownCellHeight(stretch.cellX(), stretch.cellZ()),
                    "cell " + stretch.cellX() + ", " + stretch.cellZ());
            }
        }
    }

    private static SteppedSlope straight(double length, double startY, double rise, int samples) {
        return slope(straightSamples(length, startY, rise, samples));
    }

    /** A straight curve along x, rising like Create's slopes do: flat at both ends, steepest in the middle. */
    private static double[][] straightSamples(double length, double startY, double rise, int samples) {
        double[][] rows = new double[7][samples];

        for (int index = 0; index < samples; index++) {
            double fraction = index / (samples - 1.0);
            double x = length * fraction;

            rows[0][index] = startY + rise * smoothStep(fraction);
            rows[1][index] = x;
            rows[2][index] = MIDDLE_Z;
            rows[3][index] = x;
            rows[4][index] = MIDDLE_Z - RAIL_OFFSET;
            rows[5][index] = x;
            rows[6][index] = MIDDLE_Z + RAIL_OFFSET;
        }

        return rows;
    }

    /**
     * A quarter circle of radius 6 starting at (0, 0.5) heading +x and turning towards +z, rising by {@code rise}; the
     * first rail is on the outside.
     */
    private static double[][] bendRows(double rise) {
        int samples = 257;
        double[][] rows = new double[7][samples];

        for (int index = 0; index < samples; index++) {
            double fraction = index / (samples - 1.0);
            double angle = Math.PI / 2 * fraction;

            rows[0][index] = 64 + rise * smoothStep(fraction);
            rows[1][index] = 6 * Math.sin(angle);
            rows[2][index] = 6.5 - 6 * Math.cos(angle);
            rows[3][index] = (6 + RAIL_OFFSET) * Math.sin(angle);
            rows[4][index] = 6.5 - (6 + RAIL_OFFSET) * Math.cos(angle);
            rows[5][index] = (6 - RAIL_OFFSET) * Math.sin(angle);
            rows[6][index] = 6.5 - (6 - RAIL_OFFSET) * Math.cos(angle);
        }

        return rows;
    }

    /** Rows: y, middle x, middle z, first rail x, first rail z, second rail x, second rail z. */
    private static SteppedSlope slope(double[][] rows) {
        return SteppedSlope.of(rows[0], BlockPath.of(rows[1], rows[2]), BlockPath.of(rows[3], rows[4]),
            BlockPath.of(rows[5], rows[6]));
    }

    private static double smoothStep(double fraction) {
        return 3 * fraction * fraction - 2 * fraction * fraction * fraction;
    }

    private static double[] reverse(double[] values) {
        double[] reversed = new double[values.length];

        for (int index = 0; index < values.length; index++) {
            reversed[index] = values[values.length - 1 - index];
        }

        return reversed;
    }

    private static List<Double> heights(SteppedSlope.SteppedPath path) {
        return path.runs().stream().map(SteppedSlope.Run::height).toList();
    }

    private static BlockPath firstRail(double[][] rows) {
        return BlockPath.of(rows[3], rows[4]);
    }

    private static BlockPath secondRail(double[][] rows) {
        return BlockPath.of(rows[5], rows[6]);
    }

    /** The heights a path runs through, one per run: the slope knows its height per block column. */
    private static List<Double> heights(SteppedSlope slope, BlockPath path) {
        List<Double> heights = new ArrayList<>();

        for (BlockPath.Stretch stretch : path.stretches) {
            double height = heightOfStretch(slope, stretch);

            if (heights.isEmpty() || heights.getLast() != height) {
                heights.add(height);
            }
        }

        return heights;
    }

    private static SteppedSlope.Run runAt(SteppedSlope.SteppedPath path, double distance) {
        for (SteppedSlope.Run run : path.runs()) {
            if (distance < run.endDistance()) {
                return run;
            }
        }

        return path.runs().getLast();
    }

    private static double heightOfStretch(SteppedSlope slope, BlockPath.Stretch stretch) {
        return slope.knownCellHeight(stretch.cellX(), stretch.cellZ());
    }

    /** The bezier t where the path first changes height. */
    private static double tOfFirstStep(SteppedSlope slope, BlockPath path) {
        double first = heightOfStretch(slope, path.stretches.getFirst());

        for (BlockPath.Stretch stretch : path.stretches) {
            if (heightOfStretch(slope, stretch) != first) {
                return path.tAt(stretch.startDistance());
            }
        }

        throw new AssertionError("the path never steps");
    }
}
