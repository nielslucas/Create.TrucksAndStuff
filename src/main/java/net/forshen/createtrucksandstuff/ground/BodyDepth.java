package net.forshen.createtrucksandstuff.ground;

/**
 * How deep a carriage's body hangs into the mud, in blocks: at its first rotation anchor (the front), at its position
 * anchor and at its second rotation anchor.
 */
public record BodyDepth(double first, double position, double second) {
    public static final BodyDepth NONE = new BodyDepth(0, 0, 0);
    private static final double SMALLEST_DISTANCE = 1e-6;

    /** A trailer on a Truck Saddle: one end hangs on the saddle, the rest stands on its own axle. */
    public static BodyDepth trailer(double saddle, double axle, boolean kingpinAhead) {
        return kingpinAhead ? new BodyDepth(saddle, axle, axle) : new BodyDepth(axle, axle, saddle);
    }

    /** The depth this many blocks ahead of the position anchor (negative is behind), along the body. */
    public double ahead(double blocksAhead, double anchorDistance) {
        if (anchorDistance < SMALLEST_DISTANCE) {
            return position;
        }

        return position + (first - second) / anchorDistance * blocksAhead;
    }
}
