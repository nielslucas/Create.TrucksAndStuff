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

    /**
     * Blocks ahead of the carriage's leading bogey (negative is behind) of a local coordinate along the axis. Create
     * builds a train's carriages along the assembly direction from the station, so a carriage's front faces against
     * it (as in Create's own {@code CarriageContraption.withinVisible}).
     */
    public static double ahead(int localCoordAlongAxis, int assemblyAxisStep) {
        return localCoordAlongAxis * -assemblyAxisStep;
    }

    /** The kingpin farthest from the bogey, as blocks ahead of it; the array is not empty. */
    public static double farthestKingpin(double[] kingpinsAhead) {
        double farthest = 0;

        for (double ahead : kingpinsAhead) {
            farthest = Math.abs(ahead) > Math.abs(farthest) ? ahead : farthest;
        }

        return farthest;
    }

    /** The tractor's index in the train minus the trailer's: the carriage in front when the kingpin is ahead. */
    public static int tractorOffset(boolean kingpinAhead) {
        return kingpinAhead ? -1 : 1;
    }

    /**
     * The saddle nearest the trailer, as blocks ahead of the tractor's leading bogey; the array is not empty. A
     * trailer with its kingpin ahead is behind the tractor, so that is the rearmost saddle, else the foremost.
     */
    public static double nearestSaddle(double[] saddlesAhead, boolean kingpinAhead) {
        double nearest = kingpinAhead ? Double.MAX_VALUE : -Double.MAX_VALUE;

        for (double ahead : saddlesAhead) {
            nearest = kingpinAhead ? Math.min(nearest, ahead) : Math.max(nearest, ahead);
        }

        return nearest;
    }

    /**
     * The trailer's first and second rotation anchor: the first is its front, so the saddle comes first when the
     * kingpin is ahead of the axle.
     */
    public static double[][] trailerAnchors(double[] saddle, double[] axle, boolean kingpinAhead) {
        return kingpinAhead ? new double[][] {saddle, axle} : new double[][] {axle, saddle};
    }
}
