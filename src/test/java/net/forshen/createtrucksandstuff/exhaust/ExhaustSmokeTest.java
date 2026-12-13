package net.forshen.createtrucksandstuff.exhaust;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/** An exhaust pipe on a moving truck puffs smoke: none while it stands, more the faster it drives. Full speed 1. */
class ExhaustSmokeTest {
    @Test
    void aStandingTruckGivesNoSmoke() {
        assertEquals(0f, ExhaustSmoke.puffChance(0, 1));
    }

    @Test
    void barelyMovingGivesNoSmoke() {
        assertEquals(0f, ExhaustSmoke.puffChance(1 / 128d, 1));
    }

    @Test
    void crawlingGivesALittle() {
        assertEquals(0.2f, ExhaustSmoke.puffChance(ExhaustSmoke.STOPPED_SPEED, 1), 0.02f);
    }

    @Test
    void halfSpeedGivesMore() {
        assertEquals(0.6f, ExhaustSmoke.puffChance(0.5, 1), 0.01f);
    }

    @Test
    void fullSpeedPuffsEveryTick() {
        assertEquals(1f, ExhaustSmoke.puffChance(1, 1), 0.001f);
    }

    @Test
    void fasterThanFullStaysAtOne() {
        assertEquals(1f, ExhaustSmoke.puffChance(3, 1), 0.001f);
    }
}
