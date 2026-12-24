package net.forshen.createtrucksandstuff.engine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** How the engine sounds: silent when parked, idling when steered, higher and louder with speed. */
class EngineToneTest {
    private static final double TOP_SPEED = 1.4;
    private static final double TOLERANCE = 0.01;

    private final EngineTone tone = new EngineTone();

    @Test
    void silentWhenParked() {
        tick(100, 0, TOP_SPEED, false);

        assertEquals(0, tone.volume());
    }

    @Test
    void idlesWhenSteered() {
        tick(100, 0, TOP_SPEED, true);

        assertTrue(tone.volume() > 0);
        assertEquals(1, tone.pitch(), TOLERANCE);
    }

    @Test
    void higherAndLouderAtTopSpeed() {
        tick(100, 0, TOP_SPEED, true);

        float idleVolume = tone.volume();

        tick(100, TOP_SPEED, TOP_SPEED, true);

        assertEquals(1.35, tone.pitch(), TOLERANCE);
        assertTrue(tone.volume() > idleVolume);
    }

    @Test
    void backwardsSoundsTheSame() {
        tick(100, -TOP_SPEED, TOP_SPEED, true);

        assertEquals(1.35, tone.pitch(), TOLERANCE);
    }

    @Test
    void staysInRange() {
        tick(100, 3 * TOP_SPEED, TOP_SPEED, true);

        assertEquals(1.35, tone.pitch(), TOLERANCE);

        tick(100, 0, 0, true);

        assertEquals(1, tone.pitch(), TOLERANCE);
    }

    @Test
    void keepsRunningTenSeconds() {
        tick(100, TOP_SPEED, TOP_SPEED, false);
        tick(199, 0, TOP_SPEED, false);

        assertTrue(tone.volume() > 0);

        tick(100, 0, TOP_SPEED, false);

        assertEquals(0, tone.volume());
    }

    @Test
    void changesSmoothly() {
        tick(100, 0, TOP_SPEED, true);

        float idlePitch = tone.pitch();

        tick(1, TOP_SPEED, TOP_SPEED, true);

        assertTrue(tone.pitch() > idlePitch);
        assertTrue(tone.pitch() - idlePitch < 0.1);
    }

    @Test
    void startsWhenSomeoneTakesTheWheel() {
        tick(100, 0, TOP_SPEED, false);

        assertFalse(tone.startsNow());

        tick(1, 0, TOP_SPEED, true);

        assertTrue(tone.startsNow());

        tick(1, 0, TOP_SPEED, true);

        assertFalse(tone.startsNow());
    }

    @Test
    void loopWaitsForTheStarter() {
        tick(100, 0, TOP_SPEED, false);
        tick(100, 0, TOP_SPEED, true);

        assertTrue(tone.isRunning());
        assertEquals(0, tone.volume());

        tick(60, 0, TOP_SPEED, true);

        assertTrue(tone.volume() > 0.5);
    }

    @Test
    void doesNotStartAgainWhileRunning() {
        tick(100, 0, TOP_SPEED, false);
        tick(200, TOP_SPEED, TOP_SPEED, false);
        tick(150, 0, TOP_SPEED, false);
        tick(1, TOP_SPEED, TOP_SPEED, true);

        assertFalse(tone.startsNow());
        assertTrue(tone.volume() > 0);
    }

    @Test
    void startsAgainAfterItWentOff() {
        tick(100, TOP_SPEED, TOP_SPEED, true);
        tick(300, 0, TOP_SPEED, false);

        assertFalse(tone.isRunning());

        tick(1, 0, TOP_SPEED, true);

        assertTrue(tone.startsNow());
    }

    /** A truck that drives into view has been running for a while, and its first ticks may not show a speed yet. */
    @Test
    void noStarterForATruckThatComesIntoView() {
        tick(3, 0, TOP_SPEED, false);
        tick(1, TOP_SPEED, TOP_SPEED, false);

        assertFalse(tone.startsNow());
        assertTrue(tone.volume() > 0);
    }

    @Test
    void stopsOnceWhenItGoesOff() {
        tick(100, TOP_SPEED, TOP_SPEED, false);
        tick(199, 0, TOP_SPEED, false);

        assertFalse(tone.stopsNow());

        tick(1, 0, TOP_SPEED, false);

        assertTrue(tone.stopsNow());

        tick(1, 0, TOP_SPEED, false);

        assertFalse(tone.stopsNow());
    }

    @Test
    void aParkedTruckThatComesIntoViewDoesNotStop() {
        tick(1, 0, TOP_SPEED, false);

        assertFalse(tone.stopsNow());
    }

    @Test
    void stopsAsSoonAsTheWheelIsReleased() {
        tick(100, 0, TOP_SPEED, true);
        tick(1, 0, TOP_SPEED, false);

        assertTrue(tone.stopsNow());
        assertFalse(tone.isRunning());
    }

    @Test
    void rollsOutBeforeItStops() {
        tick(100, TOP_SPEED, TOP_SPEED, true);
        tick(20, 0.5 * TOP_SPEED, TOP_SPEED, false);

        assertTrue(tone.isRunning());

        tick(1, 0, TOP_SPEED, false);

        assertTrue(tone.stopsNow());
    }

    /** After a driver, a truck on a schedule waits at its depots with a running engine again. */
    @Test
    void onlyTheFirstStopAfterSteeringIsImmediate() {
        tick(100, 0, TOP_SPEED, true);
        tick(1, 0, TOP_SPEED, false);
        tick(100, TOP_SPEED, TOP_SPEED, false);
        tick(100, 0, TOP_SPEED, false);

        assertTrue(tone.isRunning());
    }

    @Test
    void goesOffAtOnceAtADepotThatSwitchesOff() {
        tick(100, TOP_SPEED, TOP_SPEED, false);
        tickAtDepot(1, false, DepotEngineMode.SWITCH_OFF);

        assertTrue(tone.stopsNow());
    }

    @Test
    void keepsRunningAtADepotThatKeepsItOn() {
        tick(100, TOP_SPEED, TOP_SPEED, false);
        tickAtDepot(1000, false, DepotEngineMode.KEEP_RUNNING);

        assertTrue(tone.isRunning());
    }

    @Test
    void aDepotDoesNotSwitchOffUnderADriver() {
        tickAtDepot(100, true, DepotEngineMode.SWITCH_OFF);

        assertTrue(tone.isRunning());
    }

    @Test
    void releasingTheWheelBeatsADepotThatKeepsItOn() {
        tickAtDepot(100, true, DepotEngineMode.KEEP_RUNNING);
        tickAtDepot(1, false, DepotEngineMode.KEEP_RUNNING);

        assertTrue(tone.stopsNow());

        tickAtDepot(100, false, DepotEngineMode.KEEP_RUNNING);

        assertFalse(tone.isRunning());
    }

    @Test
    void soundsTheStarterBeforeATruckLeavesItsDepot() {
        tickAtDepot(1, false, DepotEngineMode.SWITCH_OFF);
        tone.start();
        tickAtDepot(1, false, DepotEngineMode.SWITCH_OFF);

        assertTrue(tone.startsNow());

        tickAtDepot(EngineSwitch.WARM_UP_TICKS, false, DepotEngineMode.SWITCH_OFF);

        assertTrue(tone.isRunning());
        assertFalse(tone.startsNow());
    }

    private void tick(int ticks, double speed, double topSpeed, boolean steered) {
        for (int tick = 0; tick < ticks; tick++) {
            tone.tick(speed, topSpeed, steered, null);
        }
    }

    private void tickAtDepot(int ticks, boolean steered, DepotEngineMode depot) {
        for (int tick = 0; tick < ticks; tick++) {
            tone.tick(0, TOP_SPEED, steered, depot);
        }
    }
}
