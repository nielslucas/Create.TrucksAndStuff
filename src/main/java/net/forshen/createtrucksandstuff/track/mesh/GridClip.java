package net.forshen.createtrucksandstuff.track.mesh;

import java.util.ArrayList;
import java.util.List;

/**
 * Cuts a convex polygon with the block grid (every integer x and z line it crosses), so each piece lies in one block
 * column. Pure logic: no Minecraft types.
 */
public final class GridClip {
    private GridClip() {}

    /**
     * The pieces of {@code polygon} (convex, any y) after cutting with every plane {@code x = n} and {@code z = n} it
     * crosses. Each piece is convex and keeps the winding; every attribute is interpolated linearly at a cut. A piece's
     * cell is the floor of its centroid.
     */
    public static List<CellPolygon> cut(List<MeshVertex> polygon) {
        List<List<MeshVertex>> pieces = new ArrayList<>();

        pieces.add(polygon);
        pieces = cutAlongAxis(pieces, true);
        pieces = cutAlongAxis(pieces, false);

        List<CellPolygon> cells = new ArrayList<>();

        for (List<MeshVertex> piece : pieces) {
            double centroidX = 0;
            double centroidZ = 0;

            for (MeshVertex corner : piece) {
                centroidX += corner.x();
                centroidZ += corner.z();
            }

            centroidX /= piece.size();
            centroidZ /= piece.size();
            cells.add(new CellPolygon((int) Math.floor(centroidX), (int) Math.floor(centroidZ), List.copyOf(piece)));
        }

        return cells;
    }

    private static List<List<MeshVertex>> cutAlongAxis(List<List<MeshVertex>> pieces, boolean alongX) {
        double lowest = Double.POSITIVE_INFINITY;
        double highest = Double.NEGATIVE_INFINITY;

        for (List<MeshVertex> piece : pieces) {
            for (MeshVertex corner : piece) {
                lowest = Math.min(lowest, coordinate(corner, alongX));
                highest = Math.max(highest, coordinate(corner, alongX));
            }
        }

        List<List<MeshVertex>> current = pieces;

        for (long line = (long) Math.floor(lowest) + 1; line < highest; line++) {
            current = splitAll(current, alongX, line);
        }

        return current;
    }

    /** Splits every polygon that the line crosses; the others pass through. */
    private static List<List<MeshVertex>> splitAll(List<List<MeshVertex>> pieces, boolean alongX, double line) {
        List<List<MeshVertex>> result = new ArrayList<>();

        for (List<MeshVertex> piece : pieces) {
            List<MeshVertex> low = side(piece, alongX, line, true);
            List<MeshVertex> high = side(piece, alongX, line, false);

            if (isSolid(low)) {
                result.add(low);
            }

            if (isSolid(high)) {
                result.add(high);
            }
        }

        return result;
    }

    /** At least three corners and some area; a piece squeezed onto the line is dropped. */
    private static boolean isSolid(List<MeshVertex> piece) {
        if (piece.size() < 3) {
            return false;
        }

        MeshVertex origin = piece.get(0);
        double twiceArea = 0;

        for (int index = 1; index < piece.size() - 1; index++) {
            MeshVertex current = piece.get(index);
            MeshVertex next = piece.get(index + 1);

            twiceArea += (current.x() - origin.x()) * (next.z() - origin.z())
                    - (next.x() - origin.x()) * (current.z() - origin.z());
        }

        return Math.abs(twiceArea) > 1e-12;
    }

    /** One Sutherland-Hodgman pass: the part of the polygon at or below the line, or at or above it. */
    private static List<MeshVertex> side(List<MeshVertex> polygon, boolean alongX, double line, boolean low) {
        List<MeshVertex> result = new ArrayList<>();

        for (int index = 0; index < polygon.size(); index++) {
            MeshVertex current = polygon.get(index);
            MeshVertex next = polygon.get((index + 1) % polygon.size());
            boolean currentInside = inside(coordinate(current, alongX), line, low);
            boolean nextInside = inside(coordinate(next, alongX), line, low);

            if (currentInside) {
                result.add(current);
            }

            double currentValue = coordinate(current, alongX);
            double nextValue = coordinate(next, alongX);

            if ((currentValue < line && nextValue > line) || (currentValue > line && nextValue < line)) {
                result.add(crossing(current, next, alongX, line));
            }
        }

        return result;
    }

    private static boolean inside(double value, double line, boolean low) {
        return low ? value <= line : value >= line;
    }

    /**
     * Where the segment meets the line. The endpoints are taken in a fixed order (lower first), so the two pieces on
     * either side compute the identical corner whichever way they walk the edge.
     */
    private static MeshVertex crossing(MeshVertex first, MeshVertex second, boolean alongX, double line) {
        MeshVertex lower = first;
        MeshVertex upper = second;

        if (coordinate(first, alongX) > coordinate(second, alongX)) {
            lower = second;
            upper = first;
        }

        double lowerValue = coordinate(lower, alongX);
        double fraction = (line - lowerValue) / (coordinate(upper, alongX) - lowerValue);
        MeshVertex point = lower.lerp(upper, fraction);

        if (alongX) {
            return new MeshVertex(line, point.y(), point.z(), point.u(), point.v(), point.along());
        }

        return new MeshVertex(point.x(), point.y(), line, point.u(), point.v(), point.along());
    }

    private static double coordinate(MeshVertex vertex, boolean alongX) {
        return alongX ? vertex.x() : vertex.z();
    }
}
