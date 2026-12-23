package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class EngineStartsTest {
    private final UUID truck = UUID.randomUUID();
    private final EngineStarts starts = new EngineStarts();

    @Test
    void startsATruckOnce() {
        starts.report(truck, 100);

        assertFalse(starts.take(UUID.randomUUID(), 100));
        assertTrue(starts.take(truck, 101));
        assertFalse(starts.take(truck, 101));
    }

    /** The truck was not in view, and may be parked again by now. */
    @Test
    void forgetsAnOldStart() {
        starts.report(truck, 100);

        assertFalse(starts.take(truck, 200));
    }
}
