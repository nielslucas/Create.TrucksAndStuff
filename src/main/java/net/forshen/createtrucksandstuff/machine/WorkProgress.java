package net.forshen.createtrucksandstuff.machine;

/** How far the running job is. The job is dropped when the machine stands still or its item is gone. */
public final class WorkProgress {
    // a belt or Depot offers the item every tick, but may tick before or after the machine
    private static final int TICKS_WITHOUT_ITEM = 3;
    private static final float TOP_SPEED = 512;
    private static final int TICKS_AT_TOP_SPEED = 60;

    private Object item;
    private int duration;
    private int progress;
    private int ticksSinceVisit;

    /** The same speed as Create's Mechanical Press: how much further a job gets in one game tick. */
    public static int ticksPerTick(float speed) {
        if (speed == 0) {
            return 0;
        }

        float share = Math.min(Math.abs(speed) / TOP_SPEED, 1);

        return (int) (1 + share * (TICKS_AT_TOP_SPEED - 1));
    }

    public void start(Object item, int duration) {
        resume(item, duration, 0);
    }

    /** Starts a job that is already this far. */
    public void resume(Object item, int duration, int progress) {
        this.item = item;
        this.duration = duration;
        this.progress = progress;
        ticksSinceVisit = 0;
    }

    public void stop() {
        item = null;
    }

    public boolean isRunning() {
        return item != null;
    }

    /** Whether the running job is of this very item, not of one that only looks the same. */
    public boolean isFor(Object item) {
        return isRunning() && this.item == item;
    }

    /** The item of the running job is still there. */
    public void visited() {
        ticksSinceVisit = 0;
    }

    public void tick(float speed) {
        if (!isRunning()) {
            return;
        }

        ticksSinceVisit++;

        if (speed == 0 || ticksSinceVisit >= TICKS_WITHOUT_ITEM) {
            stop();

            return;
        }

        progress = Math.min(progress + ticksPerTick(speed), duration);
    }

    public boolean isDone() {
        return isRunning() && progress >= duration;
    }

    public int duration() {
        return duration;
    }

    public int progress() {
        return progress;
    }

    /** How far the job is after this much more progress: from 0 at the start to 1 when done. */
    public float share(float moreProgress) {
        return isRunning() && duration > 0 ? Math.min((progress + moreProgress) / duration, 1) : 0;
    }
}
