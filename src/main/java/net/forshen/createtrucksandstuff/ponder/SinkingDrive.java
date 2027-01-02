package net.forshen.createtrucksandstuff.ponder;

/**
 * How deep a truck stands that drives east from soft ground onto deeper ground. All sizes are in blocks. Pure Java so it
 * can be unit tested.
 *
 * @param deepX x where the deep ground starts
 * @param wheelbase from the front axle to the rear axle
 */
record SinkingDrive(double deepX, double softDepth, double deepDepth, double wheelbase) {
    /** An axle goes down from half a block before the deep ground to half a block past its start. */
    private static final double HALF_RAMP = 0.5;

    double rearDepth(double rearX) {
        double share = Math.clamp((rearX - deepX + HALF_RAMP) / (2 * HALF_RAMP), 0, 1);

        return softDepth + (deepDepth - softDepth) * share;
    }

    /** In degrees around the rear axle, as Ponder turns it: negative is front down. */
    double tilt(double rearX) {
        double frontDepth = rearDepth(rearX + wheelbase);

        return Math.toDegrees(Math.atan((rearDepth(rearX) - frontDepth) / wheelbase));
    }
}
