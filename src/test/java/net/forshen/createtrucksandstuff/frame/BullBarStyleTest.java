package net.forshen.createtrucksandstuff.frame;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * A bull bar is tall or low, with or without the thick bumper bar under it. The wrench goes through the four styles in a
 * fixed order and starts again.
 */
class BullBarStyleTest {
    @Test
    void theWrenchGoesThroughAllFourStylesAndRoundAgain() {
        assertEquals(BullBarStyle.STANDARD_BUMPER, BullBarStyle.STANDARD.next());
        assertEquals(BullBarStyle.LOW, BullBarStyle.STANDARD_BUMPER.next());
        assertEquals(BullBarStyle.LOW_BUMPER, BullBarStyle.LOW.next());
        assertEquals(BullBarStyle.STANDARD, BullBarStyle.LOW_BUMPER.next());
    }

    @Test
    void stylesAreTallOrLowWithOrWithoutBumper() {
        assertEquals(new BullBarStyle(false, false), BullBarStyle.STANDARD);
        assertEquals(new BullBarStyle(false, true), BullBarStyle.STANDARD_BUMPER);
        assertEquals(new BullBarStyle(true, false), BullBarStyle.LOW);
        assertEquals(new BullBarStyle(true, true), BullBarStyle.LOW_BUMPER);
    }
}
