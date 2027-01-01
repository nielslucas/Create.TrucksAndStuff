package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

/** A bend leaves out the block columns on mud, which has its own groove there, and is only made again on a change. */
class BendMeshTest {
    private static final MeshQuad FIRST = quad(0, 64.05);
    private static final MeshQuad SECOND = quad(1, 64.05);
    /** Half a block up on a slope: it lies on something else than the ground. */
    private static final MeshQuad RAISED = quad(1, 64.55);
    private static final BendMesh.Ground FIRM = (x, y, z) -> false;
    /** Mud in the block under the second column: the road itself lies at y 64. */
    private static final BendMesh.Ground SECOND_IS_MUD = (x, halfY, z) -> x == 1 && halfY == 128 && z == 5;

    private static final MeshQuad EXTRA_FIRST = quad(0, 64.04);
    private static final MeshQuad EXTRA_SECOND = quad(1, 64.04);
    private static final BendMesh.Ground SECOND_IS_A_HOLE = new BendMesh.Ground() {
        @Override
        public boolean isMud(int x, int halfY, int z) {
            return false;
        }

        @Override
        public boolean isOpen(int x, int halfY, int z) {
            return x == 1;
        }
    };

    /** Against the second column, from half a block up down to the first column. */
    private static final MeshQuad RISER = MeshQuad.of(new MeshVertex(1, 64.55, 5, 0, 0, 0),
        new MeshVertex(1, 64.05, 5, 0, 1, 0), new MeshVertex(1, 64.05, 6, 1, 1, 0), new MeshVertex(1, 64.55, 6, 1, 0, 0), 0,
        64, 5);
    private static final BendMesh.Ground SECOND_IS_MUD_SLAB = (x, halfY, z) -> x == 1 && halfY == 129 && z == 5;

    private final BendMesh mesh = new BendMesh(List.of(FIRST, SECOND), 0);

    @Test
    void firmGroundShowsEverything() {
        assertEquals(List.of(FIRST, SECOND), mesh.on(FIRM));
    }

    @Test
    void leavesOutTheColumnOnMud() {
        assertEquals(List.of(FIRST), mesh.on(SECOND_IS_MUD));
    }

    @Test
    void keepsWhatLiesAboveTheMud() {
        assertEquals(List.of(FIRST, RAISED), new BendMesh(List.of(FIRST, RAISED), 0).on(SECOND_IS_MUD));
    }

    @Test
    void leavesOutTheStepOnAMudSlab() {
        BendMesh slope = new BendMesh(List.of(FIRST, RISER, RAISED), 0);

        assertEquals(List.of(FIRST), slope.on(SECOND_IS_MUD_SLAB));
        assertEquals(List.of(FIRST, RISER, RAISED), slope.on(SECOND_IS_MUD));
    }

    /** The quads count their height from the first block of the bend, which can lie below zero. */
    @Test
    void countsFromTheBendsOwnHeight() {
        MeshQuad low = quad(1, 0.05);
        MeshQuad belowZero = new MeshQuad(low.a(), low.b(), low.c(), low.d(), 0, 1, 0, 1, -60, 5);
        BendMesh bend = new BendMesh(List.of(belowZero), -60);

        assertEquals(List.of(), bend.on((x, halfY, z) -> x == 1 && halfY == -120));
    }

    /** The Flywheel model is kept as long as the list is the same object. */
    @Test
    void sameGroundGivesTheSameList() {
        List<MeshQuad> first = mesh.on(SECOND_IS_MUD);

        assertSame(first, mesh.on(SECOND_IS_MUD));
        assertNotSame(first, mesh.on(FIRM));
    }

    @Test
    void isOutdatedWhenTheGroundChanged() {
        assertFalse(mesh.isOutdated(SECOND_IS_MUD), "nothing was drawn yet");

        mesh.on(FIRM);

        assertFalse(mesh.isOutdated(FIRM));
        assertTrue(mesh.isOutdated(SECOND_IS_MUD));
    }

    /** The ruts of fixed axles can lie beside the road, where there may be a hole. */
    @Test
    void extraRutsNeedGround() {
        BendMesh bend = new BendMesh(List.of(FIRST, SECOND), List.of(EXTRA_FIRST, EXTRA_SECOND), 0);

        assertEquals(List.of(FIRST, SECOND, EXTRA_FIRST, EXTRA_SECOND), bend.on(FIRM));
        assertEquals(List.of(FIRST, SECOND, EXTRA_FIRST), bend.on(SECOND_IS_A_HOLE));
        assertEquals(List.of(FIRST, EXTRA_FIRST), bend.on(SECOND_IS_MUD));
        assertTrue(bend.isOutdated(SECOND_IS_A_HOLE));
    }

    private static MeshQuad quad(int cellX, double y) {
        return MeshQuad.of(new MeshVertex(cellX, y, 5, 0, 0, 0), new MeshVertex(cellX, y, 6, 0, 1, 0),
            new MeshVertex(cellX + 1, y, 6, 1, 1, 0), new MeshVertex(cellX + 1, y, 5, 1, 0, 0), cellX, 64, 5);
    }
}
