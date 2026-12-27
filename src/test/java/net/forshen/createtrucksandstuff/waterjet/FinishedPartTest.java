package net.forshen.createtrucksandstuff.waterjet;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FinishedPartTest {
    private final FinishedPart finished = new FinishedPart();
    private final Object part = new Object();
    private final Object otherPart = new Object();

    @Test
    void knowsThePartAsLongAsItIsOffered() {
        finished.remember(part);

        for (int tick = 0; tick < 10; tick++) {
            finished.tick();

            assertTrue(finished.isIt(part, false));
        }
    }

    @Test
    void anotherItemThatLooksTheSameIsNotIt() {
        finished.remember(part);

        assertFalse(finished.isIt(otherPart, true));
        assertFalse(finished.isIt(part, true));
    }

    @Test
    void forgetsAPartThatWasTakenOff() {
        finished.remember(part);
        finished.tick();
        finished.tick();

        assertTrue(finished.isKnown());

        finished.tick();

        assertFalse(finished.isKnown());
        assertFalse(finished.isIt(part, true));
    }

    @Test
    void afterLoadingTheFirstItemThatLooksTheSameIsIt() {
        finished.awaitAfterLoading();

        // the machine may tick a few times before the Depot offers its item
        for (int tick = 0; tick < 10; tick++) {
            finished.tick();
        }

        assertTrue(finished.isIt(part, true));
        assertTrue(finished.isIt(part, false));
        assertFalse(finished.isIt(otherPart, true));
    }

    @Test
    void afterLoadingAnotherItemMakesItForget() {
        finished.awaitAfterLoading();

        assertFalse(finished.isIt(otherPart, false));
        assertFalse(finished.isIt(part, true));
    }
}
