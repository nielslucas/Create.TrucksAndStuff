package net.forshen.createtrucksandstuff.engine;

import org.jetbrains.annotations.Nullable;

/** How the engine of one truck sounds right now. */
public final class EngineTone {
    // the starter sound fades out from here on, so the loop fades in
    private static final int STARTER_TICKS = 108;
    // a truck in use this soon after it came into view was running already
    private static final int TICKS_IN_VIEW = 20;
    private static final float TOP_SPEED_PITCH = 0.35F;
    private static final float IDLE_VOLUME = 0.6F;
    private static final float SILENT = 0.005F;
    // the part of the difference made up each tick: most of it within half a second
    private static final float EASING = 0.15F;

    private final EngineSwitch engine = new EngineSwitch();
    private int ticksInView;
    private int starterTicksLeft;
    private boolean wasRunning;
    private boolean startedToLeave;
    private boolean stopsNow;
    private float revs;
    private float volume;

    /** The depot is the setting of the depot the truck stands at, null anywhere else. */
    public void tick(double blocksPerTick, double topSpeed, boolean steered, @Nullable DepotEngineMode depot) {
        double speed = Math.abs(blocksPerTick);

        ticksInView = Math.min(ticksInView + 1, TICKS_IN_VIEW + 1);
        engine.tick(blocksPerTick, steered, depot);
        starterTicksLeft = Math.max(starterTicksLeft - 1, 0);

        if (!wasRunning && isRunning() && (startedToLeave || ticksInView > TICKS_IN_VIEW)) {
            starterTicksLeft = STARTER_TICKS;
        }

        stopsNow = wasRunning && !isRunning();
        wasRunning = isRunning();
        startedToLeave = false;

        boolean loopRuns = isRunning() && starterTicksLeft == 0;
        float targetRevs = (float) Math.min(speed / Math.max(topSpeed, EngineSwitch.STANDING_STILL), 1);
        float targetVolume = loopRuns ? IDLE_VOLUME + (1 - IDLE_VOLUME) * targetRevs : 0;

        revs += (targetRevs - revs) * EASING;
        volume += (targetVolume - volume) * EASING;

        if (!loopRuns && volume < SILENT) {
            volume = 0;
        }
    }

    /** The server starts the engine of a truck that is about to leave. */
    public void start() {
        engine.start();
        startedToLeave = true;
    }

    public boolean isRunning() {
        return engine.isRunning();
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
