package net.forshen.createtrucksandstuff.bogey;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * With more than one bogey style installed, Create's bogey takes every wrench click for its style cycle and puts
 * the wrench on cooldown, even for a bogey whose style has nothing to cycle to (Create's own rail bogey). Then the
 * wrench never reaches its rotate action, which switches Create's rail bogey between small and large.
 */
class RailBogeyWrenchTest {
    @Test
    void wrenchOnABogeyWithASingleStyleGroupSkipsTheStyleCycle() {
        assertTrue(RailBogeyWrench.skipsStyleCycle(false, true, true, 1));
    }

    @Test
    void wrenchOnATruckBogeyKeepsTheStyleCycle() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, true, true, 2));
    }

    @Test
    void sneakingWrenchIsLeftAlone() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(true, true, true, 1));
    }

    @Test
    void otherItemsAndBlocksAreLeftAlone() {
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, false, true, 1));
        assertFalse(RailBogeyWrench.skipsStyleCycle(false, true, false, 1));
    }
}
