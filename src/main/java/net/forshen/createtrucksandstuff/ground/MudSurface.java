package net.forshen.createtrucksandstuff.ground;

import java.util.ArrayList;
import java.util.List;

/**
 * A block or slab of mud with grooves in it: how deep each of its 16 x 16 pixels is cut, and the faces that takes. It also knows
 * the row of pixels around it, to leave out the walls where a groove goes on. Pure logic: no Minecraft types.
 */
public final class MudSurface {
    private static final int SIZE = 16;
    private static final int OPEN = SIZE;

    private final int bottom;
    private final int top;
    private final int[][] depths = new int[SIZE + 2][SIZE + 2];

    /** Where a face looks. */
    public enum Side {
        UP(0, 0), NORTH(0, -1), SOUTH(0, 1), WEST(-1, 0), EAST(1, 0);

        private final int stepX;
        private final int stepZ;

        Side(int stepX, int stepZ) {
            this.stepX = stepX;
            this.stepZ = stepZ;
        }
    }

    /** A flat face in pixels; inside is the bottom or a wall of a groove, otherwise it lies on the side of the block. */
    public record Face(Side side, boolean isInside, int fromX, int fromY, int fromZ, int toX, int toY, int toZ) {
    }

    /** Mud from one height in its block to another, in pixels. */
    public MudSurface(int bottom, int top) {
        this.bottom = bottom;
        this.top = top;
    }

    /** Cuts a pixel at least this deep. From -1 to 16: the row around the block counts too. */
    public void cut(int x, int z, int depth) {
        depths[x + 1][z + 1] = Math.max(depths[x + 1][z + 1], depth);
    }

    /** There is nothing beside the block here that could hold up a wall. */
    public void open(int x, int z) {
        cut(x, z, OPEN);
    }

    public boolean isCut() {
        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                if (depth(x, z) > 0) {
                    return true;
                }
            }
        }

        return false;
    }

    /** All faces but the bottom one. */
    public List<Face> faces() {
        List<Face> faces = new ArrayList<>();

        addFlat(faces);

        for (Side side : List.of(Side.NORTH, Side.SOUTH, Side.WEST, Side.EAST)) {
            addOutside(faces, side);

            for (int row = 0; row < SIZE; row++) {
                addWalls(faces, side, row);
            }
        }

        return faces;
    }

    /** A wall on the edge of the block, up to firm ground beside it: a road goes on there with flat ruts on top. */
    public boolean endsUnderFlatRut(Face face) {
        if (!face.isInside || face.side == Side.UP || face.toY != top) {
            return false;
        }

        int plane = face.side.stepX != 0 ? face.fromX : face.fromZ;

        return plane == 0 || plane == SIZE;
    }

    private int depth(int x, int z) {
        return depths[x + 1][z + 1];
    }

    /** The top and the bottoms of the grooves, in as few rectangles as a simple search finds. */
    private void addFlat(List<Face> faces) {
        boolean[][] done = new boolean[SIZE][SIZE];

        for (int x = 0; x < SIZE; x++) {
            for (int z = 0; z < SIZE; z++) {
                if (done[x][z]) {
                    continue;
                }

                int depth = depth(x, z);
                int endZ = z + 1;

                while (endZ < SIZE && !done[x][endZ] && depth(x, endZ) == depth) {
                    endZ++;
                }

                int endX = x + 1;

                while (endX < SIZE && isFree(done, endX, z, endZ, depth)) {
                    endX++;
                }

                for (int doneX = x; doneX < endX; doneX++) {
                    for (int doneZ = z; doneZ < endZ; doneZ++) {
                        done[doneX][doneZ] = true;
                    }
                }

                faces.add(new Face(Side.UP, depth > 0, x, top - depth, z, endX, top - depth, endZ));
            }
        }
    }

    private boolean isFree(boolean[][] done, int x, int startZ, int endZ, int depth) {
        for (int z = startZ; z < endZ; z++) {
            if (done[x][z] || depth(x, z) != depth) {
                return false;
            }
        }

        return true;
    }

    /** The side of the block, up to the surface. */
    private void addOutside(List<Face> faces, Side side) {
        boolean isFarSide = side.stepX + side.stepZ > 0;
        int row = isFarSide ? SIZE - 1 : 0;
        int start = 0;

        for (int along = 1; along <= SIZE; along++) {
            int depth = rowDepth(side, row, start);

            if (along < SIZE && rowDepth(side, row, along) == depth) {
                continue;
            }

            faces.add(upright(side, false, isFarSide ? SIZE : 0, start, along, bottom, top - depth));
            start = along;
        }
    }

    /** The walls that look to this side, from the pixels of one row up to the higher ones behind them. */
    private void addWalls(List<Face> faces, Side side, int row) {
        int step = side.stepX + side.stepZ;
        int start = 0;

        for (int along = 1; along <= SIZE; along++) {
            int depth = rowDepth(side, row, start);
            int behind = rowDepth(side, row - step, start);

            if (along < SIZE && rowDepth(side, row, along) == depth && rowDepth(side, row - step, along) == behind) {
                continue;
            }

            if (behind < depth) {
                faces.add(upright(side, true, step > 0 ? row : row + 1, start, along, top - depth, top - behind));
            }

            start = along;
        }
    }

    /** A row lies across the way the side looks. */
    private int rowDepth(Side side, int row, int along) {
        return side.stepX != 0 ? depth(row, along) : depth(along, row);
    }

    private static Face upright(Side side, boolean isInside, int plane, int start, int end, int fromY, int toY) {
        if (side.stepX != 0) {
            return new Face(side, isInside, plane, fromY, start, plane, toY, end);
        }

        return new Face(side, isInside, start, fromY, plane, end, toY, plane);
    }
}
