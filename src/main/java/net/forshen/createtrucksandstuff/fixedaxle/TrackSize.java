package net.forshen.createtrucksandstuff.fixedaxle;

/**
 * The track size of a fixed axle, in blocks: how long a truck on two axles would be that cuts corners just as far. Axles
 * of the same size run over the same ruts. Pure Java so it can be unit tested.
 */
public final class TrackSize {
    private static final double SIZES_PER_BLOCK = 2;

    private TrackSize() {
    }

    public static double rounded(double size) {
        return Math.round(size * SIZES_PER_BLOCK) / SIZES_PER_BLOCK;
    }

    /**
     * The size of a trailer. Its saddle sits on the truck's body, so it does not cut corners as far as the truck's own
     * fixed axle.
     *
     * @param tractorSize the size of the truck's fixed axle; 0 without one
     */
    public static double trailer(double tractorSize, double saddleToFixedAxle, double saddleToTrailerAxle) {
        double saddle = Math.max(0, tractorSize * tractorSize - saddleToFixedAxle * saddleToFixedAxle);

        return Math.sqrt(saddle + saddleToTrailerAxle * saddleToTrailerAxle);
    }
}
