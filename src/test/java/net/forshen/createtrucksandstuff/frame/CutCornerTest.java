package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * Where a placed Truck Steel Deck Corner gets its cut: its straight sides go against the decks next to it, the cut
 * toward the open sides. Without decks to go by, the click decides: on a block's side face the cut points away from
 * that block (its straight side lies against it), on a top face at the corner nearest the click.
 */
class CutCornerTest {
    private static final CutCorner.Corner NORTH_EAST = new CutCorner.Corner(true, false);
    private static final CutCorner.Corner SOUTH_EAST = new CutCorner.Corner(true, true);
    private static final CutCorner.Corner SOUTH_WEST = new CutCorner.Corner(false, true);
    private static final CutCorner.Corner NORTH_WEST = new CutCorner.Corner(false, false);

    // decks north, east, south, west
    private static final boolean[] NO_DECKS = {false, false, false, false};

    @Test
    void topClickCutsTheNearestCorner() {
        assertEquals(NORTH_EAST, CutCorner.choose(0.8, 0.2, 0, 0, NO_DECKS));
        assertEquals(SOUTH_WEST, CutCorner.choose(0.2, 0.8, 0, 0, NO_DECKS));
    }

    // clicked on the east face of a block to the west: the cut goes east, away from it
    @Test
    void sideClickCutsAwayFromTheClickedBlock() {
        assertEquals(NORTH_EAST, CutCorner.choose(0, 0.2, 1, 0, NO_DECKS));
        assertEquals(SOUTH_EAST, CutCorner.choose(0, 0.9, 1, 0, NO_DECKS));
        assertEquals(SOUTH_WEST, CutCorner.choose(0.1, 0, 0, 1, NO_DECKS));
    }

    // a deck to the west and one to the south: the straight sides go there, whatever the click says
    @Test
    void straightSidesGoAgainstTheDecks() {
        boolean[] decksSouthAndWest = {false, false, true, true};

        assertEquals(NORTH_EAST, CutCorner.choose(0.1, 0.9, 0, 0, decksSouthAndWest));
        assertEquals(NORTH_EAST, CutCorner.choose(0, 0.9, 1, 0, decksSouthAndWest));
    }

    // one deck to the west: the cut goes east; north or south comes from the click
    @Test
    void oneDeckLeavesTheOtherSideToTheClick() {
        boolean[] deckWest = {false, false, false, true};

        assertEquals(NORTH_EAST, CutCorner.choose(0.3, 0.2, 0, 0, deckWest));
        assertEquals(SOUTH_EAST, CutCorner.choose(0.3, 0.8, 0, 0, deckWest));
    }
}
