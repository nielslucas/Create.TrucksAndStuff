package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** The road runs along x with its middle at z 0.5, so its ruts lie in the columns z -1 and z 1. */
class MudDepthTest {
    private static final double SOFT = 0.5;
    private static final double TOLERANCE = 1e-9;
    private static final MudDepth.Ground MUD_EVERYWHERE = (blockX, blockY, blockZ) -> SOFT;
    private static final MudDepth.Ground MUD_FROM_TEN = (blockX, blockY, blockZ) -> blockX >= 10 ? SOFT : 0;

    @Test
    void firmGroundIsZero() {
        assertEquals(0, alongX(0.3, 64, (blockX, blockY, blockZ) -> 0), 0);
    }

    @Test
    void fullDepthInsideMud() {
        assertEquals(SOFT, alongX(0.3, 64, MUD_EVERYWHERE), TOLERANCE);
    }

    @Test
    void readsTheLayerUnderTheRoad() {
        MudDepth.Ground oneLayer = (blockX, blockY, blockZ) -> blockY == 63 ? SOFT : 0;

        assertEquals(SOFT, alongX(0.3, 64, oneLayer), TOLERANCE);
        assertEquals(0, alongX(0.3, 65, oneLayer), TOLERANCE);
    }

    @ParameterizedTest
    @CsvSource({"9.5, 0", "9.75, 0.125", "10, 0.25", "10.25, 0.375", "10.5, 0.5"})
    void rampIsOneBlockLong(double x, double expected) {
        assertEquals(expected, alongX(x, 64, MUD_FROM_TEN), TOLERANCE);
    }

    @Test
    void sameForwardsAndBackwards() {
        assertEquals(0.3, MudDepth.at(10.1, 64, 0.5, 1, 0, MUD_FROM_TEN), TOLERANCE);
        assertEquals(0.3, MudDepth.at(10.1, 64, 0.5, -1, 0, MUD_FROM_TEN), TOLERANCE);
    }

    @Test
    void oneRutOnFirmGroundHoldsTheTruckUp() {
        assertEquals(0, alongX(0.3, 64, (blockX, blockY, blockZ) -> blockZ == -1 ? SOFT : 0), TOLERANCE);
    }

    @Test
    void shallowerRutDecides() {
        assertEquals(SOFT, alongX(0.3, 64, (blockX, blockY, blockZ) -> blockZ == -1 ? 0.75 : SOFT), TOLERANCE);
        assertEquals(SOFT, alongX(0.3, 64, (blockX, blockY, blockZ) -> blockZ == 1 ? 0.75 : SOFT), TOLERANCE);
    }

    @Test
    void halfHeightRoadDoesNotSink() {
        assertEquals(0, alongX(0.3, 64.5, MUD_EVERYWHERE), TOLERANCE);
    }

    @Test
    void comesDownSmoothlyAtTheEndOfASlope() {
        double previous = alongX(0.3, 64.5, MUD_EVERYWHERE);

        for (int step = 1; step <= 50; step++) {
            double depth = alongX(0.3, 64.5 - step * 0.01, MUD_EVERYWHERE);

            assertEquals(previous, depth, 0.011, "step " + step);
            previous = depth;
        }

        assertEquals(SOFT, previous, TOLERANCE);
    }

    @Test
    void diagonalRoad() {
        assertEquals(SOFT, MudDepth.at(0.5, 64, 0.5, 1, 1, MUD_EVERYWHERE), TOLERANCE);
    }

    @Test
    void withoutAHeadingItIsZero() {
        assertEquals(0, MudDepth.at(0.5, 64, 0.5, 0, 0, MUD_EVERYWHERE), 0);
    }

    private static double alongX(double x, double roadY, MudDepth.Ground ground) {
        return MudDepth.at(x, roadY, 0.5, 1, 0, ground);
    }
}
