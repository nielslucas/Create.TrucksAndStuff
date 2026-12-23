package net.forshen.createtrucksandstuff.engine;

import org.jetbrains.annotations.Nullable;

/**
 * Whether the engine of one truck runs. It starts when the truck drives off or someone takes the wheel. It goes off when
 * the driver lets go of the wheel, at a depot that says so, or a while after it came to a stop elsewhere. The server uses
 * it to let a truck wait for its engine, the client for the sound.
 */
public final class EngineSwitch {
    /** From the starter until the engine caught, in the starter sound. */
    public static final int WARM_UP_TICKS = 50;
    static final double STANDING_STILL = 0.01;
    private static final int TICKS_UNTIL_OFF = 200;
    // how long after warming up a truck may take to get moving
    private static final int TICKS_TO_DRIVE_OFF = 20;

    private int parkedTicks = TICKS_UNTIL_OFF;
    private int warmUpTicksLeft;
    private int leavingTicksLeft;
    // someone drove the truck to where it is now, so it does not do what the depot says
    private boolean parkedByDriver;
    private boolean stoodStill;

    /** The depot is the setting of the depot the truck stands at, null anywhere else. */
    public void tick(double blocksPerTick, boolean steered, @Nullable DepotEngineMode depot) {
        boolean standing = Math.abs(blocksPerTick) <= STANDING_STILL;
        boolean wasRunning = isRunning();

        warmUpTicksLeft = Math.max(warmUpTicksLeft - 1, 0);
        leavingTicksLeft = Math.max(leavingTicksLeft - 1, 0);
        rememberDriver(steered, standing);
        parkedTicks = nextParkedTicks(steered, standing, depot);

        if (!wasRunning && isRunning() && standing) {
            warmUpTicksLeft = WARM_UP_TICKS;
        }

        if (steered) {
            warmUpTicksLeft = 0;
        }
    }

    /** For a truck that is about to leave. */
    public void start() {
        if (isRunning()) {
            return;
        }

        parkedTicks = 0;
        warmUpTicksLeft = WARM_UP_TICKS;
        leavingTicksLeft = WARM_UP_TICKS + TICKS_TO_DRIVE_OFF;
    }

    public boolean isRunning() {
        return parkedTicks < TICKS_UNTIL_OFF;
    }

    public boolean mayLeave() {
        return isRunning() && warmUpTicksLeft == 0;
    }

    /** Until the truck stood still and drove off again without a driver. */
    private void rememberDriver(boolean steered, boolean standing) {
        if (steered) {
            parkedByDriver = true;
            stoodStill = false;

            return;
        }

        if (standing) {
            stoodStill = true;

            return;
        }

        if (stoodStill) {
            parkedByDriver = false;
        }
    }

    private int nextParkedTicks(boolean steered, boolean standing, @Nullable DepotEngineMode depot) {
        if (steered || !standing || leavingTicksLeft > 0) {
            return 0;
        }

        if (parkedByDriver || depot == DepotEngineMode.SWITCH_OFF) {
            return TICKS_UNTIL_OFF;
        }

        if (depot == DepotEngineMode.KEEP_RUNNING) {
            return 0;
        }

        return Math.min(parkedTicks + 1, TICKS_UNTIL_OFF);
    }
}
