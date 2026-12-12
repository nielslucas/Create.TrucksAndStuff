package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Bending a rut model along a rail line: slices follow the curve, copies reach a bit past both ends. */
class RutBenderTest {
    private static final double EPSILON = 1e-9;

    private static ModelQuad strip(double halfWidth) {
        return new ModelQuad(List.of(
                new MeshVertex(-halfWidth, 0, 0, 0, 0, 0),
                new MeshVertex(-halfWidth, 0, 1, 0, 1, 0),
                new MeshVertex(halfWidth, 0, 1, 1, 1, 0),
                new MeshVertex(halfWidth, 0, 0, 1, 0, 0)));
    }

    private static RailLine straight(double length) {
        return RailLine.of(new double[] {0, 0}, new double[] {0, length});
    }

    @Test
    void straightLineKeepsTheModelShape() {
        List<List<MeshVertex>> slices = RutBender.bend(straight(3), List.of(strip(0.5)));

        for (List<MeshVertex> slice : slices) {
            double minX = Double.MAX_VALUE;
            double maxX = -Double.MAX_VALUE;
            double minAlong = Double.MAX_VALUE;
            double maxAlong = -Double.MAX_VALUE;

            for (MeshVertex corner : slice) {
                minX = Math.min(minX, corner.x());
                maxX = Math.max(maxX, corner.x());
                minAlong = Math.min(minAlong, corner.along());
                maxAlong = Math.max(maxAlong, corner.along());
            }

            assertEquals(1.0, maxX - minX, EPSILON);
            assertTrue(maxAlong - minAlong <= 1 / 16.0 + EPSILON);
        }
    }

    @Test
    void modelXFollowsUpCrossForward() {
        List<List<MeshVertex>> slices = RutBender.bend(straight(3), List.of(strip(0.5)));
        boolean foundRight = false;

        for (List<MeshVertex> slice : slices) {
            for (MeshVertex corner : slice) {
                if (Math.abs(corner.along() - 1 / 32.0) < EPSILON && corner.u() == 1) {
                    assertEquals(0.5, corner.x(), EPSILON);
                    foundRight = true;
                }
            }
        }

        assertTrue(foundRight);
    }

    @Test
    void bendReachesAThirtySecondPastBothEnds() {
        List<List<MeshVertex>> slices = RutBender.bend(straight(3), List.of(strip(0.5)));
        double minAlong = Double.MAX_VALUE;
        double maxAlong = -Double.MAX_VALUE;

        for (List<MeshVertex> slice : slices) {
            for (MeshVertex corner : slice) {
                minAlong = Math.min(minAlong, corner.along());
                maxAlong = Math.max(maxAlong, corner.along());
            }
        }

        assertEquals(-1 / 32.0, minAlong, EPSILON);
        assertEquals(3 + 1 / 32.0, maxAlong, EPSILON);
    }

    @Test
    void slicesFollowAQuarterCircle() {
        int samples = 64;
        double[] xs = new double[samples];
        double[] zs = new double[samples];

        for (int index = 0; index < samples; index++) {
            double angle = Math.PI / 2 * index / (samples - 1);

            xs[index] = 5 * Math.cos(angle);
            zs[index] = 5 * Math.sin(angle);
        }

        List<List<MeshVertex>> slices = RutBender.bend(RailLine.of(xs, zs), List.of(strip(0.5)));

        assertTrue(slices.size() > 100);

        for (List<MeshVertex> slice : slices) {
            for (MeshVertex corner : slice) {
                double radius = Math.hypot(corner.x(), corner.z());

                if (corner.along() > 0 && corner.along() < Math.PI / 2 * 5) {
                    assertEquals(5, radius, 0.5 + 0.01);
                    assertTrue(radius > 5 - 0.5 - 0.01);
                }
            }
        }
    }

    @Test
    void textureRepeatsEveryBlock() {
        List<List<MeshVertex>> slices = RutBender.bend(straight(3), List.of(strip(0.5)));
        List<MeshVertex> found = new ArrayList<>();

        for (List<MeshVertex> slice : slices) {
            for (MeshVertex corner : slice) {
                if (Math.abs(corner.along() - (1 - 1 / 32.0 + 0.25)) < EPSILON) {
                    found.add(corner);
                }
            }
        }

        assertTrue(!found.isEmpty());

        for (MeshVertex corner : found) {
            assertEquals(0.25, corner.v(), EPSILON);
        }
    }

    @Test
    void arcPutsModelXOnTheOutsideWhenHeadingCounterClockwise() {
        int samples = 64;
        double[] xs = new double[samples];
        double[] zs = new double[samples];

        for (int index = 0; index < samples; index++) {
            double angle = Math.PI / 2 * index / (samples - 1);

            xs[index] = 5 * Math.cos(angle);
            zs[index] = 5 * Math.sin(angle);
        }

        for (List<MeshVertex> slice : RutBender.bend(RailLine.of(xs, zs), List.of(strip(0.5)))) {
            for (MeshVertex corner : slice) {
                if (corner.along() <= 0 || corner.along() >= Math.PI / 2 * 5) {
                    continue;
                }

                assertEquals(corner.u() == 1 ? 5.5 : 4.5, Math.hypot(corner.x(), corner.z()), 0.01);
            }
        }
    }

    @Test
    void halfCopyGivesEightSlicesWithoutDuplicateOrFlatPieces() {
        ModelQuad half = new ModelQuad(List.of(
                new MeshVertex(-0.5, 0, 0, 0, 0, 0),
                new MeshVertex(-0.5, 0, 0.5, 0, 0.5, 0),
                new MeshVertex(0.5, 0, 0.5, 1, 0.5, 0),
                new MeshVertex(0.5, 0, 0, 1, 0, 0)));
        List<List<MeshVertex>> slices = RutBender.bend(straight(0.5), List.of(half));
        long fromFirstCopy = slices.stream().filter(slice -> slice.get(0).along() < 0.5).count();

        assertEquals(8, fromFirstCopy);

        for (List<MeshVertex> slice : slices) {
            assertEquals(4, slice.size());
            assertEquals(4, slice.stream().distinct().count());
        }
    }

    @Test
    void quadLyingInASlicePlaneComesOutOnce() {
        ModelQuad cap = new ModelQuad(List.of(
                new MeshVertex(-0.5, 0, 0.5, 0, 0, 0),
                new MeshVertex(-0.5, 1, 0.5, 0, 1, 0),
                new MeshVertex(0.5, 1, 0.5, 1, 1, 0),
                new MeshVertex(0.5, 0, 0.5, 1, 0, 0)));
        long inFirstCopy = RutBender.bend(straight(0.4), List.of(cap)).stream().count();

        assertEquals(0, inFirstCopy);
        assertEquals(1, RutBender.bend(straight(3), List.of(cap)).stream().filter(slice -> slice.get(0).along() < 0.5).count());
    }
}
