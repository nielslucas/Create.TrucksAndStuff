package net.forshen.createtrucksandstuff.engine;

/**
 * How the engine of one truck sounds right now. It starts when the truck drives off or someone takes the wheel. It
 * goes off when the driver lets go of the wheel, or a while after a truck on a schedule came to a stop.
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
    private boolean wasSteered;
    private boolean wheelReleased;
    private boolean stopsNow;
    private float revs;
    private float volume;

    public void tick(double blocksPerTick, double topSpeed, boolean steered) {
        double speed = Math.abs(blocksPerTick);
        boolean inUse = steered || speed > STANDING_STILL;
        boolean wasRunning = isRunning();

        ticksInView = Math.min(ticksInView + 1, TICKS_IN_VIEW + 1);
        wheelReleased = !steered && (wasSteered || wheelReleased);
        wasSteered = steered;
        parkedTicks = inUse ? 0 : Math.min(parkedTicks + 1, TICKS_UNTIL_OFF);
        starterTicksLeft = Math.max(starterTicksLeft - 1, 0);

        // a truck that still rolls goes off once it stands still
        if (wheelReleased && !inUse) {
            parkedTicks = TICKS_UNTIL_OFF;
            wheelReleased = false;
        }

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
