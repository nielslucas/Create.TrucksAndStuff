package net.forshen.createtrucksandstuff.track.mesh;

import java.util.List;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;

/**
 * The vertical faces of a stepped bend. A piece that lies against a lower block column gets a riser along each of its
 * edges on that grid line, from its top down to the lower top, in bands of half a block. Only the higher side builds
 * them. A piece lies in one block column, so its edge never crosses a whole-block coordinate along the line. Pure
 * logic: no Minecraft types.
 */
final class Risers {
    /**
     * A riser stands this far in front of the block face it covers, in the lower column: it does not z-fight with the
     * face, and Flywheel's flat light reads the open block in front of it instead of flickering into the solid one.
     */
    static final double FACE_OFFSET = 1 / 512.0;

    private static final double TOLERANCE = 1e-9;
    /** Past the edge, so the height is looked up in the lower column and not in the one the piece lies in. */
    private static final double PAST_EDGE = 1 / 64.0;

    /** Into the next slice of the rut. */
    private static final double PAST_SLICE = 1e-6;

    private final CellHeights heights;
    private final SpriteRect sprite;

    Risers(CellHeights heights, SpriteRect sprite) {
        this.heights = heights;
        this.sprite = sprite;
    }

    /**
     * Adds the risers of {@code piece}, whose lifted corners are {@code top} and whose cell height is {@code height}.
     * The lower column's height is looked up (and so fixed) from the rut at the edge, as a piece there would.
     */
    void add(
            List<MeshQuad> quads,
            CellPolygon piece,
            List<MeshVertex> top,
            double height,
            RoadBendMesh.Rut rut) {
        double pieceAlong = top.stream().mapToDouble(MeshVertex::along).average().orElseThrow();

        for (int index = 0; index < top.size(); index++) {
            MeshVertex start = top.get(index);
            MeshVertex end = top.get((index + 1) % top.size());
            boolean onXLine = onGridLine(start.x(), end.x());
            boolean onZLine = onGridLine(start.z(), end.z());
            boolean isAcross = heights.stepsAlongRut() && Math.abs(start.along() - end.along()) < TOLERANCE;

            if (onXLine == onZLine && !isAcross) {
                continue;
            }

            int cellStepX = onXLine && !onZLine ? (piece.cellX() == Math.round(start.x()) ? -1 : 1) : 0;
            int cellStepZ = onZLine && !onXLine ? (piece.cellZ() == Math.round(start.z()) ? -1 : 1) : 0;
            double meanAlong = (start.along() + end.along()) / 2;
            double[] direction = rut.line().direction(meanAlong);
            double way = Math.signum(meanAlong - pieceAlong);
            boolean isBetweenCells = onXLine != onZLine;
            double stepX = isBetweenCells ? cellStepX : way * direction[0];
            double stepZ = isBetweenCells ? cellStepZ : way * direction[1];
            double lowerAlong = heights.stepsAlongRut() ? meanAlong + way * PAST_SLICE : meanAlong;
            double[] rail = rut.line().point(meanAlong);
            int lowerX = piece.cellX() + cellStepX;
            int lowerZ = piece.cellZ() + cellStepZ;
            double lowerHeight =
                    heights.height(lowerX, lowerZ, rut.stepY(lowerAlong, heights),
                            rail[0] + stepX * PAST_EDGE, rail[1] + stepZ * PAST_EDGE);
            double drop = height - lowerHeight;

            if (drop <= TOLERANCE) {
                continue;
            }

            int bands = (int) Math.ceil(drop / SteppedSlope.STEP - TOLERANCE);
            int lowerY = (int) Math.floor(lowerHeight);

            for (int band = 0; band < bands; band++) {
                double bandTop = band * SteppedSlope.STEP;
                double bandBottom = Math.min(drop, bandTop + SteppedSlope.STEP);
                double bottomFraction = (bandBottom - bandTop) / SteppedSlope.STEP;
                MeshVertex startTop = corner(start, stepX, stepZ, bandTop, 0);
                MeshVertex endTop = corner(end, stepX, stepZ, bandTop, 0);
                MeshVertex startBottom = corner(start, stepX, stepZ, bandBottom, bottomFraction);
                MeshVertex endBottom = corner(end, stepX, stepZ, bandBottom, bottomFraction);
                MeshQuad quad = MeshQuad.of(startTop, startBottom, endBottom, endTop, lowerX, lowerY, lowerZ);

                if (quad == null) {
                    continue;
                }

                if (quad.normalX() * stepX + quad.normalZ() * stepZ > 0) {
                    quads.add(quad);
                    continue;
                }

                quads.add(MeshQuad.of(endTop, endBottom, startBottom, startTop, lowerX, lowerY, lowerZ));
            }
        }
    }

    /**
     * The corner {@code depth} below an edge corner and off the face. It keeps the rut's u, so the texture's columns
     * (the rims) run on down the face from the rut's edges; v goes down the band.
     */
    private MeshVertex corner(MeshVertex edgeCorner, double stepX, double stepZ, double depth, double bandFraction) {
        return new MeshVertex(
                edgeCorner.x() + stepX * FACE_OFFSET,
                edgeCorner.y() - depth,
                edgeCorner.z() + stepZ * FACE_OFFSET,
                edgeCorner.u(),
                sprite.v0() + bandFraction * (sprite.v1() - sprite.v0()),
                edgeCorner.along());
    }

    /** Both coordinates on one whole-number grid line. */
    private static boolean onGridLine(double first, double second) {
        return Math.abs(first - second) < TOLERANCE && Math.abs(first - Math.round(first)) < TOLERANCE;
    }
}
