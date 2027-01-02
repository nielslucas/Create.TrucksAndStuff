package net.forshen.createtrucksandstuff.ground;

import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;

/**
 * The tracks a road leaves in mud or sand, pixel by pixel: a lumpy hollow under both ruts. It has partly filled up again, so the tyres
 * sink further than its bottom. Pure logic: no Minecraft types.
 */
public final class RutGrooves {
    private static final double PIXELS = 16;
    /** How much of the way a truck sinks is left open; the rest has filled up again. */
    private static final double OPEN_SHARE = 0.4;
    /** Lumps are about this many pixels wide. */
    private static final int LUMP_SIZE = 3;
    /** In pixels; less than one, so no pixel is skipped. */
    private static final double STEP = 0.5;
    /** Where the truck does not sink, because its other wheel stands on firm ground. */
    private static final double SHALLOWEST = 2;
    private static final int NO_LIMIT = 16;

    /** Takes one pixel of a groove, in pixels of the world. */
    @FunctionalInterface
    public interface Pixels {
        void cut(int pixelX, int pixelZ, int depth);

        /** Pixels that are not wanted are not worked out, which takes most of the time. */
        default boolean isWanted(int pixelX, int pixelZ) {
            return true;
        }
    }

    /** The shape of a track in each block, so the two sides of a border between mud and sand fit. */
    @FunctionalInterface
    public interface Profiles {
        RutProfile at(int blockX, int blockZ);
    }

    /** Whether a block at the height of the groove is firm ground, so neither mud nor open. */
    @FunctionalInterface
    public interface Surroundings {
        boolean isFirm(int blockX, int blockZ);
    }

    private RutGrooves() {
    }

    /** How deep a pixel can be at most: the mud comes up to firm ground beside it, one pixel for each step. */
    public static int deepestBesideFirmGround(int pixelX, int pixelZ, Surroundings ground) {
        int size = (int) PIXELS;
        int blockX = Math.floorDiv(pixelX, size);
        int blockZ = Math.floorDiv(pixelZ, size);
        int x = Math.floorMod(pixelX, size);
        int z = Math.floorMod(pixelZ, size);
        int deepest = NO_LIMIT;

        if (ground.isFirm(blockX - 1, blockZ)) {
            deepest = Math.min(deepest, x + 1);
        }

        if (ground.isFirm(blockX + 1, blockZ)) {
            deepest = Math.min(deepest, size - x);
        }

        if (ground.isFirm(blockX, blockZ - 1)) {
            deepest = Math.min(deepest, z + 1);
        }

        if (ground.isFirm(blockX, blockZ + 1)) {
            deepest = Math.min(deepest, size - z);
        }

        return deepest;
    }

    /**
     * The grooves of a straight or diagonal road block. Each rut goes by the block under its middle, like its face.
     *
     * @param roadY the height of the road surface
     * @param axisX the way the road runs: 0, 1 or -1, as is axisZ
     */
    public static void straight(double middleX, int roadY, double middleZ, double axisX, double axisZ,
        MudDepth.Ground ground, Profiles profiles, Pixels pixels) {
        double length = Math.hypot(axisX, axisZ);
        double forwardX = axisX / length;
        double forwardZ = axisZ / length;
        int steps = (int) Math.ceil(length * PIXELS / STEP);

        for (int side = -1; side <= 1; side += 2) {
            double railX = middleX + side * forwardZ * RoadSlopes.RAIL_OFFSET;
            double railZ = middleZ - side * forwardX * RoadSlopes.RAIL_OFFSET;
            boolean isOnMud = ground.sinkDepth((int) Math.floor(railX), 2 * roadY, (int) Math.floor(railZ)) > 0;

            if (!isOnMud) {
                continue;
            }

            for (int step = 0; step < steps; step++) {
                double ahead = ((step + 0.5) / steps - 0.5) * length;
                double aheadX = forwardX * ahead;
                double aheadZ = forwardZ * ahead;
                double depth = depth(middleX + aheadX, roadY, middleZ + aheadZ, forwardX, forwardZ, ground);

                across(railX + aheadX, railZ + aheadZ, forwardX, forwardZ, depth, profiles, pixels);
            }
        }
    }

    /** How deep the middle of a track is at a point in the middle of the road, in pixels and without its lumps. */
    public static double depth(double x, double roadY, double z, double headingX, double headingZ,
        MudDepth.Ground ground) {
        return Math.max(SHALLOWEST, MudDepth.at(x, roadY, z, headingX, headingZ, ground) * PIXELS * OPEN_SHARE);
    }

    /** Cuts one line across a track; the lines of a whole track lie half a pixel apart. */
    public static void across(double railX, double railZ, double forwardX, double forwardZ, double depth,
        Profiles profiles, Pixels pixels) {
        int size = (int) PIXELS;

        for (double offset = -RutProfile.REACH; offset <= RutProfile.REACH; offset += STEP) {
            int pixelX = (int) Math.floor(railX * PIXELS + forwardZ * offset);
            int pixelZ = (int) Math.floor(railZ * PIXELS - forwardX * offset);

            if (!pixels.isWanted(pixelX, pixelZ)) {
                continue;
            }

            RutProfile profile = profiles.at(Math.floorDiv(pixelX, size), Math.floorDiv(pixelZ, size));
            double sideways = (pixelX + 0.5 - railX * PIXELS) * forwardZ - (pixelZ + 0.5 - railZ * PIXELS) * forwardX;
            double fromMiddle = Math.abs(sideways) + profile.edgeLumps * lump(pixelX, pixelZ, 1);
            double openness = Math.clamp((profile.halfWidth - fromMiddle) / (profile.halfWidth - profile.flat), 0, 1);
            double lumpy = openness * (depth + profile.bottomLumps * lump(pixelX, pixelZ, 2));
            int pixelDepth = (int) Math.round(lumpy);

            if (pixelDepth > 0) {
                pixels.cut(pixelX, pixelZ, pixelDepth);
            }
        }
    }

    /** From -1 to 1, flowing from one lump to the next and always the same at the same place. */
    private static double lump(int pixelX, int pixelZ, int kind) {
        int lumpX = Math.floorDiv(pixelX, LUMP_SIZE);
        int lumpZ = Math.floorDiv(pixelZ, LUMP_SIZE);
        double partX = Math.floorMod(pixelX, LUMP_SIZE) / (double) LUMP_SIZE;
        double partZ = Math.floorMod(pixelZ, LUMP_SIZE) / (double) LUMP_SIZE;
        double near = random(lumpX, lumpZ, kind) * (1 - partX) + random(lumpX + 1, lumpZ, kind) * partX;
        double far = random(lumpX, lumpZ + 1, kind) * (1 - partX) + random(lumpX + 1, lumpZ + 1, kind) * partX;

        return near * (1 - partZ) + far * partZ;
    }

    private static double random(int x, int z, int kind) {
        long mixed = x * 0x9E3779B97F4A7C15L ^ z * 0xC2B2AE3D27D4EB4FL ^ kind * 0x165667B19E3779F9L;

        mixed = (mixed ^ mixed >>> 32) * 0xD6E8FEB86659FD93L;
        mixed = (mixed ^ mixed >>> 32) * 0xD6E8FEB86659FD93L;

        return (mixed >>> 40) / (double) (1 << 23) - 1;
    }
}
