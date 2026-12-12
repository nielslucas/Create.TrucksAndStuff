package net.forshen.createtrucksandstuff.track.mesh;

import org.jetbrains.annotations.Nullable;

/**
 * One quad of a road bend in world coordinates, with its normal and the cell its light is read from. A triangle repeats
 * its last corner. Pure data: no Minecraft types.
 */
public record MeshQuad(
        MeshVertex a,
        MeshVertex b,
        MeshVertex c,
        MeshVertex d,
        float normalX,
        float normalY,
        float normalZ,
        int cellX,
        int cellY,
        int cellZ) {
    /** The quad with its normal from {@code (b - a) x (d - a)}; null when that has no area. */
    static @Nullable MeshQuad of(
            MeshVertex a, MeshVertex b, MeshVertex c, MeshVertex d, int cellX, int cellY, int cellZ) {
        double firstX = b.x() - a.x();
        double firstY = b.y() - a.y();
        double firstZ = b.z() - a.z();
        double secondX = d.x() - a.x();
        double secondY = d.y() - a.y();
        double secondZ = d.z() - a.z();
        double normalX = firstY * secondZ - firstZ * secondY;
        double normalY = firstZ * secondX - firstX * secondZ;
        double normalZ = firstX * secondY - firstY * secondX;
        double length = Math.sqrt(normalX * normalX + normalY * normalY + normalZ * normalZ);

        if (length < 1e-12) {
            return null;
        }

        return new MeshQuad(
                a,
                b,
                c,
                d,
                (float) (normalX / length),
                (float) (normalY / length),
                (float) (normalZ / length),
                cellX,
                cellY,
                cellZ);
    }
}
