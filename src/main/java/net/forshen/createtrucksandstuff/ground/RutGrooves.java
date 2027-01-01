package net.forshen.createtrucksandstuff.ground;

import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;

/**
 * The grooves a road presses into mud, pixel by pixel: under both ruts, as deep as a truck sinks there, so its wheels
 * stand on the bottom. Pure logic: no Minecraft types.
 */
public final class RutGrooves {
    private static final double PIXELS = 16;
    /** Half of 18 pixels: the twin tyres are 17 wide. */
    private static final double HALF_WIDTH = 9;
    /** In pixels; less than one, so no pixel is skipped. */
    private static final double STEP = 0.5;
    /** Where the truck does not sink, because its other wheel stands on firm ground. */
    private static final int SHALLOWEST = 2;
    private static final int DEEPEST = 15;

    /** Takes one pixel of a groove, in pixels of the world. */
    @FunctionalInterface
    public interface Pixels {
        void cut(int pixelX, int blockY, int pixelZ, int depth);
    }

    private RutGrooves() {
    }

    /**
     * The grooves of a straight or diagonal road block. Each rut goes by the block under its middle, like its face.
     *
     * @param roadY the height of the road surface
     * @param axisX the way the road runs: 0, 1 or -1, as is axisZ
     */
    public static void straight(double middleX, int roadY, double middleZ, double axisX, double axisZ,
        MudDepth.Ground ground, Pixels pixels) {
        double length = Math.hypot(axisX, axisZ);
        double forwardX = axisX / length;
        double forwardZ = axisZ / length;
        int steps = (int) Math.ceil(length * PIXELS / STEP);

        for (int side = -1; side <= 1; side += 2) {
            double railX = middleX + side * forwardZ * RoadSlopes.RAIL_OFFSET;
            double railZ = middleZ - side * forwardX * RoadSlopes.RAIL_OFFSET;
            boolean isOnMud = ground.sinkDepth((int) Math.floor(railX), roadY - 1, (int) Math.floor(railZ)) > 0;

            if (!isOnMud) {
                continue;
            }

            for (int step = 0; step < steps; step++) {
                double ahead = ((step + 0.5) / steps - 0.5) * length;
                double aheadX = forwardX * ahead;
                double aheadZ = forwardZ * ahead;
                int depth = depth(middleX + aheadX, roadY, middleZ + aheadZ, forwardX, forwardZ, ground);

                across(railX + aheadX, railZ + aheadZ, forwardX, forwardZ, roadY - 1, depth, pixels);
            }
        }
    }

    /** How deep the groove is at a point in the middle of the road, in pixels. */
    public static int depth(double x, double roadY, double z, double headingX, double headingZ,
        MudDepth.Ground ground) {
        long pixels = Math.round(MudDepth.at(x, roadY, z, headingX, headingZ, ground) * PIXELS);

        return Math.clamp(pixels, SHALLOWEST, DEEPEST);
    }

    /** Cuts one line across a rut; the lines of a whole rut lie half a pixel apart. */
    public static void across(double railX, double railZ, double forwardX, double forwardZ, int blockY, int depth,
        Pixels pixels) {
        for (double offset = -HALF_WIDTH - 1; offset <= HALF_WIDTH + 1; offset += STEP) {
            int pixelX = (int) Math.floor(railX * PIXELS + forwardZ * offset);
            int pixelZ = (int) Math.floor(railZ * PIXELS - forwardX * offset);
            double sideways = (pixelX + 0.5 - railX * PIXELS) * forwardZ - (pixelZ + 0.5 - railZ * PIXELS) * forwardX;

            if (Math.abs(sideways) <= HALF_WIDTH) {
                pixels.cut(pixelX, blockY, pixelZ, depth);
            }
        }
    }
}
