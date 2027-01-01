package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

/** The groove a road block presses into the mud: under its ruts, as deep as the truck sinks there. */
class RutGroovesTest {
    private static final MudDepth.Ground SOFT_MUD = (x, y, z) -> y == 63 ? 0.5 : 0;
    private static final MudDepth.Ground FIRM = (x, y, z) -> 0;

    /** Keyed by pixel, in world pixels. */
    private final Map<String, Integer> depths = new HashMap<>();

    /** The ruts of a road along z in block 0, 0: middles at 8 +- 17.94 pixels, 18 pixels wide. */
    @Test
    void liesUnderBothRuts() {
        straight(0, 1, SOFT_MUD);

        for (int z = 0; z < 16; z++) {
            assertEquals(8, depth(17, z));
            assertEquals(8, depth(34, z));
            assertEquals(8, depth(-2, z));
            assertEquals(8, depth(-19, z));
        }

        assertEquals(2 * 18 * 16, depths.size());
    }

    @Test
    void firmGroundGetsNoGroove() {
        straight(0, 1, FIRM);

        assertTrue(depths.isEmpty());
    }

    /** The truck does not sink there, but its wheel does leave a track. */
    @Test
    void mudUnderOneRutGetsAShallowGroove() {
        straight(0, 1, (x, y, z) -> x == 1 ? 0.5 : 0);

        assertEquals(2, depth(25, 8));
        assertFalse(depths.containsKey("-10,8"));
    }

    /** Mud from z = 0 on: half the depth at its edge, all of it half a block further. */
    @Test
    void goesDownLikeTheTruck() {
        straight(0, 1, (x, y, z) -> z >= 0 ? 0.5 : 0);

        assertEquals(4, depth(25, 0));
        assertEquals(6, depth(25, 4));
        assertEquals(8, depth(25, 9));
    }

    @Test
    void diagonalRoadHasNoHoles() {
        for (int block = -3; block <= 3; block++) {
            RutGrooves.straight(block + 0.5, 64, block + 0.5, 1, 1, SOFT_MUD, this::cut);
        }

        for (int x = 0; x < 16; x++) {
            for (int z = -32; z < 16; z++) {
                double fromMiddle = Math.abs(x - z) / Math.sqrt(2);
                boolean isUnderRut = Math.abs(fromMiddle - 17.94) < 8.9;

                assertEquals(isUnderRut || Math.abs(fromMiddle - 17.94) <= 9, depths.containsKey(x + "," + z), x + "," + z);
            }
        }
    }

    private void straight(double axisX, double axisZ, MudDepth.Ground ground) {
        RutGrooves.straight(0.5, 64, 0.5, axisX, axisZ, ground, this::cut);
    }

    private void cut(int pixelX, int blockY, int pixelZ, int depth) {
        assertEquals(63, blockY);
        depths.merge(pixelX + "," + pixelZ, depth, Math::max);
    }

    private int depth(int pixelX, int pixelZ) {
        return depths.getOrDefault(pixelX + "," + pixelZ, 0);
    }
}
