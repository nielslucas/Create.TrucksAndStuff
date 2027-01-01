package net.forshen.createtrucksandstuff.ground;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;

/**
 * How deep the wheels are in the mud at a point of the road, worked out from that point alone, so server and client
 * agree. Pure logic: no Minecraft types.
 */
public final class MudDepth {
    private static final double SMALLEST_LENGTH = 1e-6;
    /** Mud counts fully up to one step of a slope above or below the road, and not at all from this much further. */
    private static final double STEP = 0.5;
    private static final double FADE = 0.25;

    /** How deep a truck sinks into the mud whose top is at a height in half blocks; 0 when there is none. */
    @FunctionalInterface
    public interface Ground {
        double sinkDepth(int blockX, int halfY, int blockZ);
    }

    private MudDepth() {
    }

    /**
     * The depth in blocks for a wheel on each rut; the shallower rut holds the truck up. A slope goes up in steps
     * of half a block, so close to a step the mud can lie half a block above or below the road.
     *
     * @param roadY the height of the road surface
     */
    public static double at(double x, double roadY, double z, double headingX, double headingZ, Ground ground) {
        double length = Math.hypot(headingX, headingZ);

        if (length < SMALLEST_LENGTH) {
            return 0;
        }

        double forwardX = headingX / length;
        double forwardZ = headingZ / length;
        double sideX = forwardZ * RoadSlopes.RAIL_OFFSET;
        double sideZ = -forwardX * RoadSlopes.RAIL_OFFSET;
        double firstRut = meanDepth(x + sideX, roadY, z + sideZ, forwardX, forwardZ, ground);
        double secondRut = meanDepth(x - sideX, roadY, z - sideZ, forwardX, forwardZ, ground);

        return Math.min(firstRut, secondRut);
    }

    /** The mean over one block of road around the point: the ramp into and out of the mud. */
    private static double meanDepth(double x, double roadY, double z, double forwardX, double forwardZ,
        Ground ground) {
        List<Double> cuts = new ArrayList<>(List.of(-0.5, 0.5));
        double mean = 0;

        addGridCrossings(cuts, x, forwardX);
        addGridCrossings(cuts, z, forwardZ);
        Collections.sort(cuts);

        for (int index = 0; index + 1 < cuts.size(); index++) {
            double start = cuts.get(index);
            double end = cuts.get(index + 1);
            double middle = (start + end) / 2;
            int blockX = (int) Math.floor(x + forwardX * middle);
            int blockZ = (int) Math.floor(z + forwardZ * middle);

            mean += (end - start) * columnDepth(blockX, roadY, blockZ, ground);
        }

        return mean;
    }

    /** How deep one block column is for a road at this height. */
    private static double columnDepth(int blockX, double roadY, int blockZ, Ground ground) {
        double reach = STEP + FADE;
        double deepest = 0;

        for (int halfY = (int) Math.ceil((roadY - reach) * 2); halfY <= (roadY + reach) * 2; halfY++) {
            double counts = Math.min(1, (reach - Math.abs(roadY - halfY / 2.0)) / FADE);

            deepest = Math.max(deepest, counts * ground.sinkDepth(blockX, halfY, blockZ));
        }

        return deepest;
    }

    /** The distances along the line, from half a block behind to half a block ahead, where it enters another block. */
    private static void addGridCrossings(List<Double> cuts, double middle, double forward) {
        if (Math.abs(forward) < SMALLEST_LENGTH) {
            return;
        }

        double reach = Math.abs(forward) / 2;

        for (double line = Math.ceil(middle - reach); line <= middle + reach; line++) {
            cuts.add(Math.clamp((line - middle) / forward, -0.5, 0.5));
        }
    }
}
