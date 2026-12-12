package net.forshen.createtrucksandstuff.track.mesh;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Cutting a convex polygon with the block grid: one piece per block column, attributes interpolated at a cut. */
class GridClipTest {
    private static MeshVertex vertex(double x, double z, double u) {
        return new MeshVertex(x, 0, z, u, 0, 0);
    }

    private static double signedArea(List<MeshVertex> corners) {
        double twiceArea = 0;

        for (int index = 0; index < corners.size(); index++) {
            MeshVertex current = corners.get(index);
            MeshVertex next = corners.get((index + 1) % corners.size());

            twiceArea += current.x() * next.z() - next.x() * current.z();
        }

        return twiceArea / 2;
    }

    private static CellPolygon pieceIn(List<CellPolygon> pieces, int cellX, int cellZ) {
        return pieces.stream()
                .filter(piece -> piece.cellX() == cellX && piece.cellZ() == cellZ)
                .findFirst()
                .orElseThrow();
    }

    private static List<MeshVertex> cornersOnLine(CellPolygon piece, double x) {
        return piece.corners().stream().filter(corner -> corner.x() == x).toList();
    }

    private static List<MeshVertex> quadAcrossLine() {
        return List.of(vertex(0.5, 0.2, 0), vertex(1.5, 0.2, 1), vertex(1.5, 0.4, 1), vertex(0.5, 0.4, 0));
    }

    @Test
    void polygonInsideOneCellStaysWhole() {
        List<MeshVertex> square =
                List.of(vertex(0.2, 0.2, 0), vertex(0.8, 0.2, 1), vertex(0.8, 0.8, 1), vertex(0.2, 0.8, 0));

        List<CellPolygon> pieces = GridClip.cut(square);

        assertEquals(1, pieces.size());
        assertEquals(0, pieces.get(0).cellX());
        assertEquals(0, pieces.get(0).cellZ());
        assertEquals(square, pieces.get(0).corners());
    }

    @Test
    void quadAcrossALineSplitsInTwo() {
        List<CellPolygon> pieces = GridClip.cut(quadAcrossLine());

        assertEquals(2, pieces.size());

        for (CellPolygon piece : pieces) {
            assertEquals(0.5 * 0.2, Math.abs(signedArea(piece.corners())), 1e-9);

            for (MeshVertex corner : cornersOnLine(piece, 1)) {
                assertEquals(0.5, corner.u(), 1e-9);
            }
        }

        assertEquals(2, cornersOnLine(pieceIn(pieces, 0, 0), 1).size());
        pieceIn(pieces, 1, 0);
    }

    @Test
    void triangleOverACornerReachesThreeCells() {
        List<MeshVertex> triangle = List.of(vertex(0.8, 0.5, 0), vertex(1.5, 0.5, 0), vertex(0.8, 1.2, 0));

        List<CellPolygon> pieces = GridClip.cut(triangle);

        assertEquals(3, pieces.size());
        pieceIn(pieces, 0, 0);
        pieceIn(pieces, 1, 0);
        pieceIn(pieces, 0, 1);

        double totalArea = 0;

        for (CellPolygon piece : pieces) {
            totalArea += Math.abs(signedArea(piece.corners()));
        }

        assertEquals(0.245, totalArea, 1e-9);
    }

    @Test
    void piecesShareTheirCutEdgeExactly() {
        List<CellPolygon> pieces = GridClip.cut(quadAcrossLine());
        List<MeshVertex> leftEdge = cornersOnLine(pieceIn(pieces, 0, 0), 1);
        List<MeshVertex> rightEdge = cornersOnLine(pieceIn(pieces, 1, 0), 1);

        assertEquals(2, leftEdge.size());
        assertEquals(2, rightEdge.size());

        for (MeshVertex leftCorner : leftEdge) {
            MeshVertex match = rightEdge.stream()
                    .filter(rightCorner -> rightCorner.z() == leftCorner.z())
                    .findFirst()
                    .orElseThrow();

            assertEquals(leftCorner.y(), match.y(), 0);
            assertEquals(leftCorner.u(), match.u(), 0);
            assertEquals(leftCorner.v(), match.v(), 0);
            assertEquals(leftCorner.along(), match.along(), 0);
        }
    }

    @Test
    void cuttingKeepsTheWinding() {
        List<MeshVertex> forward = quadAcrossLine();
        List<MeshVertex> backward = new ArrayList<>(forward);

        Collections.reverse(backward);

        for (List<MeshVertex> polygon : List.of(forward, backward)) {
            double inputSign = Math.signum(signedArea(polygon));

            for (CellPolygon piece : GridClip.cut(polygon)) {
                assertEquals(inputSign, Math.signum(signedArea(piece.corners())));
            }
        }
    }

    @Test
    void negativeCoordinatesUseFloorCells() {
        List<MeshVertex> quad =
                List.of(vertex(-0.5, 0.2, 0), vertex(0.5, 0.2, 1), vertex(0.5, 0.4, 1), vertex(-0.5, 0.4, 0));

        List<CellPolygon> pieces = GridClip.cut(quad);

        assertEquals(2, pieces.size());
        pieceIn(pieces, -1, 0);
        pieceIn(pieces, 0, 0);
    }

    @Test
    void cornerOnALineIsKeptOnceAndSharedExactly() {
        MeshVertex onLine = vertex(1, 0.2, 0.5);
        List<MeshVertex> quad = List.of(vertex(0.5, 0.2, 0), onLine, vertex(1.5, 0.4, 1), vertex(0.5, 0.4, 0));

        List<CellPolygon> pieces = GridClip.cut(quad);

        assertEquals(2, pieces.size());
        assertEquals(4, pieceIn(pieces, 0, 0).corners().size());
        assertEquals(3, pieceIn(pieces, 1, 0).corners().size());

        for (CellPolygon piece : pieces) {
            assertEquals(piece.corners().size(), piece.corners().stream().distinct().count());
            assertEquals(1, piece.corners().stream().filter(corner -> corner.equals(onLine)).count());
        }
    }

    @Test
    void largeCoordinatesCutCleanly() {
        List<MeshVertex> quad = List.of(
                vertex(10000.5, -20000.3, 0),
                vertex(10001.5, -20000.3, 1),
                vertex(10001.5, -20000.1, 1),
                vertex(10000.5, -20000.1, 0));

        List<CellPolygon> pieces = GridClip.cut(quad);

        assertEquals(2, pieces.size());
        pieceIn(pieces, 10000, -20001);
        pieceIn(pieces, 10001, -20001);
    }

    @Test
    void edgeOnALineLeavesNoSliver() {
        List<MeshVertex> quad = List.of(
                vertex(10000.5, -20000.3, 0),
                vertex(10001, -20000.3, 1),
                vertex(10001, -20000.1, 1),
                vertex(10000.5, -20000.1, 0));

        List<CellPolygon> pieces = GridClip.cut(quad);

        assertEquals(1, pieces.size());
        assertEquals(10000, pieces.get(0).cellX());
    }
}
