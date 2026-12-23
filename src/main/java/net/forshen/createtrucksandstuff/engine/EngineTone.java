package net.forshen.createtrucksandstuff.engine;

/** How the engine of one truck sounds right now. Runs while the truck drives or is steered, and a while after that. */
public final class EngineTone {
    private static final double STANDING_STILL = 0.01;
    private static final int TICKS_UNTIL_OFF = 200;
    private static final float TOP_SPEED_PITCH = 0.35F;
    private static final float IDLE_VOLUME = 0.6F;
    private static final float SILENT = 0.005F;
    // the part of the difference made up each tick: most of it within half a second
    private static final float EASING = 0.15F;

    private int parkedTicks = TICKS_UNTIL_OFF;
    private float revs;
    private float volume;

    public void tick(double blocksPerTick, double topSpeed, boolean steered) {
        double speed = Math.abs(blocksPerTick);
        boolean inUse = steered || speed > STANDING_STILL;

        parkedTicks = inUse ? 0 : Math.min(parkedTicks + 1, TICKS_UNTIL_OFF);

        float targetRevs = (float) Math.min(speed / Math.max(topSpeed, STANDING_STILL), 1);
        boolean running = parkedTicks < TICKS_UNTIL_OFF;
        float targetVolume = running ? IDLE_VOLUME + (1 - IDLE_VOLUME) * targetRevs : 0;

        revs += (targetRevs - revs) * EASING;
        volume += (targetVolume - volume) * EASING;

        if (!running && volume < SILENT) {
            volume = 0;
        }
    }

    public float pitch() {
        return 1 + TOP_SPEED_PITCH * revs;
    }

    /** 0 means the engine is off. */
    public float volume() {
        return volume;
    }
}
