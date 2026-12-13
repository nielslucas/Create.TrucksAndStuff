package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * A grille's sides are seen from its front. A mirror turns the grille around, so the side that was joined on its left is
 * now on its right; up and down stay where they are.
 */
class GrilleSidesTest {
    @Test
    void aMirrorSwapsLeftAndRight() {
        assertEquals(new GrilleSides(true, false, false, true), new GrilleSides(true, false, true, false).mirrored());
    }

    @Test
    void aMirrorKeepsUpAndDown() {
        assertEquals(new GrilleSides(true, false, false, false), new GrilleSides(true, false, false, false).mirrored());
        assertEquals(new GrilleSides(false, true, true, true), new GrilleSides(false, true, true, true).mirrored());
    }
}
