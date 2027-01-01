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
    private static final BendMesh.Ground SECOND_IS_MUD = (x, y, z) -> x == 1 && y == 63 && z == 5;

    private final BendMesh mesh = new BendMesh(List.of(FIRST, SECOND));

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
        assertEquals(List.of(FIRST, RAISED), new BendMesh(List.of(FIRST, RAISED)).on(SECOND_IS_MUD));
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

    private static MeshQuad quad(int cellX, double y) {
        return MeshQuad.of(new MeshVertex(cellX, y, 5, 0, 0, 0), new MeshVertex(cellX, y, 6, 0, 1, 0),
            new MeshVertex(cellX + 1, y, 6, 1, 1, 0), new MeshVertex(cellX + 1, y, 5, 1, 0, 0), cellX, 64, 5);
    }
}
