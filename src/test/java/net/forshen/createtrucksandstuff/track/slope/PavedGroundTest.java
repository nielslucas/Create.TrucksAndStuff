package net.forshen.createtrucksandstuff.track.slope;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import org.junit.jupiter.api.Test;

/** The ground Create lays under a slope reaches up to each of its steps. */
class PavedGroundTest {
    private static final int SAMPLES = 161;
    private static final double TOLERANCE = 1e-9;

    /** Up two blocks over ten, along x with its middle in row 0 and its ruts in rows -1 and 1. */
    private static SteppedSlope slope() {
        double[] y = new double[SAMPLES];
        double[] x = new double[SAMPLES];

        for (int index = 0; index < SAMPLES; index++) {
            x[index] = index * 10.0 / (SAMPLES - 1);
            y[index] = 64 + index * 2.0 / (SAMPLES - 1);
        }

        return SteppedSlope.of(y, row(x, 0.5), row(x, -0.62), row(x, 1.62));
    }

    @Test
    void blockAndSlabTogetherReachTheStep() {
        SteppedSlope slope = slope();

        for (int x = 0; x < 10; x++) {
            for (int z = -1; z <= 1; z++) {
                // as Create works it out: the height of the whole block, a half more when a slab lies on it
                double ground = PavedGround.blockHeight(slope, x, z, 64 + (x + 0.5) / 5);

                assertEquals(slope.knownCellHeight(x, z), ground + 1, TOLERANCE, x + "," + z);
            }
        }
    }

    /** A wider strip of ground goes on at the same height as the road beside it. */
    @Test
    void groundBesideTheRoadHasTheSameSteps() {
        SteppedSlope slope = slope();

        for (int x = 1; x < 9; x++) {
            double beside = PavedGround.blockHeight(slope, x, 3, 64 + (x + 0.5) / 5);

            assertEquals(slope.knownCellHeight(x, 0), beside + 1, TOLERANCE, "x " + x);
        }
    }

    private static BlockPath row(double[] x, double z) {
        double[] across = new double[x.length];

        Arrays.fill(across, z);

        return BlockPath.of(x, across);
    }
}
