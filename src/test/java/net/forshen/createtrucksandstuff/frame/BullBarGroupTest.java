package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * A bull bar's group is every bull bar reachable from it over joined sides: the wrench switches all of them at once.
 * Positions here are numbers on a line.
 */
class BullBarGroupTest {
    @Test
    void findsEveryJoinedBlockAndStopsAtAGap() {
        Map<Integer, List<Integer>> joined = Map.of(1, List.of(2), 2, List.of(1, 3), 3, List.of(2), 5, List.of());

        assertEquals(Set.of(1, 2, 3), BullBarGroup.connected(2, joined::get, 256));
    }

    @Test
    void aBlockOnItsOwnIsItsOwnGroup() {
        assertEquals(Set.of(7), BullBarGroup.connected(7, position -> List.of(), 256));
    }

    @Test
    void stopsAtTheLimitNearestFirst() {
        // an endless line: every number joins the one before and the one after it
        assertEquals(Set.of(-1, 0, 1), BullBarGroup.connected(0, number -> List.of(number - 1, number + 1), 3));
    }
}
