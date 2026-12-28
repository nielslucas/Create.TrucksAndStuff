package net.forshen.createtrucksandstuff.machine;

/** How far the running job is. The job is dropped when the machine stands still. */
public final class WorkProgress {
    private static final float TOP_SPEED = 512;
    private static final int TICKS_AT_TOP_SPEED = 60;

    private boolean isRunning;
    private int duration;
    private int progress;

    /** The same speed as Create's Mechanical Press: how much further a job gets in one game tick. */
    public static int ticksPerTick(float speed) {
        if (speed == 0) {
            return 0;
        }

        float share = Math.min(Math.abs(speed) / TOP_SPEED, 1);

        return (int) (1 + share * (TICKS_AT_TOP_SPEED - 1));
    }

    public void start(int duration) {
        resume(duration, 0);
    }

    /** Starts a job that is already this far. */
    public void resume(int duration, int progress) {
        this.duration = duration;
        this.progress = progress;
        isRunning = true;
    }

    public void stop() {
        isRunning = false;
    }

    public boolean isRunning() {
        return isRunning;
    }

    public void tick(float speed) {
        if (speed == 0) {
            stop();
        }

        if (isRunning) {
            progress = Math.min(progress + ticksPerTick(speed), duration);
        }
    }

    public boolean isDone() {
        return isRunning && progress >= duration;
    }

    public int duration() {
        return duration;
    }

    public int progress() {
        return progress;
    }

    /** How far the job is after this much more progress: from 0 at the start to 1 when done. */
    public float share(float moreProgress) {
        return isRunning && duration > 0 ? Math.min((progress + moreProgress) / duration, 1) : 0;
    }
}
