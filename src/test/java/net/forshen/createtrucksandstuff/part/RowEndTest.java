package net.forshen.createtrucksandstuff.part;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalInt;
import org.junit.jupiter.api.Test;

class RowEndTest {
    private static final int RANGE = 4;

    // one character per step away from the clicked part: P a part of the row, . free, # something else
    private static OptionalInt find(String steps) {
        return RowEnd.find(RANGE, step -> steps.charAt(step - 1) == 'P', step -> steps.charAt(step - 1) == '.');
    }

    @Test
    void aSinglePartGrowsBesideItself() {
        assertEquals(OptionalInt.of(1), find("...."));
    }

    @Test
    void aRowGrowsAtItsEnd() {
        assertEquals(OptionalInt.of(3), find("PP.."));
    }

    @Test
    void theLastPlaceInRangeCounts() {
        assertEquals(OptionalInt.of(4), find("PPP."));
    }

    @Test
    void aRowLongerThanTheRangeDoesNotGrow() {
        assertEquals(OptionalInt.empty(), find("PPPP"));
    }

    @Test
    void anotherBlockEndsTheRow() {
        assertEquals(OptionalInt.empty(), find("P#.."));
    }
}
