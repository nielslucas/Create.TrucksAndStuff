package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** Which eighths of a block its beams fill, and when the beams of two blocks run on into each other. */
class BeamCellsTest {
    private static final int NORTH = BeamCells.NORTH;
    private static final int EAST = BeamCells.EAST;
    private static final int NORTH_EAST_CUBE = NORTH & EAST;
    private static final int STAIR = BeamCells.of(BeamCells.FULL, NORTH);

    @Test
    void fourBeamsFillTheBlock() {
        int full = BeamCells.of(BeamCells.NORTH | BeamCells.SOUTH, BeamCells.EAST | BeamCells.WEST);

        for (int cell = 0; cell < 8; cell++) {
            assertTrue(BeamCells.contains(full, cell & 1, cell >> 2, cell >> 1 & 1));
        }
    }

    @Test
    void threeBeamsLeaveAStair() {
        assertTrue(BeamCells.contains(STAIR, 0, 0, 1));
        assertTrue(BeamCells.contains(STAIR, 1, 1, 0));
        assertFalse(BeamCells.contains(STAIR, 1, 1, 1));
    }

    @Test
    void aPointLiesInOneCell() {
        assertEquals(0, BeamCells.half(0.49));
        assertEquals(1, BeamCells.half(0.5));
        assertEquals(1, BeamCells.half(1));
    }

    @Test
    void aRowJoinsAlongItsLengthOnly() {
        int row = BeamCells.of(NORTH, 0);

        assertTrue(BeamCells.join(row, row, 1, 0, 0));
        assertTrue(BeamCells.join(row, row, -1, 0, 0));
        assertFalse(BeamCells.join(row, row, 0, 0, 1));
        assertFalse(BeamCells.join(row, row, 0, 1, 0));
        assertFalse(BeamCells.join(row, row, 1, 0, 1));
        assertFalse(BeamCells.join(row, BeamCells.of(0, NORTH), 1, 0, 0));
    }

    @Test
    void aCornerJoinsBothRows() {
        int northRow = BeamCells.of(NORTH, 0);
        int eastRow = BeamCells.of(EAST, 0);
        int outer = BeamCells.of(NORTH_EAST_CUBE, 0);
        int inner = BeamCells.of(NORTH | EAST, 0);

        assertTrue(BeamCells.join(outer, northRow, 1, 0, 0));
        assertTrue(BeamCells.join(outer, eastRow, 0, 0, -1));
        assertFalse(BeamCells.join(outer, northRow, -1, 0, 0));
        assertTrue(BeamCells.join(inner, northRow, -1, 0, 0));
        assertTrue(BeamCells.join(inner, eastRow, 0, 0, 1));
    }

    @Test
    void stairsJoinStairsAndNotALooseRow() {
        assertTrue(BeamCells.join(STAIR, STAIR, 1, 0, 0));
        assertFalse(BeamCells.join(STAIR, BeamCells.of(NORTH, 0), 1, 0, 0));
    }

    @Test
    void aWallOfStackedBeamsJoinsUpwards() {
        int wall = BeamCells.of(NORTH, NORTH);

        assertTrue(BeamCells.join(wall, wall, 0, 1, 0));
        assertTrue(BeamCells.join(wall, wall, 1, 1, 0));
        assertFalse(BeamCells.join(wall, wall, 0, 0, 1));
    }
}
