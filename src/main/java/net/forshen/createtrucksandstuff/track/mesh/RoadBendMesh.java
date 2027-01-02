package net.forshen.createtrucksandstuff.track.mesh;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

/**
 * The quads of a road bend drawn as its own mesh: every rut bent along its rail line, cut into block columns, lifted
 * onto the curve (or the stepped slope) and given a riser on each step. Pure logic: no Minecraft types.
 */
public final class RoadBendMesh {
    /** A rut sits this far above the curve: the model's lift over the road, less the sink and the z-fighting offset. */
    private static final double LIFT = 3 / 16.0 - 2 / 16.0 - 1 / 256.0;

    /** Keeps a curve that is rounded to a hair below its block in that block. */
    private static final double ROUNDING = 1e-6;

    private RoadBendMesh() {}

    /** One rut: its rail line, the model laid along it and the smooth curve height at a distance along the line. */
    public record Rut(RailLine line, List<ModelQuad> model, DoubleUnaryOperator curveY) {
        /** The curve height that decides how high a piece lies; all pieces of one slice agree when steps follow the rut. */
        double stepY(double along, CellHeights heights) {
            return curveY.applyAsDouble(heights.stepsAlongRut() ? RutBender.sliceMiddle(along) : along);
        }
    }

    /**
     * The quads of all {@code ruts}, in world coordinates. Each piece of a rut inside one block column lies at that
     * column's height plus {@link #LIFT} plus the model y (smooth: per corner on the curve). When stepped, a piece that
     * borders a lower column gets risers down to it.
     */
    public static List<MeshQuad> build(List<Rut> ruts, CellHeights heights, SpriteRect riser) {
        List<MeshQuad> quads = new ArrayList<>();
        Risers risers = new Risers(heights, riser);

        for (Rut rut : ruts) {
            for (List<MeshVertex> slice : RutBender.bend(rut.line(), rut.model())) {
                for (CellPolygon piece : GridClip.cut(slice)) {
                    addPiece(quads, risers, rut, heights, piece);
                }
            }
        }

        return quads;
    }

    private static void addPiece(
            List<MeshQuad> quads, Risers risers, Rut rut, CellHeights heights, CellPolygon piece) {
        double meanAlong = 0;

        for (MeshVertex corner : piece.corners()) {
            meanAlong += corner.along() / piece.corners().size();
        }

        double[] rail = rut.line().point(meanAlong);
        double height =
                heights.height(piece.cellX(), piece.cellZ(), rut.stepY(meanAlong, heights), rail[0], rail[1]);
        List<MeshVertex> top = new ArrayList<>();

        for (MeshVertex corner : piece.corners()) {
            double base = heights.stepped() ? height : rut.curveY().applyAsDouble(corner.along());

            top.add(new MeshVertex(
                    corner.x(), base + LIFT + corner.y(), corner.z(), corner.u(), corner.v(), corner.along()));
        }

        fan(quads, top, piece.cellX(), (int) Math.floor(height + ROUNDING), piece.cellZ());

        if (heights.stepped()) {
            risers.add(quads, piece, top, height, rut);
        }
    }

    /** Quads from the first corner; two corners left over make a quad that repeats its last corner. */
    private static void fan(List<MeshQuad> quads, List<MeshVertex> polygon, int cellX, int cellY, int cellZ) {
        MeshVertex first = polygon.get(0);

        for (int index = 1; index < polygon.size() - 1; index += 2) {
            MeshVertex second = polygon.get(index);
            MeshVertex third = polygon.get(index + 1);
            MeshVertex fourth = index + 2 < polygon.size() ? polygon.get(index + 2) : third;
            MeshQuad quad = MeshQuad.of(first, second, third, fourth, cellX, cellY, cellZ);

            if (quad != null) {
                quads.add(quad);
            }
        }
    }
}
