package net.forshen.createtrucksandstuff.waterjet;

/** Where the cutting head is at some share of a cut: it goes down, cuts to and fro, and goes back up. */
public final class HeadStroke {
    private static final float DOWN_FROM = 0.2F;
    private static final float DOWN_UNTIL = 0.8F;
    private static final int SLIDES_PER_CUT = 2;

    private HeadStroke() {
    }

    /** From 0, all the way up, to 1, just above the item. */
    public static float drop(float share) {
        if (isDown(share)) {
            return 1;
        }

        float way = share < DOWN_FROM ? share / DOWN_FROM : (1 - share) / (1 - DOWN_UNTIL);

        // starts and stops gently
        return way * way * (3 - 2 * way);
    }

    /** From -1 to 1, with 0 in the middle. */
    public static float slide(float share) {
        if (!isDown(share)) {
            return 0;
        }

        float way = (share - DOWN_FROM) / (DOWN_UNTIL - DOWN_FROM);

        return (float) Math.sin(way * SLIDES_PER_CUT * 2 * Math.PI);
    }

    /** Whether the head is all the way down: only then the water runs. */
    public static boolean isDown(float share) {
        return share >= DOWN_FROM && share <= DOWN_UNTIL;
    }
}
