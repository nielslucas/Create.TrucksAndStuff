package net.forshen.createtrucksandstuff.exhaust;

/** How much smoke the top of an exhaust pipe puffs on a moving contraption. */
public final class ExhaustSmoke {
    /**
     * Slower than this, in blocks per tick, the contraption counts as standing. Our own choice: slow enough that a
     * crawling truck still smokes.
     */
    public static final double STOPPED_SPEED = 1 / 64d;
    private static final double CRAWLING_CHANCE = 0.2;

    private ExhaustSmoke() {
    }

    /**
     * The chance of a puff in one tick: none while standing, a little while crawling, rising with the speed to a puff
     * every tick at full speed.
     */
    public static float puffChance(double speed, double fullSpeed) {
        if (speed < STOPPED_SPEED) {
            return 0f;
        }

        return (float) (CRAWLING_CHANCE + (1 - CRAWLING_CHANCE) * Math.min(1, speed / fullSpeed));
    }
}
