package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** The track a road block leaves in the mud: a lumpy hollow under each rut, that the tyres sink into a bit further. */
class RutGroovesTest {
    private static final MudDepth.Ground SOFT_MUD = (x, y, z) -> y == 128 ? 0.5 : 0;
    private static final MudDepth.Ground DEEP_MUD = (x, y, z) -> y == 128 ? 0.75 : 0;
    private static final MudDepth.Ground FIRM = (x, y, z) -> 0;
    /** The middle of the right rut of a road along z in block 0, 0. */
    private static final int MIDDLE = 25;
    private static final int LENGTH = 64;

    private static final RutGrooves.Profiles ALL_MUD = (x, z) -> RutProfile.MUD;

    private final Map<String, Integer> depths = new HashMap<>();
    private RutGrooves.Profiles profiles = ALL_MUD;

    @Test
    void firmGroundGetsNoGroove() {
        road(FIRM);

        assertTrue(depths.isEmpty());
    }

    /** The truck sinks 8 pixels: the track is filled up with mud, and the tyres stand in that. */
    @Test
    void softMudFillsMostOfTheTrack() {
        road(SOFT_MUD);

        assertEquals(3.2, meanDepth(MIDDLE), 0.6);
        assertTrue(depths.values().stream().allMatch(depth -> depth >= 1 && depth <= 5));
    }

    @Test
    void deepMudIsDeeper() {
        road(DEEP_MUD);

        assertEquals(4.8, meanDepth(MIDDLE), 0.6);
        assertTrue(depths.values().stream().allMatch(depth -> depth >= 1 && depth <= 7));
    }

    /** No square box: the sides come up over several pixels. */
    @Test
    void sidesSlope() {
        road(SOFT_MUD);

        assertTrue(meanDepth(MIDDLE) > meanDepth(MIDDLE + 6) + 0.5);
        assertTrue(meanDepth(MIDDLE + 6) > meanDepth(MIDDLE + 8) + 0.5);
        assertTrue(meanDepth(MIDDLE) > meanDepth(MIDDLE - 6) + 0.5);
        assertEquals(0, meanDepth(MIDDLE + 12));
    }

    /** Dry sand runs back from the sides: the middle is as deep, but it comes up sooner and further. */
    @Test
    void sandHasSofterSides() {
        road(SOFT_MUD);

        double mudMiddle = meanDepth(MIDDLE);
        double mudSide = meanDepth(MIDDLE + 5);

        depths.clear();
        profiles = (x, z) -> RutProfile.SAND;
        road(SOFT_MUD);

        assertEquals(mudMiddle, meanDepth(MIDDLE), 0.5);
        assertTrue(meanDepth(MIDDLE + 5) < mudSide - 0.4);
        assertTrue(meanDepth(MIDDLE + 3) > meanDepth(MIDDLE + 6) + 0.5);
    }

    /** Snow is pressed flat: an even bottom almost up to the edge, and a steep side. */
    @Test
    void snowIsPressedFlat() {
        profiles = (x, z) -> RutProfile.SNOW;
        road(SOFT_MUD);

        assertEquals(meanDepth(MIDDLE), meanDepth(MIDDLE + 5), 0.3);
        assertTrue(meanDepth(MIDDLE + 7) > 2.5);
        assertTrue(meanDepth(MIDDLE + 10) < 0.5);
    }

    /** A truck sinks two pixels into soft earth: its wheels stand on the bottom of the track. */
    @Test
    void softEarthGetsAShallowTrack() {
        profiles = (x, z) -> RutProfile.EARTH;
        road((x, y, z) -> y == 128 ? 2 / 16.0 : 0);

        assertEquals(2, meanDepth(MIDDLE), 0.4);
        assertTrue(depths.values().stream().allMatch(depth -> depth >= 1 && depth <= 3));
    }

    /** Where sand meets mud, each block draws its own side, so a pixel goes by the block it lies in. */
    @Test
    void eachBlockKeepsItsOwnProfile() {
        road(SOFT_MUD);

        Map<String, Integer> mud = new HashMap<>(depths);

        depths.clear();
        profiles = (x, z) -> z >= 2 ? RutProfile.SAND : RutProfile.MUD;
        road(SOFT_MUD);

        for (int x = 0; x < 48; x++) {
            for (int z = 0; z < 32; z++) {
                assertEquals(mud.getOrDefault(x + "," + z, 0), depth(x, z), x + "," + z);
            }
        }
    }

    @Test
    void edgeAndBottomAreUneven() {
        Set<Integer> edges = new HashSet<>();
        Set<Integer> bottoms = new HashSet<>();

        road(SOFT_MUD);

        for (int z = 0; z < LENGTH; z++) {
            int x = MIDDLE;

            while (depth(x, z) > 0) {
                x++;
            }

            edges.add(x);
            bottoms.add(depth(MIDDLE, z));
        }

        assertTrue(edges.size() >= 3, "edges " + edges);
        assertTrue(bottoms.size() >= 2, "bottoms " + bottoms);
    }

    /** The truck does not sink there, but its wheel does leave a track. */
    @Test
    void mudUnderOneRutGetsAShallowTrack() {
        road((x, y, z) -> y == 128 && x == 1 ? 0.5 : 0);

        assertEquals(2, meanDepth(MIDDLE), 0.6);
        assertFalse(depths.containsKey("-10,8"));
    }

    /** Against firm ground the mud comes up to it, so no wall stands there. */
    @Test
    void mudComesUpToFirmGround() {
        // blocks 0 and 1 are mud, the blocks before and after them are not
        RutGrooves.Surroundings mud = (x, z) -> x != 0 && x != 1;

        assertEquals(1, RutGrooves.deepestBesideFirmGround(0, 8, mud));
        assertEquals(4, RutGrooves.deepestBesideFirmGround(3, 8, mud));
        assertEquals(1, RutGrooves.deepestBesideFirmGround(31, 8, mud));
        assertTrue(RutGrooves.deepestBesideFirmGround(15, 8, mud) >= 9);
    }

    @Test
    void diagonalRoadHasNoHoles() {
        for (int block = -3; block <= 3; block++) {
            RutGrooves.straight(block + 0.5, 64, block + 0.5, 1, 1, SOFT_MUD, ALL_MUD, this::cut);
        }

        for (int x = 0; x < 16; x++) {
            for (int z = -32; z < 16; z++) {
                if (Math.abs(Math.abs(x - z) / Math.sqrt(2) - 17.94) < 5) {
                    assertTrue(depth(x, z) >= 2, x + "," + z);
                }
            }
        }
    }

    @Test
    void leavesOutPixelsThatAreNotWanted() {
        road(SOFT_MUD);

        Map<String, Integer> expected = new HashMap<>(depths);

        expected.keySet().removeIf(pixel -> pixel.startsWith("-"));
        depths.clear();

        RutGrooves.Pixels eastSide = new RutGrooves.Pixels() {
            @Override
            public void cut(int pixelX, int pixelZ, int depth) {
                RutGroovesTest.this.cut(pixelX, pixelZ, depth);
            }

            @Override
            public boolean isWanted(int pixelX, int pixelZ) {
                return pixelX >= 0;
            }
        };

        for (int block = 0; block < LENGTH / 16; block++) {
            RutGrooves.straight(0.5, 64, block + 0.5, 0, 1, SOFT_MUD, profiles, eastSide);
        }

        assertEquals(expected, depths);
    }

    /** Four road blocks in a row along z. */
    private void road(MudDepth.Ground ground) {
        for (int block = 0; block < LENGTH / 16; block++) {
            RutGrooves.straight(0.5, 64, block + 0.5, 0, 1, ground, profiles, this::cut);
        }
    }

    private void cut(int pixelX, int pixelZ, int depth) {
        depths.merge(pixelX + "," + pixelZ, depth, Math::max);
    }

    private double meanDepth(int pixelX) {
        double sum = 0;

        for (int z = 0; z < LENGTH; z++) {
            sum += depth(pixelX, z);
        }

        return sum / LENGTH;
    }

    private int depth(int pixelX, int pixelZ) {
        return depths.getOrDefault(pixelX + "," + pixelZ, 0);
    }
}
