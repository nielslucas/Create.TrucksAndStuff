package net.forshen.createtrucksandstuff.waterjet;

/**
 * The part the Waterjet has just cut and that still lies on the Depot. The Depot offers it again every tick, and without
 * this the machine would cut it further and further.
 */
public final class FinishedPart {
    private static final int TICKS_WITHOUT_OFFER = 3;

    private Object part;
    private boolean awaitsLoadedPart;
    private int ticksSinceOffer;

    public void remember(Object part) {
        this.part = part;
        awaitsLoadedPart = false;
        ticksSinceOffer = 0;
    }

    /** After loading a world the part is a new object: the first item offered is it, if it looks the same. */
    public void awaitAfterLoading() {
        part = null;
        awaitsLoadedPart = true;
    }

    public void forget() {
        part = null;
        awaitsLoadedPart = false;
    }

    public boolean isKnown() {
        return part != null || awaitsLoadedPart;
    }

    /** Whether the offered item is the finished part. Another item means that the part is gone. */
    public boolean isIt(Object offered, boolean looksTheSame) {
        if (awaitsLoadedPart && looksTheSame) {
            remember(offered);
        }

        if (part != offered) {
            forget();

            return false;
        }

        ticksSinceOffer = 0;

        return true;
    }

    public void tick() {
        if (part == null) {
            return;
        }

        ticksSinceOffer++;

        if (ticksSinceOffer >= TICKS_WITHOUT_OFFER) {
            forget();
        }
    }
}
