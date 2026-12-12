package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * With more than one bogey style installed, Create's bogey takes every wrench click for its style cycle and puts
 * the wrench on cooldown, even for a bogey whose style has nothing to cycle to (Create's own rail bogey). Then the
 * wrench never reaches its rotate action, which switches Create's rail bogey between small and large. The truck
 * bogey is left alone: its own block opens the axle screen.
 */
class RailBogeyWrenchTest {
    @Test
    void wrenchOnABogeyWithASingleStyleGroupSkipsTheStyleCycle() {
        assertTrue(RailBogeyWrench.skipsStyleCycle(false, true, true, false, 1));
    }

    @Test
    void wrenchOnATruckBogeyIsLeftAlone() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, true, true, true, 1));
    }

    @Test
    void sneakingWrenchIsLeftAlone() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(true, true, true, false, 1));
    }

    @Test
    void otherItemsAndBlocksAreLeftAlone() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, false, true, false, 1));
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, true, false, false, 1));
    }

    @Test
    void aBogeyWithSeveralStylesKeepsItsStyleCycle() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, true, true, false, 2));
    }
}
