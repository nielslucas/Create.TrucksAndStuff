package net.forshen.createtrucksandstuff.engine;

import org.jetbrains.annotations.Nullable;

/**
 * How the engine of one truck sounds right now. It starts when the truck drives off or someone takes the wheel. It
 * goes off when the driver lets go of the wheel, at a depot that says so, or a while after it came to a stop elsewhere.
 */
public final class EngineTone {
    private static final double STANDING_STILL = 0.01;
    private static final int TICKS_UNTIL_OFF = 200;
    // the starter sound fades out from here on, so the loop fades in
    private static final int STARTER_TICKS = 108;
    // a truck in use this soon after it came into view was running already
    private static final int TICKS_IN_VIEW = 20;
    private static final float TOP_SPEED_PITCH = 0.35F;
    private static final float IDLE_VOLUME = 0.6F;
    private static final float SILENT = 0.005F;
    // the part of the difference made up each tick: most of it within half a second
    private static final float EASING = 0.15F;

    private int ticksInView;
    private int parkedTicks = TICKS_UNTIL_OFF;
    private int starterTicksLeft;
    // someone drove the truck to where it is now, so it does not do what the depot says
    private boolean parkedByDriver;
    private boolean stoodStill;
    private boolean stopsNow;
    private float revs;
    private float volume;

    /** The depot is the setting of the depot the truck stands at, null anywhere else. */
    public void tick(double blocksPerTick, double topSpeed, boolean steered, @Nullable DepotEngineMode depot) {
        double speed = Math.abs(blocksPerTick);
        boolean standing = speed <= STANDING_STILL;
        boolean wasRunning = isRunning();

        ticksInView = Math.min(ticksInView + 1, TICKS_IN_VIEW + 1);
        rememberDriver(steered, standing);
        parkedTicks = nextParkedTicks(steered, standing, depot);
        starterTicksLeft = Math.max(starterTicksLeft - 1, 0);

        if (!wasRunning && isRunning() && ticksInView > TICKS_IN_VIEW) {
            starterTicksLeft = STARTER_TICKS;
        }

        stopsNow = wasRunning && !isRunning();

        boolean loopRuns = isRunning() && starterTicksLeft == 0;
        float targetRevs = (float) Math.min(speed / Math.max(topSpeed, STANDING_STILL), 1);
        float targetVolume = loopRuns ? IDLE_VOLUME + (1 - IDLE_VOLUME) * targetRevs : 0;

        revs += (targetRevs - revs) * EASING;
        volume += (targetVolume - volume) * EASING;

        if (!loopRuns && volume < SILENT) {
            volume = 0;
        }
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
        if (steered || !standing) {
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

    public boolean isRunning() {
        return parkedTicks < TICKS_UNTIL_OFF;
    }

    /** Only in the tick in which the engine starts. */
    public boolean startsNow() {
        return starterTicksLeft == STARTER_TICKS;
    }

    /** Only in the tick in which the engine goes off. */
    public boolean stopsNow() {
        return stopsNow;
    }

    public float pitch() {
        return 1 + TOP_SPEED_PITCH * revs;
    }

    /** Of the engine loop: 0 while the engine is off or still starting. */
    public float volume() {
        return volume;
    }
}
