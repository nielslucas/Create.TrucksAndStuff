package net.forshen.createtrucksandstuff.ground;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import net.forshen.createtrucksandstuff.ground.MudSurface.Face;
import net.forshen.createtrucksandstuff.ground.MudSurface.Side;
import org.junit.jupiter.api.Test;

/** The faces of a mud block with a groove in it: no holes, and no walls where it is open. */
class MudSurfaceTest {
    private final MudSurface surface = new MudSurface(0, 16);

    /** A groove along z over pixels 4 to 11, going on in the blocks before and behind it. */
    private void groove() {
        for (int x = 4; x < 12; x++) {
            for (int z = -1; z <= 16; z++) {
                surface.cut(x, z, 8);
            }
        }
    }

    @Test
    void withoutAGrooveIsWhole() {
        assertFalse(surface.isCut());
    }

    @Test
    void grooveHasAFloorAndTwoWalls() {
        groove();

        assertTrue(surface.isCut());
        assertEquals(List.of(new Face(Side.UP, true, 4, 8, 0, 12, 8, 16)), inside(Side.UP));
        assertEquals(List.of(new Face(Side.WEST, true, 12, 8, 0, 12, 16, 16)), inside(Side.WEST));
        assertEquals(List.of(new Face(Side.EAST, true, 4, 8, 0, 4, 16, 16)), inside(Side.EAST));
        assertTrue(inside(Side.NORTH).isEmpty());
        assertTrue(inside(Side.SOUTH).isEmpty());
    }

    @Test
    void topAndSidesLeaveTheGrooveOpen() {
        groove();

        assertEquals(256 - 8 * 16, area(Side.UP));
        assertEquals(256 - 8 * 8, area(Side.NORTH));
        assertEquals(256 - 8 * 8, area(Side.SOUTH));
        assertEquals(256, area(Side.EAST));
    }

    /** Flat ruts go on over firm ground beside the block: the wall below their end has to reach them. */
    @Test
    void wallAtTheEdgeOfTheBlockEndsUnderAFlatRut() {
        for (int x = 4; x < 12; x++) {
            for (int z = 0; z < 8; z++) {
                surface.cut(x, z, 2);
            }
        }

        List<Face> reaching = surface.faces().stream().filter(surface::endsUnderFlatRut).toList();

        assertEquals(List.of(new Face(Side.SOUTH, true, 4, 14, 0, 12, 16, 0)), reaching);
    }

    @Test
    void slabIsHalfAsHigh() {
        MudSurface slab = new MudSurface(0, 8);

        for (int x = 4; x < 12; x++) {
            for (int z = -1; z <= 16; z++) {
                slab.cut(x, z, 3);
            }
        }

        assertTrue(slab.faces().contains(new Face(Side.UP, true, 4, 5, 0, 12, 5, 16)));
        assertTrue(slab.faces().contains(new Face(Side.UP, false, 0, 8, 0, 4, 8, 16)));
        assertTrue(slab.faces().contains(new Face(Side.WEST, true, 12, 5, 0, 12, 8, 16)));
        assertTrue(slab.faces().contains(new Face(Side.WEST, false, 0, 0, 0, 0, 8, 16)));
    }

    @Test
    void upperSlabHangsInTheTopHalf() {
        assertTrue(new MudSurface(8, 16).faces().contains(new Face(Side.WEST, false, 0, 8, 0, 0, 16, 16)));
    }

    /** Firm ground beside the groove: the mud draws the wall, because the face of that ground is hidden. */
    @Test
    void hasAWallAgainstFirmGround() {
        for (int z = 0; z < 16; z++) {
            surface.cut(15, z, 8);
        }

        assertEquals(List.of(new Face(Side.WEST, true, 16, 8, 0, 16, 16, 16)), inside(Side.WEST));
    }

    @Test
    void hasNoWallAgainstAir() {
        for (int z = 0; z < 16; z++) {
            surface.cut(15, z, 8);
            surface.open(16, z);
        }

        assertTrue(inside(Side.WEST).isEmpty());
    }

    /** Each step of the way down gets its own riser, on the side of the deeper pixel. */
    @Test
    void slopeHasRisers() {
        for (int x = 0; x < 16; x++) {
            surface.cut(x, 0, 4);
            surface.cut(x, 1, 5);
        }

        assertTrue(inside(Side.SOUTH).contains(new Face(Side.SOUTH, true, 0, 11, 1, 16, 12, 1)));
    }

    private List<Face> inside(Side side) {
        return surface.faces().stream().filter(face -> face.side() == side && face.isInside()).toList();
    }

    private int area(Side side) {
        return surface.faces().stream().filter(face -> face.side() == side && !face.isInside())
            .mapToInt(face -> Math.max(1, face.toX() - face.fromX()) * Math.max(1, face.toY() - face.fromY())
                * Math.max(1, face.toZ() - face.fromZ()))
            .sum();
    }
}
