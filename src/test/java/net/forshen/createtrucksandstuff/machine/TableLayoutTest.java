package net.forshen.createtrucksandstuff.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TableLayoutTest {
    // nine kinds of ingredients and nine kinds of results
    private static final int MOST_ITEMS = 18;
    private static final double HALF_ITEM = 0.25;

    @Test
    void oneItemLiesInTheMiddle() {
        assertEquals(new TableLayout.Spot(0, 0), TableLayout.of(1).spot(0));
    }

    @Test
    void everyItemHasItsOwnSpotOnTheTable() {
        for (int count = 1; count <= MOST_ITEMS; count++) {
            TableLayout layout = TableLayout.of(count);
            Set<TableLayout.Spot> spots = new HashSet<>();

            for (int index = 0; index < count; index++) {
                TableLayout.Spot spot = layout.spot(index);
                double reach = Math.max(Math.abs(spot.x()), Math.abs(spot.z())) + HALF_ITEM * layout.scale();

                assertTrue(reach <= 0.5, count + " items: item " + index + " hangs over the edge");
                spots.add(spot);
            }

            assertEquals(count, spots.size());
        }
    }
}
