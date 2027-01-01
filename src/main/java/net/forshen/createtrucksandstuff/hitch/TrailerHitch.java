package net.forshen.createtrucksandstuff.hitch;

/**
 * Pure maths of a trailer on a Truck Saddle: where the saddle is along the tractor, and which way the trailer then
 * points. Points are arrays of x, y, z.
 */
public final class TrailerHitch {
    /** Blocks a kingpin may be off its saddle along the train and still couple. */
    private static final double ALONG_TRAIN_TOLERANCE = 1;
    /** The kingpin stands right on top of the saddle; its pin pokes down into the half-block saddle's slot. */
    public static final int KINGPIN_HEIGHT_ABOVE_SADDLE = 1;

    /**
     * A Truck Saddle or Truck Kingpin in its carriage: blocks ahead of the leading bogey, its local coordinate across
     * the track and its local height.
     */
    public record HitchBlock(double ahead, int sideways, int y) {
    }

    private TrailerHitch() {
    }

    /**
     * The saddle point: {@code saddleAhead} blocks ahead of the tractor's position anchor (negative is behind), along
     * the tractor's heading from its second rotation anchor to its first.
     */
    public static double[] saddlePoint(double[] tractorPositionAnchor, double[] tractorFirstAnchor,
        double[] tractorSecondAnchor, double saddleAhead) {
        double headingX = tractorFirstAnchor[0] - tractorSecondAnchor[0];
        double headingY = tractorFirstAnchor[1] - tractorSecondAnchor[1];
        double headingZ = tractorFirstAnchor[2] - tractorSecondAnchor[2];
        double length = Math.sqrt(headingX * headingX + headingY * headingY + headingZ * headingZ);

        if (length < 1e-6) {
            return tractorPositionAnchor.clone();
        }

        double scale = saddleAhead / length;

        return new double[] {
            tractorPositionAnchor[0] + headingX * scale,
            tractorPositionAnchor[1] + headingY * scale,
            tractorPositionAnchor[2] + headingZ * scale
        };
    }

    /**
     * Blocks ahead of the carriage's leading bogey (negative is behind) of a local coordinate along the axis. Create
     * builds a train's carriages along the assembly direction from the station, so a carriage's front faces against
     * it (as in Create's own {@code CarriageContraption.withinVisible}).
     */
    public static double ahead(int localCoordAlongAxis, int assemblyAxisStep) {
        return localCoordAlongAxis * -assemblyAxisStep;
    }

    /** The tractor's index in the train minus the trailer's: the carriage in front when the kingpin is ahead. */
    public static int tractorOffset(boolean kingpinAhead) {
        return kingpinAhead ? -1 : 1;
    }

    /**
     * Whether the kingpin sits over the saddle, as they stood at assembly: the same sideways local coordinate,
     * {@link #KINGPIN_HEIGHT_ABOVE_SADDLE} blocks higher, and the same spot along the train within
     * {@link #ALONG_TRAIN_TOLERANCE}.
     * {@code gap}: blocks from the front carriage's leading bogey to the back carriage's, which is the front carriage's
     * bogey spacing plus the train's carriage spacing after it. With the kingpin ahead the trailer is the back carriage.
     */
    public static boolean linesUp(HitchBlock kingpin, HitchBlock saddle, boolean kingpinAhead, int gap) {
        if (kingpin.sideways() != saddle.sideways() || kingpin.y() != saddle.y() + KINGPIN_HEIGHT_ABOVE_SADDLE) {
            return false;
        }

        double frontAhead = kingpinAhead ? saddle.ahead() : kingpin.ahead();
        double backAhead = kingpinAhead ? kingpin.ahead() : saddle.ahead();

        // a block in the back carriage is gap blocks further along the assembly direction than the same local spot
        // in the front carriage, and ahead counts against the assembly direction
        return Math.abs(gap + frontAhead - backAhead) <= ALONG_TRAIN_TOLERANCE;
    }

    /**
     * The trailer's axle at its own distance behind (or ahead of) the saddle, seen from above, in the direction of the
     * place it is pulled towards. It keeps the height of that place.
     */
    public static double[] pulledAxle(double[] saddle, double[] towards, double distance) {
        double offsetX = towards[0] - saddle[0];
        double offsetZ = towards[2] - saddle[2];
        double length = Math.hypot(offsetX, offsetZ);

        if (length < 1e-6) {
            return towards.clone();
        }

        double scale = distance / length;

        return new double[] {saddle[0] + offsetX * scale, towards[1], saddle[2] + offsetZ * scale};
    }

    /**
     * The trailer's first and second rotation anchor: the first is its front, so the saddle comes first when the
     * kingpin is ahead of the axle.
     */
    public static double[][] trailerAnchors(double[] saddle, double[] axle, boolean kingpinAhead) {
        return kingpinAhead ? new double[][] {saddle, axle} : new double[][] {axle, saddle};
    }
}
