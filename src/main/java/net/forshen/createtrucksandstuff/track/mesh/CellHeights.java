package net.forshen.createtrucksandstuff.track.mesh;

import java.util.HashMap;
import java.util.Map;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import org.jetbrains.annotations.Nullable;

/**
 * The height of each block column (cell) of one bend: the curve itself when smooth; when stepped, the height the
 * stepped slope gives the cell, or else (at the first use) the height of the cell the rail is in. One instance serves
 * both ruts of a bend, so every piece in a cell agrees. Pure logic: no Minecraft types.
 */
public final class CellHeights {
    private final @Nullable SteppedSlope slope;
    private final boolean alongRut;
    private final Map<Cell, Double> firstUse = new HashMap<>();

    private CellHeights(@Nullable SteppedSlope slope, boolean alongRut) {
        this.slope = slope;
        this.alongRut = alongRut;
    }

    public static CellHeights stepped(SteppedSlope slope) {
        return new CellHeights(slope, false);
    }

    /**
     * For ruts beside the main ones: on the slope's own blocks they lie on those, and elsewhere both ruts step where the
     * wheels do, also halfway a block.
     */
    public static CellHeights alongRut(SteppedSlope slope) {
        return new CellHeights(slope, true);
    }

    public static CellHeights smooth() {
        return new CellHeights(null, false);
    }

    public boolean stepped() {
        return slope != null;
    }

    /** Whether a step can be anywhere along a rut instead of only between two blocks. */
    public boolean stepsAlongRut() {
        return alongRut;
    }

    /**
     * The height of the cell; {@code curveY} is the smooth curve height and ({@code railX}, {@code railZ}) the point of
     * the rail line where the caller is. A cell no path enters (a rut's edge clipping its corner) lies level with the
     * cell the rail is in, so the rut does not lift or sink there; only past the slope's paths is the curve rounded.
     */
    public double height(int cellX, int cellZ, double curveY, double railX, double railZ) {
        if (slope == null) {
            return curveY;
        }

        Double known = slope.knownCellHeight(cellX, cellZ);

        if (known != null) {
            return known;
        }

        if (alongRut) {
            return rounded(curveY);
        }

        return firstUse.computeIfAbsent(new Cell(cellX, cellZ), cell -> {
            Double railCell = slope.knownCellHeight((int) Math.floor(railX), (int) Math.floor(railZ));

            if (railCell != null) {
                return railCell;
            }

            return rounded(curveY);
        });
    }

    private static double rounded(double curveY) {
        return Math.round(curveY / SteppedSlope.STEP) * SteppedSlope.STEP;
    }

    private record Cell(int cellX, int cellZ) {}
}
