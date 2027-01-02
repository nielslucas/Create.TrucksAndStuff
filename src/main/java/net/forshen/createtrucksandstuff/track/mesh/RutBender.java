package net.forshen.createtrucksandstuff.track.mesh;

import java.util.ArrayList;
import java.util.List;

/**
 * Lays a model over and over along a {@link RailLine} and bends it along the curve. Pure logic: no Minecraft types.
 */
public final class RutBender {
    /** The length along z of one copy of the model, in blocks. */
    public static final double COPY_LENGTH = 1.0;

    /** How far the bend reaches past both ends of the line, in blocks. */
    public static final double END_REACH = 1 / 32.0;

    /** The length along z of one slice of a copy, in blocks. */
    public static final double SLICE = 1 / 16.0;

    private RutBender() {}

    /** The distance along the line of the middle of the slice that holds a distance. */
    static double sliceMiddle(double along) {
        return (Math.floor((along + END_REACH) / SLICE) + 0.5) * SLICE - END_REACH;
    }

    /**
     * Copies of {@code model} laid every {@link #COPY_LENGTH} from {@code -END_REACH} to {@code line.length + END_REACH}.
     * Each copy is cut into slices of {@link #SLICE} along model z and clipped to that range. Every corner lands at
     * {@code point(d) + x * across(d)} with {@code d} the copy start plus its z, {@code across = (direction.z,
     * -direction.x)}; y stays the model y and {@code along} becomes {@code d}. Each slice polygon keeps the winding of
     * its model quad.
     */
    public static List<List<MeshVertex>> bend(RailLine line, List<ModelQuad> model) {
        List<List<MeshVertex>> bent = new ArrayList<>();

        for (double copyStart = -END_REACH; copyStart < line.length + END_REACH; copyStart += COPY_LENGTH) {
            double lowest = Math.max(0, -END_REACH - copyStart);
            double highest = Math.min(COPY_LENGTH, line.length + END_REACH - copyStart);

            for (int slice = 0; slice * SLICE < COPY_LENGTH; slice++) {
                double sliceStart = Math.max(slice * SLICE, lowest);
                double sliceEnd = Math.min((slice + 1) * SLICE, highest);

                if (sliceEnd - sliceStart <= 1e-12) {
                    continue;
                }

                for (ModelQuad quad : model) {
                    List<MeshVertex> piece = keep(keep(quad.corners(), sliceStart, true), sliceEnd, false);

                    if (!isSolid(piece) || !belongsToSlice(piece, sliceEnd, highest)) {
                        continue;
                    }

                    List<MeshVertex> corners = new ArrayList<>();

                    for (MeshVertex corner : piece) {
                        corners.add(place(line, copyStart, corner));
                    }

                    bent.add(corners);
                }
            }
        }

        return bent;
    }

    private static MeshVertex place(RailLine line, double copyStart, MeshVertex corner) {
        double distance = copyStart + corner.z();
        double[] point = line.point(distance);
        double[] direction = line.direction(distance);

        return new MeshVertex(
                point[0] + corner.x() * direction[1],
                corner.y(),
                point[1] - corner.x() * direction[0],
                corner.u(),
                corner.v(),
                distance);
    }

    /** The part of the convex polygon on one side of the plane {@code z = bound}: above it, or below it. */
    private static List<MeshVertex> keep(List<MeshVertex> polygon, double bound, boolean above) {
        List<MeshVertex> kept = new ArrayList<>();

        for (int index = 0; index < polygon.size(); index++) {
            MeshVertex current = polygon.get(index);
            MeshVertex next = polygon.get((index + 1) % polygon.size());
            boolean currentInside = above ? current.z() >= bound : current.z() <= bound;

            if (currentInside) {
                kept.add(current);
            }

            boolean crosses = (current.z() < bound && next.z() > bound) || (current.z() > bound && next.z() < bound);

            if (crosses) {
                kept.add(current.lerp(next, (bound - current.z()) / (next.z() - current.z())));
            }
        }

        return kept;
    }

    /** At least three corners and some area, measured in 3D from the first corner; a piece squeezed flat is dropped. */
    private static boolean isSolid(List<MeshVertex> piece) {
        if (piece.size() < 3) {
            return false;
        }

        MeshVertex origin = piece.get(0);
        double areaX = 0;
        double areaY = 0;
        double areaZ = 0;

        for (int index = 1; index < piece.size() - 1; index++) {
            MeshVertex current = piece.get(index);
            MeshVertex next = piece.get(index + 1);
            double firstX = current.x() - origin.x();
            double firstY = current.y() - origin.y();
            double firstZ = current.z() - origin.z();
            double secondX = next.x() - origin.x();
            double secondY = next.y() - origin.y();
            double secondZ = next.z() - origin.z();

            areaX += firstY * secondZ - firstZ * secondY;
            areaY += firstZ * secondX - firstX * secondZ;
            areaZ += firstX * secondY - firstY * secondX;
        }

        return Math.sqrt(areaX * areaX + areaY * areaY + areaZ * areaZ) > 1e-12;
    }

    /**
     * A piece lying in one plane {@code z = c} fits two neighbouring slices; it belongs to the one that starts at
     * {@code c}, or to the one that ends the clip range at {@code c} when that is short of a whole copy (the next copy
     * owns the plane at a copy border). Any other piece belongs to its slice.
     */
    private static boolean belongsToSlice(List<MeshVertex> piece, double sliceEnd, double highest) {
        double planeZ = piece.get(0).z();

        for (MeshVertex corner : piece) {
            if (Math.abs(corner.z() - planeZ) > 1e-12) {
                return true;
            }
        }

        if (planeZ < sliceEnd - 1e-12) {
            return true;
        }

        return sliceEnd == highest && highest < COPY_LENGTH;
    }
}
