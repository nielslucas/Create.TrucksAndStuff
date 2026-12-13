package net.forshen.createtrucksandstuff.exhaust;

import static net.forshen.createtrucksandstuff.exhaust.ExhaustPipePiece.BOTTOM;
import static net.forshen.createtrucksandstuff.exhaust.ExhaustPipePiece.MIDDLE;
import static net.forshen.createtrucksandstuff.exhaust.ExhaustPipePiece.SINGLE;
import static net.forshen.createtrucksandstuff.exhaust.ExhaustPipePiece.TOP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Exhaust pipes stacked on top of each other make one pipe: the bottom one gets the heat shield, the top one the cut
 * end. The wrench walks through the four pieces by hand.
 */
class ExhaustPipePieceTest {
    @Test
    void aPipeOnItsOwnIsSingle() {
        assertEquals(SINGLE, ExhaustPipePiece.joined(false, false));
    }

    @Test
    void aPipeWithOneAboveIsTheBottom() {
        assertEquals(BOTTOM, ExhaustPipePiece.joined(true, false));
    }

    @Test
    void aPipeBetweenTwoIsTheMiddle() {
        assertEquals(MIDDLE, ExhaustPipePiece.joined(true, true));
    }

    @Test
    void aPipeWithOneBelowIsTheTop() {
        assertEquals(TOP, ExhaustPipePiece.joined(false, true));
    }

    @Test
    void theWrenchCyclesThroughAllFour() {
        assertEquals(BOTTOM, SINGLE.next());
        assertEquals(MIDDLE, BOTTOM.next());
        assertEquals(TOP, MIDDLE.next());
        assertEquals(SINGLE, TOP.next());
    }

    @Test
    void piecesAreTheirTwoParts() {
        assertTrue(SINGLE.shield() && SINGLE.tip());
        assertTrue(BOTTOM.shield() && !BOTTOM.tip());
        assertTrue(!MIDDLE.shield() && !MIDDLE.tip());
        assertTrue(!TOP.shield() && TOP.tip());
    }
}
