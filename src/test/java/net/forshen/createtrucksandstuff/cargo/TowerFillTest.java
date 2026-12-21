package net.forshen.createtrucksandstuff.cargo;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;

import java.util.List;
import java.util.Set;
import net.forshen.createtrucksandstuff.cargo.TowerFill.Group;
import org.junit.jupiter.api.Test;

/** How a tower of stacked pallet groups hands out its packages: front stack first, nothing over a group that isn't full. */
class TowerFillTest {
    // bottom-front 0, bottom-back 1, top-front 2 on 0
    private static final List<Group> STACK = List.of(new Group(27, 0, 0, Set.of()), new Group(27, 1, 0, Set.of()),
        new Group(27, 0, 1, Set.of(0)));

    @Test
    void frontStackFillsBeforeTheBack() {
        assertArrayEquals(new int[] {27, 0, 10}, TowerFill.shown(STACK, 37));
        assertArrayEquals(new int[] {27, 6, 27}, TowerFill.shown(STACK, 60));
    }

    // the top group spans both bottom groups
    @Test
    void aGroupWaitsUntilEverythingBelowIsFull() {
        List<Group> spanning = List.of(new Group(27, 0, 0, Set.of()), new Group(27, 1, 0, Set.of()),
            new Group(54, 0, 1, Set.of(0, 1)));

        assertArrayEquals(new int[] {27, 20, 0}, TowerFill.shown(spanning, 47));
        assertArrayEquals(new int[] {27, 27, 5}, TowerFill.shown(spanning, 59));
    }

    @Test
    void moreThanFitsStopsAtCapacity() {
        assertArrayEquals(new int[] {27, 27, 27}, TowerFill.shown(STACK, 500));
    }

    @Test
    void nothingShowsNothing() {
        assertArrayEquals(new int[] {0, 0, 0}, TowerFill.shown(STACK, 0));
    }
}
