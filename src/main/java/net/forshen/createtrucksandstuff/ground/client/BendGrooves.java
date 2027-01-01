package net.forshen.createtrucksandstuff.ground.client;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.forshen.createtrucksandstuff.ground.MudDepth;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.RutGrooves;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The grooves of the road bends in the level the player is in. A mud block cannot see which bend runs over it, so each
 * bend writes its pixels here and has the mud drawn again. Written by the client's tick, read while chunks are drawn.
 */
public final class BendGrooves {
    private static final int SIZE = 16;
    /** A road higher above a block than this does not lie on it. */
    private static final double ON_GROUND = 0.1;

    /** Per mud block the depth of its pixels, for each bend that runs over it. */
    private static final Map<BlockPos, Map<BendKey, byte[]>> PIXELS = new ConcurrentHashMap<>();
    /** Per track block entity its bends by their other end. */
    private static final Map<BlockPos, Map<BlockPos, Bend>> BENDS = new HashMap<>();
    private static @Nullable Level currentLevel;

    private record BendKey(BlockPos start, BlockPos end) {
    }

    /** What a bend was worked out from, and the mud blocks it cuts. */
    private record Bend(BezierConnection connection, Vec3 start, Vec3 end, Map<BlockPos, Double> ground,
        Set<BlockPos> blocks) {
        boolean isCurrent(BezierConnection other, Level level) {
            return connection == other && start == other.starts.getFirst() && end == other.starts.getSecond()
                && ground.entrySet().stream().allMatch(entry -> sinkDepth(level, entry.getKey()) == entry.getValue());
        }
    }

    private BendGrooves() {
    }

    /** Looks whether the bends of a track block entity or the ground under them changed. */
    public static void update(TrackBlockEntity track, Level level) {
        if (level != Minecraft.getInstance().level) {
            return;
        }

        if (level != currentLevel) {
            currentLevel = level;
            PIXELS.clear();
            BENDS.clear();
        }

        Map<BlockPos, Bend> known = BENDS.getOrDefault(track.getBlockPos(), Map.of());
        Map<BlockPos, Bend> now = new HashMap<>();

        for (Map.Entry<BlockPos, BezierConnection> entry : track.getConnections().entrySet()) {
            BezierConnection connection = entry.getValue();

            if (!connection.isPrimary() || !RoadSlopes.isRoad(connection)) {
                continue;
            }

            Bend bend = known.get(entry.getKey());

            if (bend == null || !bend.isCurrent(connection, level)) {
                BendKey key = new BendKey(track.getBlockPos(), entry.getKey());

                erase(key, bend);
                bend = press(key, connection, level);
            }

            now.put(entry.getKey(), bend);
        }

        known.forEach((end, bend) -> {
            if (!now.containsKey(end)) {
                erase(new BendKey(track.getBlockPos(), end), bend);
            }
        });

        if (now.isEmpty()) {
            BENDS.remove(track.getBlockPos());
        } else {
            BENDS.put(track.getBlockPos(), now);
        }
    }

    /** The track block entity is gone, or its chunk is. */
    public static void remove(TrackBlockEntity track) {
        if (track.getLevel() != currentLevel) {
            return;
        }

        Map<BlockPos, Bend> bends = BENDS.remove(track.getBlockPos());

        if (bends != null) {
            bends.forEach((end, bend) -> erase(new BendKey(track.getBlockPos(), end), bend));
        }
    }

    /** Cuts the pixels of all bends in a mud block and in the blocks around it. */
    static void cut(BlockPos position, RutGrooves.Pixels pixels) {
        if (PIXELS.isEmpty()) {
            return;
        }

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos block = position.offset(x, 0, z);

                for (byte[] depths : PIXELS.getOrDefault(block, Map.of()).values()) {
                    cut(block, depths, pixels);
                }
            }
        }
    }

    private static void cut(BlockPos block, byte[] depths, RutGrooves.Pixels pixels) {
        for (int index = 0; index < depths.length; index++) {
            if (depths[index] > 0) {
                pixels.cut(block.getX() * SIZE + index / SIZE, block.getY(), block.getZ() * SIZE + index % SIZE,
                    depths[index]);
            }
        }
    }

    private static Bend press(BendKey key, BezierConnection connection, Level level) {
        Map<BlockPos, Double> ground = new HashMap<>();
        Map<BlockPos, byte[]> cut = new HashMap<>();
        MudDepth.Ground sinkDepth = (x, y, z) -> ground.computeIfAbsent(new BlockPos(x, y, z),
            block -> sinkDepth(level, block));
        RutGrooves.Pixels pixels = (pixelX, blockY, pixelZ, depth) -> {
            int blockX = Math.floorDiv(pixelX, SIZE);
            int blockZ = Math.floorDiv(pixelZ, SIZE);

            if (sinkDepth.sinkDepth(blockX, blockY, blockZ) == 0) {
                return;
            }

            byte[] depths = cut.computeIfAbsent(new BlockPos(blockX, blockY, blockZ), block -> new byte[SIZE * SIZE]);
            int index = Math.floorMod(pixelX, SIZE) * SIZE + Math.floorMod(pixelZ, SIZE);

            depths[index] = (byte) Math.max(depths[index], depth);
        };
        // twice as close as the mesh: the outer rut is longer than the middle of the road
        int samples = RoadSlopes.sampleCount(connection) * 2;

        for (int index = 0; index < samples; index++) {
            press(connection, (index + 0.5) / samples, sinkDepth, pixels);
        }

        cut.forEach((block, depths) -> PIXELS.computeIfAbsent(block, missing -> new ConcurrentHashMap<>())
            .put(key, depths));
        redraw(cut.keySet());

        return new Bend(connection, connection.starts.getFirst(), connection.starts.getSecond(), ground,
            new HashSet<>(cut.keySet()));
    }

    private static void press(BezierConnection connection, double t, MudDepth.Ground ground, RutGrooves.Pixels pixels) {
        Vec3 middle = connection.getPosition(t);
        long roadY = Math.round(middle.y);

        if (Math.abs(middle.y - roadY) > ON_GROUND) {
            return;
        }

        Vec3 derivative = RoadSlopes.smoothDerivative(connection, t);
        Vec3 forward = new Vec3(derivative.x, 0, derivative.z).normalize();
        Vec3 side = RoadSlopes.railSide(connection, t);
        double depth = RutGrooves.depth(middle.x, roadY, middle.z, forward.x, forward.z, ground);

        RutGrooves.across(middle.x + side.x, middle.z + side.z, forward.x, forward.z, (int) roadY - 1, depth, pixels);
        RutGrooves.across(middle.x - side.x, middle.z - side.z, forward.x, forward.z, (int) roadY - 1, depth, pixels);
    }

    private static void erase(BendKey key, @Nullable Bend bend) {
        if (bend == null) {
            return;
        }

        for (BlockPos block : bend.blocks) {
            PIXELS.computeIfPresent(block, (position, bends) -> {
                bends.remove(key);

                return bends.isEmpty() ? null : bends;
            });
        }

        redraw(bend.blocks);
    }

    private static void redraw(Set<BlockPos> blocks) {
        for (BlockPos block : blocks) {
            Minecraft.getInstance().levelRenderer.setBlocksDirty(block.getX(), block.getY(), block.getZ(), block.getX(),
                block.getY(), block.getZ());
        }
    }

    private static double sinkDepth(Level level, BlockPos position) {
        return RoadGround.sinkDepth(level.getBlockState(position));
    }
}
