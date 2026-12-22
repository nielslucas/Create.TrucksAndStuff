package net.forshen.createtrucksandstuff.bogey;

import java.util.Optional;

/**
 * What a truck axle looks like and does: one to four axles, single or twin tyres, with a differential or not, steering
 * or fixed, rigid or independent suspension.
 */
public record AxleAttributes(int axles, boolean twinTyres, boolean driven, boolean steering, boolean independent) {
    public static final int MIN_AXLES = 1;
    public static final int MAX_AXLES = 4;
    /** Axles in a set stand this far apart (in blocks): 6 px between the 26 px tyres. */
    public static final float AXLE_SPACING = 2f;
    /** A fresh axle: one single-tyre axle, not driven, steering, with rigid suspension. */
    public static final AxleAttributes DEFAULT = new AxleAttributes(1, false, false, true, false);

    /** Values read from saved data: an axle count out of range becomes the default count. */
    public static AxleAttributes fromStored(int axles, boolean twinTyres, boolean driven, boolean steering,
        boolean independent) {
        return new AxleAttributes(isValid(axles) ? axles : DEFAULT.axles(), twinTyres, driven, steering, independent);
    }

    /** The attributes a player asks for, or empty when the axle count is out of range: a request is never clamped. */
    public static Optional<AxleAttributes> fromRequest(int axles, boolean twinTyres, boolean driven, boolean steering,
        boolean independent) {
        if (!isValid(axles)) {
            return Optional.empty();
        }

        return Optional.of(new AxleAttributes(axles, twinTyres, driven, steering, independent));
    }

    public static boolean isValid(int axles) {
        return axles >= MIN_AXLES && axles <= MAX_AXLES;
    }

    /** The axle count changed by delta, kept between {@link #MIN_AXLES} and {@link #MAX_AXLES}. */
    public AxleAttributes stepAxles(int delta) {
        return new AxleAttributes(Math.max(MIN_AXLES, Math.min(MAX_AXLES, axles + delta)), twinTyres, driven,
            steering, independent);
    }

    public AxleAttributes withTwinTyres(boolean twinTyres) {
        return new AxleAttributes(axles, twinTyres, driven, steering, independent);
    }

    public AxleAttributes withDriven(boolean driven) {
        return new AxleAttributes(axles, twinTyres, driven, steering, independent);
    }

    public AxleAttributes withSteering(boolean steering) {
        return new AxleAttributes(axles, twinTyres, driven, steering, independent);
    }

    /** Independent: every axle follows the road by itself. Rigid: all axles move as one. */
    public AxleAttributes withIndependent(boolean independent) {
        return new AxleAttributes(axles, twinTyres, driven, steering, independent);
    }

    /** Axles evenly spaced around the bogey centre, in blocks along the direction of travel. */
    public static float[] axleOffsets(int axleCount) {
        float[] axleOffsets = new float[axleCount];

        for (int axleIndex = 0; axleIndex < axleCount; axleIndex++) {
            axleOffsets[axleIndex] = (axleIndex - (axleCount - 1) / 2f) * AXLE_SPACING;
        }

        return axleOffsets;
    }

    public float[] axleOffsets() {
        return axleOffsets(axles);
    }
}
