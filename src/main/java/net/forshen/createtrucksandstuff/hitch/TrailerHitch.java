package net.forshen.createtrucksandstuff.hitch;

/**
 * Pure maths of a trailer on a Truck Saddle: where the saddle is along the tractor, and which way the trailer then
 * points. Points are arrays of x, y, z.
 */
public final class TrailerHitch {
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

    /** Blocks ahead of the carriage's leading bogey (negative is behind) of a local coordinate along the axis. */
    public static double ahead(int localCoordAlongAxis, int assemblyAxisStep) {
        return localCoordAlongAxis * assemblyAxisStep;
    }

    /**
     * The trailer's first and second rotation anchor: the first is its front, so the saddle comes first when the
     * kingpin is ahead of the axle.
     */
    public static double[][] trailerAnchors(double[] saddle, double[] axle, boolean kingpinAhead) {
        return kingpinAhead ? new double[][] {saddle, axle} : new double[][] {axle, saddle};
    }
}
