package net.forshen.createtrucksandstuff.frame;

/**
 * How a bull bar looks: the tall tube frame or a low one over only the lower half, each with or without the thick bumper
 * bar along its bottom.
 */
public record BullBarStyle(boolean low, boolean bumper) {
    public static final BullBarStyle STANDARD = new BullBarStyle(false, false);
    public static final BullBarStyle STANDARD_BUMPER = new BullBarStyle(false, true);
    public static final BullBarStyle LOW = new BullBarStyle(true, false);
    public static final BullBarStyle LOW_BUMPER = new BullBarStyle(true, true);

    /** The style the wrench switches to: standard, standard with bumper, low, low with bumper, and round again. */
    public BullBarStyle next() {
        if (!bumper) {
            return new BullBarStyle(low, true);
        }

        return new BullBarStyle(!low, false);
    }
}
