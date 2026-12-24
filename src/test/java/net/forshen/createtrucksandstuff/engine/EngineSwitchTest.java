package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class EngineSwitchTest {
    private final EngineSwitch engine = new EngineSwitch();

    @Test
    void aColdTruckLeavesOnceItsEngineCaught() {
        stand(10, DepotEngineMode.SWITCH_OFF);
        engine.start();
        stand(EngineSwitch.WARM_UP_TICKS - 1, DepotEngineMode.SWITCH_OFF);

        assertFalse(engine.mayLeave());

        stand(1, DepotEngineMode.SWITCH_OFF);

        assertTrue(engine.mayLeave());
    }

    @Test
    void aRunningTruckLeavesAtOnce() {
        engine.tick(0.5, false, null);
        stand(1000, DepotEngineMode.KEEP_RUNNING);

        assertTrue(engine.mayLeave());
    }

    @Test
    void waitsForAnEngineTheDepotJustStarted() {
        stand(1, DepotEngineMode.KEEP_RUNNING);

        assertFalse(engine.mayLeave());
    }

    @Test
    void neverHoldsADriverBack() {
        engine.tick(0, true, DepotEngineMode.SWITCH_OFF);

        assertTrue(engine.mayLeave());
    }

    @Test
    void goesOffAgainWhenTheTruckDoesNotLeave() {
        engine.start();
        stand(200, DepotEngineMode.SWITCH_OFF);

        assertFalse(engine.isRunning());
    }

    private void stand(int ticks, DepotEngineMode depot) {
        for (int tick = 0; tick < ticks; tick++) {
            engine.tick(0, false, depot);
        }
    }
}
