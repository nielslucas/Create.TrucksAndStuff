package net.forshen.createtrucksandstuff.track.mesh;

import java.util.Arrays;
import java.util.Collection;

/**
 * Keeps ruts that lie over each other at different heights, or they would flicker. Each gets the lowest layer that none
 * of the ruts it touches has, so a few layers are enough for any crossroads. Pure logic: no Minecraft types.
 */
public final class RutLayers {
    /** The ruts of a bend on their own, a little lower than those of straight roads. */
    public static final int MAIN = 0;
    /** The first one above all ruts of straight roads, whichever way they run. */
    public static final int FIRST_RAISED = 1;

    /** From the ruts of a bend to the highest ones of straight roads. */
    private static final double STRAIGHT_HEIGHT = 1 / 80.0;
    private static final double LAYER_HEIGHT = 1 / 384.0;
    /** Ruts are a block wide: with their middles this far apart they no longer touch. */
    private static final double TOUCHING = 1.1;
    /** A road this much higher goes over the other one. */
    private static final double APART = 1;

    /** Both ruts of a stretch of road: the points {x, z} of their middles, the height of the road and their layer. */
    public record Ruts(double[][] first, double[][] second, double[] y, int layer) {
        private boolean touches(Ruts other) {
            return touch(first, y, other.first, other.y) || touch(first, y, other.second, other.y)
                || touch(second, y, other.first, other.y) || touch(second, y, other.second, other.y);
        }
    }

    private RutLayers() {
    }

    /** How far a layer lies above {@link #MAIN}. */
    public static double lift(int layer) {
        return layer == MAIN ? 0 : STRAIGHT_HEIGHT + layer * LAYER_HEIGHT;
    }

    /** These ruts on the lowest free layer, but not below the given one. */
    public static Ruts place(double[][] first, double[][] second, double[] y, int lowest, Collection<Ruts> others) {
        Ruts ruts = new Ruts(first, second, y, lowest);
        int[] taken = others.stream()
            .filter(ruts::touches)
            .mapToInt(Ruts::layer)
            .toArray();
        int layer = lowest;

        while (contains(taken, layer)) {
            // nothing else lies between a bend and the straight roads
            layer = Math.max(layer + 1, FIRST_RAISED);
        }

        return new Ruts(first, second, y, layer);
    }

    private static boolean contains(int[] layers, int layer) {
        return Arrays.stream(layers).anyMatch(taken -> taken == layer);
    }

    private static boolean touch(double[][] rail, double[] y, double[][] otherRail, double[] otherY) {
        if (!overlap(rail[0], otherRail[0]) || !overlap(rail[1], otherRail[1])) {
            return false;
        }

        for (int index = 0; index < y.length; index++) {
            for (int other = 0; other < otherY.length; other++) {
                double distance = Math.hypot(rail[0][index] - otherRail[0][other], rail[1][index] - otherRail[1][other]);

                if (distance < TOUCHING && Math.abs(y[index] - otherY[other]) < APART) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean overlap(double[] values, double[] others) {
        return lowest(values) < highest(others) + TOUCHING && lowest(others) < highest(values) + TOUCHING;
    }

    private static double lowest(double[] values) {
        return Arrays.stream(values).min().orElse(Double.MAX_VALUE);
    }

    private static double highest(double[] values) {
        return Arrays.stream(values).max().orElse(-Double.MAX_VALUE);
    }
}
