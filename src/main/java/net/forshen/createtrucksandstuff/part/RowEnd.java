package net.forshen.createtrucksandstuff.part;

import java.util.OptionalInt;
import java.util.function.IntPredicate;

/** Finds where a row of parts ends. Pure Java so it can be unit tested. */
final class RowEnd {
    private RowEnd() {
    }

    /**
     * The number of steps from the clicked part to the free place after its row, or empty when something else stands
     * there or the row is longer than the range.
     */
    static OptionalInt find(int range, IntPredicate inRow, IntPredicate free) {
        for (int step = 1; step <= range; step++) {
            if (inRow.test(step)) {
                continue;
            }

            return free.test(step) ? OptionalInt.of(step) : OptionalInt.empty();
        }

        return OptionalInt.empty();
    }
}
