package net.forshen.createtrucksandstuff.depot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * A click on a block face lands in its middle or in the outer 4 px of one of its four edges; the panel then stands on
 * that edge. Each spot is given as two coordinates along the face, 0 to 1.
 */
class PanelEdgeTest {
    @Test
    void middleOfTheFaceIsNoEdge() {
        assertEquals(PanelEdge.MIDDLE, PanelEdge.of(0.5, 0.5));
        assertEquals(PanelEdge.MIDDLE, PanelEdge.of(0.25, 0.75));
    }

    @Test
    void outerFourPixelsAreTheEdge() {
        assertEquals(PanelEdge.FIRST_LOW, PanelEdge.of(0.1, 0.5));
        assertEquals(PanelEdge.FIRST_HIGH, PanelEdge.of(0.9, 0.5));
        assertEquals(PanelEdge.SECOND_LOW, PanelEdge.of(0.5, 0.05));
        assertEquals(PanelEdge.SECOND_HIGH, PanelEdge.of(0.5, 0.8));
    }

    // a click on the block's own boundary goes to the next block, a click inside it adds a panel to this one
    @Test
    void onlyAClickInsideTheBlockAddsToIt() {
        assertTrue(PanelEdge.insideBlock(2 / 16.0));
        assertTrue(PanelEdge.insideBlock(14 / 16.0));
        assertFalse(PanelEdge.insideBlock(0));
        assertFalse(PanelEdge.insideBlock(1));
        assertFalse(PanelEdge.insideBlock(1.0000001));
    }

    @Test
    void inACornerTheCloserEdgeWins() {
        assertEquals(PanelEdge.SECOND_LOW, PanelEdge.of(0.2, 0.05));
        assertEquals(PanelEdge.FIRST_HIGH, PanelEdge.of(0.98, 0.9));
    }
}
