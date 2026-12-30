package net.forshen.createtrucksandstuff.depot;

/**
 * The eighths of a block that its beams fill, as bits. One half of the block is four bits: +1 for the east side, +2 for
 * the south side. The whole block is eight bits: the lower half, then the upper half.
 */
final class BeamCells {
    static final int NORTH = 0b0011;
    static final int SOUTH = 0b1100;
    static final int WEST = 0b0101;
    static final int EAST = 0b1010;
    static final int FULL = 0b1111;
    static final int FULL_BLOCK = 0b1111_1111;

    private BeamCells() {
    }

    static int of(int bottom, int top) {
        return bottom | top << 4;
    }

    /** Whether the eighth is filled; each coordinate is 0 for the west, lower or north side and 1 for the other. */
    static boolean contains(int cells, int x, int y, int z) {
        return (cells >> (x + 2 * z + 4 * y) & 1) == 1;
    }

    /** The side (0 or 1) of the block that a coordinate from 0 to 1 lies in. */
    static int half(double coordinate) {
        return coordinate < 0.5 ? 0 : 1;
    }

    /**
     * Whether beams run on from one block into the other, which lies at the given offset (-1, 0 or 1 per axis): the
     * same eighths are filled on both sides of the border between them.
     */
    static boolean join(int cells, int otherCells, int offsetX, int offsetY, int offsetZ) {
        boolean filled = false;

        for (int cell = 0; cell < 8; cell++) {
            int x = cell & 1;
            int z = cell >> 1 & 1;
            int y = cell >> 2;

            if (!touches(x, offsetX) || !touches(y, offsetY) || !touches(z, offsetZ)) {
                continue;
            }

            boolean here = contains(cells, x, y, z);

            if (here != contains(otherCells, across(x, offsetX), across(y, offsetY), across(z, offsetZ))) {
                return false;
            }

            filled |= here;
        }

        return filled;
    }

    private static boolean touches(int coordinate, int offset) {
        return offset == 0 || coordinate == (offset > 0 ? 1 : 0);
    }

    private static int across(int coordinate, int offset) {
        return offset == 0 ? coordinate : 1 - coordinate;
    }
}
