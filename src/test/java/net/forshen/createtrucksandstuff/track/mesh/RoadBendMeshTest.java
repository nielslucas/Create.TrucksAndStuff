package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.forshen.createtrucksandstuff.track.slope.BlockPath;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import org.junit.jupiter.api.Test;

/** The quads of a bend: tops lifted from the curve, a riser on the face of every step, polygons fanned into quads. */
class RoadBendMeshTest {
    private static final double LIFT = 3 / 16.0 - 2 / 16.0 - 1 / 256.0;
    private static final double EPSILON = 1e-6;
    private static final double HALF_WIDTH = 0.1;
    private static final double SIN_30 = 0.5;
    private static final double COS_30 = Math.sqrt(3) / 2;
    private static final SpriteRect RISER = new SpriteRect(0.25f, 0.5f, 0.75f, 1f);

    private static ModelQuad strip(double modelY) {
        return new ModelQuad(List.of(
                new MeshVertex(-HALF_WIDTH, modelY, 0, 0, 0, 0),
                new MeshVertex(-HALF_WIDTH, modelY, 1, 0, 1, 0),
                new MeshVertex(HALF_WIDTH, modelY, 1, 1, 1, 0),
                new MeshVertex(HALF_WIDTH, modelY, 0, 1, 0, 0)));
    }

    private static List<MeshQuad> build(RailLine line, ModelQuad model, CellHeights heights) {
        DoubleUnaryOperator curve = distance -> 64.0;

        return RoadBendMesh.build(List.of(new RoadBendMesh.Rut(line, List.of(model), curve)), heights, RISER);
    }

    /** Stepped heights from a path along x through cells (0, 0) and (1, 0): 64 in the first, {@code lower} in the second. */
    private static CellHeights stepped(double lower) {
        BlockPath path = BlockPath.of(new double[] {0.5, 1.5}, new double[] {0.5, 0.5});

        return CellHeights.stepped(SteppedSlope.of(new double[] {64, lower}, path, path, path));
    }

    /** A rut at 30 degrees from the z axis whose strip meets x = 1 with z between 0.333 and 0.733. */
    private static List<MeshQuad> crossing(CellHeights heights) {
        double length = 0.9;
        RailLine line = RailLine.of(
                new double[] {0.75, 0.75 + SIN_30 * length}, new double[] {0.1, 0.1 + COS_30 * length});

        return build(line, strip(0), heights);
    }

    private static List<MeshQuad> risers(List<MeshQuad> quads) {
        return quads.stream().filter(quad -> quad.normalY() == 0).toList();
    }

    private static List<MeshVertex> corners(MeshQuad quad) {
        return List.of(quad.a(), quad.b(), quad.c(), quad.d());
    }

    /** The ground is looked up under this cell, so a curve a hair below its road must not read one block too low. */
    @Test
    void cellIsTheRoadBlockDespiteRounding() {
        RailLine line = RailLine.of(new double[] {0.5, 0.5}, new double[] {0.1, 0.9});
        List<MeshQuad> quads = RoadBendMesh.build(
                List.of(new RoadBendMesh.Rut(line, List.of(strip(0)), distance -> 64 - 1e-9)),
                CellHeights.smooth(),
                RISER);

        assertTrue(quads.stream().allMatch(quad -> quad.cellY() == 64));
    }

    @Test
    void flatBendLiesAtCurveHeightPlusTheLift() {
        RailLine line = RailLine.of(new double[] {0.5, 0.5}, new double[] {0, 2});
        List<MeshQuad> quads = build(line, strip(0.05), CellHeights.smooth());

        assertTrue(quads.size() > 20);

        for (MeshQuad quad : quads) {
            for (MeshVertex corner : corners(quad)) {
                assertEquals(64 + LIFT + 0.05, corner.y(), EPSILON);
            }

            assertEquals(64, quad.cellY());
        }
    }

    @Test
    void topQuadsFaceUp() {
        List<MeshQuad> quads = crossing(stepped(63.5));

        assertTrue(quads.size() > risers(quads).size());

        for (MeshQuad quad : quads) {
            if (Math.abs(quad.normalX()) > 0.5) {
                continue;
            }

            assertEquals(1f, quad.normalY(), 1e-6f);
        }
    }

    @Test
    void stepGetsARiserOnTheBlockFace() {
        List<MeshQuad> risers = risers(crossing(stepped(63.5)));
        double minimumZ = Double.MAX_VALUE;
        double maximumZ = -Double.MAX_VALUE;
        double lowest = Double.MAX_VALUE;
        double highest = -Double.MAX_VALUE;
        double coveredZ = 0;

        assertTrue(!risers.isEmpty());

        for (MeshQuad riser : risers) {
            coveredZ += Math.abs(riser.a().z() - riser.d().z());

            for (MeshVertex corner : corners(riser)) {
                assertEquals(1.0 + Risers.FACE_OFFSET, corner.x(), EPSILON);
                minimumZ = Math.min(minimumZ, corner.z());
                maximumZ = Math.max(maximumZ, corner.z());
                lowest = Math.min(lowest, corner.y());
                highest = Math.max(highest, corner.y());
            }
        }

        // the strip's two long sides meet x = 1 after these distances along the rail
        double nearDistance = (0.25 - HALF_WIDTH * COS_30) / SIN_30;
        double farDistance = (0.25 + HALF_WIDTH * COS_30) / SIN_30;

        assertEquals(0.1 + COS_30 * nearDistance - HALF_WIDTH * SIN_30, minimumZ, EPSILON);
        assertEquals(0.1 + COS_30 * farDistance + HALF_WIDTH * SIN_30, maximumZ, EPSILON);
        assertEquals(maximumZ - minimumZ, coveredZ, EPSILON);
        assertEquals(63.5 + LIFT, lowest, EPSILON);
        assertEquals(64 + LIFT, highest, EPSILON);
    }

    @Test
    void riserFacesTheLowerCell() {
        List<MeshQuad> risers = risers(crossing(stepped(63.5)));

        assertTrue(!risers.isEmpty());

        for (MeshQuad riser : risers) {
            assertEquals(1f, riser.normalX(), 1e-6f);
            assertEquals(0f, riser.normalZ(), 1e-6f);
        }
    }

    @Test
    void oneRiserPerHeightDifference() {
        List<MeshQuad> risers = risers(crossing(stepped(63.5)));

        assertTrue(!risers.isEmpty());

        // only from the higher cell, one band of 0.5, lit by the lower block in front of it
        for (MeshQuad riser : risers) {
            assertEquals(1, riser.cellX());
            assertEquals(63, riser.cellY());
            assertEquals(0.5, Math.abs(riser.a().y() - riser.b().y()), EPSILON);
        }

        assertTrue(risers(crossing(stepped(64))).isEmpty());
        assertTrue(risers(crossing(CellHeights.smooth())).isEmpty());
    }

    @Test
    void riserContinuesTheColumnsOfTheRut() {
        List<MeshQuad> risers = risers(crossing(stepped(63.5)));
        double minimumU = Double.MAX_VALUE;
        double maximumU = -Double.MAX_VALUE;

        assertTrue(!risers.isEmpty());

        // a corner straight below another has its u: a texture column runs down the face
        for (MeshQuad riser : risers) {
            for (MeshVertex corner : corners(riser)) {
                boolean top = corner.y() > 63.75 + LIFT;

                minimumU = Math.min(minimumU, corner.u());
                maximumU = Math.max(maximumU, corner.u());
                assertEquals(top ? RISER.v0() : RISER.v1(), corner.v(), EPSILON);

                for (MeshVertex other : corners(riser)) {
                    if (Math.abs(other.z() - corner.z()) < EPSILON) {
                        assertEquals(corner.u(), other.u(), EPSILON);
                    }
                }
            }
        }

        // the strip's u runs from 0 on one long side to 1 on the other, as on its top
        assertEquals(0, minimumU, EPSILON);
        assertEquals(1, maximumU, EPSILON);
    }

    /**
     * The edge of a rut lies over cells no path enters. At the step the rail is a hair before x = 1 by rounding, but the
     * cell past it is the lower one.
     */
    @Test
    void edgeBesideTheRoadStepsDownToo() {
        CellHeights heights = stepped(63.5);
        double railAtEdge = 0.5 - 1e-9;
        CellPolygon piece = new CellPolygon(0, 1, List.of(
                new MeshVertex(0.9, 0, 1, 0, 0, 0.4),
                new MeshVertex(0.9, 0, 1.05, 0, 0, 0.4),
                new MeshVertex(1, 0, 1.05, 0, 0, railAtEdge),
                new MeshVertex(1, 0, 1, 0, 0, railAtEdge)));
        RailLine line = RailLine.of(new double[] {0.5, 1.5}, new double[] {0.95, 0.95});
        List<MeshQuad> risers = new ArrayList<>();

        new Risers(heights, RISER).add(risers, piece, piece.corners(), 64,
                new RoadBendMesh.Rut(line, List.of(strip(0)), distance -> 64));

        assertEquals(1, risers.size());
        assertEquals(63.5, heights.height(1, 1, 64, 1.5, 0.95), EPSILON);
    }

    /** Two ruts a block and a half apart, in other blocks, step at the same place along the road. */
    @Test
    void rutsBesideTheRoadStepTogether() {
        BlockPath far = BlockPath.of(new double[] {90.5, 91.5}, new double[] {90.5, 90.5});
        CellHeights heights = CellHeights.alongRut(SteppedSlope.of(new double[] {64, 63.5}, far, far, far));
        List<Double> steps = new ArrayList<>();

        for (double across : new double[] {0, 1.5}) {
            // at 30 degrees, so the block borders do not line up with the road
            double startX = 0.3 + across * COS_30;
            double startZ = 0.2 - across * SIN_30;
            RailLine line = RailLine.of(new double[] {startX, startX + SIN_30 * 2}, new double[] {startZ, startZ + COS_30 * 2});
            RoadBendMesh.Rut rut =
                new RoadBendMesh.Rut(line, List.of(strip(0)), along -> along < 1.1 ? 64 : 63.5);
            List<MeshQuad> quads = RoadBendMesh.build(List.of(rut), heights, RISER);
            List<MeshQuad> risers = quads.stream().filter(quad -> Math.abs(quad.normalY()) < EPSILON).toList();

            assertTrue(!risers.isEmpty());

            for (MeshQuad riser : risers) {
                // it faces down the slope
                assertEquals(1, riser.normalX() * SIN_30 + riser.normalZ() * COS_30, EPSILON);
                corners(riser).forEach(corner -> steps.add(corner.along()));
            }

            for (MeshQuad quad : quads) {
                if (risers.contains(quad)) {
                    continue;
                }

                double middle = corners(quad).stream().mapToDouble(MeshVertex::along).average().orElseThrow();

                assertEquals((middle < steps.getFirst() ? 64 : 63.5) + LIFT, quad.a().y(), EPSILON);
            }
        }

        steps.forEach(step -> assertEquals(1.1, step, RutBender.SLICE));
        steps.forEach(step -> assertEquals(steps.getFirst(), step, EPSILON));
    }

    @Test
    void longPolygonsBecomeQuads() {
        RailLine line = RailLine.of(new double[] {0.5, 0.5}, new double[] {0, 1});
        ModelQuad pentagon = new ModelQuad(List.of(
                new MeshVertex(-0.1, 0, 0.5, 0, 0, 0),
                new MeshVertex(-0.1, 0, 0.53, 0, 0, 0),
                new MeshVertex(0, 0, 0.5625, 0, 0, 0),
                new MeshVertex(0.1, 0, 0.53, 0, 0, 0),
                new MeshVertex(0.1, 0, 0.5, 0, 0, 0)));
        ModelQuad triangle = new ModelQuad(List.of(
                new MeshVertex(-0.1, 0, 0.5, 0, 0, 0),
                new MeshVertex(0, 0, 0.5625, 0, 0, 0),
                new MeshVertex(0.1, 0, 0.5, 0, 0, 0)));
        List<MeshQuad> fromTriangle = build(line, triangle, CellHeights.smooth());

        assertEquals(2, build(line, pentagon, CellHeights.smooth()).size());
        assertEquals(1, fromTriangle.size());
        assertEquals(fromTriangle.get(0).c(), fromTriangle.get(0).d());
    }
}
