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

    /** How deep the mud of a block is, in blocks; 0 for anything that is not mud. */
    @FunctionalInterface
    public interface Ground {
        double sinkDepth(int blockX, int blockY, int blockZ);
    }

    private MudDepth() {
    }

    /**
     * The depth in blocks for a wheel on each rut; the shallower rut holds the truck up. Mud only counts when its top
     * is level with the road: halfway to the next block height nothing is left of it.
     *
     * @param roadY the height of the road surface
     */
    public static double at(double x, double roadY, double z, double headingX, double headingZ, Ground ground) {
        double length = Math.hypot(headingX, headingZ);
        long top = Math.round(roadY);
        double levelWithMud = Math.max(0, 1 - 2 * Math.abs(roadY - top));

        if (length < SMALLEST_LENGTH || levelWithMud == 0) {
            return 0;
        }

        double forwardX = headingX / length;
        double forwardZ = headingZ / length;
        double sideX = forwardZ * RoadSlopes.RAIL_OFFSET;
        double sideZ = -forwardX * RoadSlopes.RAIL_OFFSET;
        int blockY = (int) top - 1;
        double firstRut = meanDepth(x + sideX, z + sideZ, forwardX, forwardZ, blockY, ground);
        double secondRut = meanDepth(x - sideX, z - sideZ, forwardX, forwardZ, blockY, ground);

        return Math.min(firstRut, secondRut) * levelWithMud;
    }

    /** The mean over one block of road around the point: the ramp into and out of the mud. */
    private static double meanDepth(double x, double z, double forwardX, double forwardZ, int blockY, Ground ground) {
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

            mean += (end - start) * ground.sinkDepth(blockX, blockY, blockZ);
        }

        return mean;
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
