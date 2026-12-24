package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.UUID;
import org.junit.jupiter.api.Test;

class DepotStopsTest {
    private final UUID truck = UUID.randomUUID();
    private final DepotStops stops = new DepotStops();

    @Test
    void knowsTheSettingOfTheDepotATruckStandsAt() {
        stops.report(truck, DepotEngineMode.SWITCH_OFF, 100);

        assertEquals(DepotEngineMode.SWITCH_OFF, stops.modeFor(truck, 101));
        assertNull(stops.modeFor(UUID.randomUUID(), 101));
    }

    @Test
    void forgetsATruckThatLeft() {
        stops.report(truck, DepotEngineMode.SWITCH_OFF, 100);

        assertNull(stops.modeFor(truck, 110));
    }

    /** Another world can have an earlier time. */
    @Test
    void forgetsAStopFromAnotherWorld() {
        stops.report(truck, DepotEngineMode.SWITCH_OFF, 100);

        assertNull(stops.modeFor(truck, 5));
    }
}
