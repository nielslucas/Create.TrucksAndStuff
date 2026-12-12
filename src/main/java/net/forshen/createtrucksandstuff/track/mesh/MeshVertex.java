package net.forshen.createtrucksandstuff.track.mesh;

/**
 * One corner of a road mesh polygon, in world blocks, with its texture coordinates and the distance along the rail
 * line. Pure data: no Minecraft types.
 */
public record MeshVertex(double x, double y, double z, double u, double v, double along) {
    /** The vertex {@code fraction} of the way from this one to {@code other}, every attribute interpolated linearly. */
    public MeshVertex lerp(MeshVertex other, double fraction) {
        return new MeshVertex(
                x + (other.x - x) * fraction,
                y + (other.y - y) * fraction,
                z + (other.z - z) * fraction,
                u + (other.u - u) * fraction,
                v + (other.v - v) * fraction,
                along + (other.along - along) * fraction);
    }
}
