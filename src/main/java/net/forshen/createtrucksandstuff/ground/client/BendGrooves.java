package net.forshen.createtrucksandstuff.ground.client;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import net.createmod.ponder.api.level.PonderLevel;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.ground.MudDepth;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.RutGrooves;
import net.forshen.createtrucksandstuff.ground.RutProfile;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.forshen.createtrucksandstuff.track.slope.SteppedBezier;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The grooves of the road bends in the level the player is in, and in ponders. A mud block cannot see which bend runs over it,
 * so each bend writes its pixels here and has the mud drawn again. Those of the level are written by the client's tick and read
 * while chunks are drawn.
 */
public final class BendGrooves {
    private static final int SIZE = 16;
    /** A bend without steps lies on the ground when it is no higher above it than this. */
    private static final double ON_GROUND = 0.1;
    private static final int STEPS_PER_SAMPLE = 4;
    /** A block of road is looked at in one go: without mud there is nothing to work out. */
    private static final int POINTS_PER_LOOK = 32;
    private static final int POINTS_BETWEEN_LOOKS = 4;
    /** From the middle of a rut to past its outermost pixels, in blocks. */
    private static final double LOOK_REACH = 0.9;

    private static final BendGrooves WORLD = new BendGrooves();
    /** Only used while drawing a ponder, so by one thread. */
    private static final Map<Level, BendGrooves> PONDERS = new WeakHashMap<>();
    private static @Nullable Level currentLevel;

    /** Per mud block the depth of its pixels, for each bend that runs over it. */
    private final Map<BlockPos, Map<BendKey, byte[]>> pixels = new ConcurrentHashMap<>();
    /** Per track block entity its bends by their other end. */
    private final Map<BlockPos, Map<BlockPos, Bend>> bends = new HashMap<>();

    private record BendKey(BlockPos start, BlockPos end) {
    }

    /** The middle of the road and the way it runs there. */
    private record RoadPoint(Vec3 middle, Vec3 forward) {
    }

    /** A block column at a height in half blocks. */
    private record Place(int x, int halfY, int z) {
    }

    /** What the ground at a place does with a road. */
    private record Footing(double sinkDepth, RutProfile rutProfile) {
    }

    /** What a bend was worked out from, and the mud blocks it cuts. */
    private record Bend(BezierConnection connection, Vec3 start, Vec3 end, List<FixedAxleLines.Line> fixedAxles,
        Map<Place, Footing> ground, Set<BlockPos> blocks) {
        boolean isCurrent(BezierConnection other, Level level) {
            return connection == other && start == other.starts.getFirst() && end == other.starts.getSecond()
                && fixedAxles == FixedAxleLines.of(other).lines
                && ground.entrySet().stream().allMatch(entry -> footing(level, entry.getKey()).equals(entry.getValue()));
        }
    }

    /** Looks whether the bends of a track block entity or the ground under them changed. */
    public static void update(TrackBlockEntity track, Level level) {
        if (level != Minecraft.getInstance().level) {
            return;
        }

        if (level != currentLevel) {
            currentLevel = level;
            WORLD.pixels.clear();
            WORLD.bends.clear();
        }

        WORLD.look(track, level);
    }

    /** Presses the bends of a track block entity in a ponder. Have its ground drawn again after this. */
    public static void pressInPonder(TrackBlockEntity track, PonderLevel level) {
        PONDERS.computeIfAbsent(level, missing -> new BendGrooves()).look(track, level);
    }

    /** A ponder starts again, without grooves. */
    public static void clearPonder(PonderLevel level) {
        PONDERS.remove(level);
    }

    private void look(TrackBlockEntity track, Level level) {
        Map<BlockPos, Bend> known = bends.getOrDefault(track.getBlockPos(), Map.of());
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
            bends.remove(track.getBlockPos());
        } else {
            bends.put(track.getBlockPos(), now);
        }
    }

    /** The track block entity is gone, or its chunk is. */
    public static void remove(TrackBlockEntity track) {
        if (track.getLevel() != currentLevel) {
            return;
        }

        Map<BlockPos, Bend> bends = WORLD.bends.remove(track.getBlockPos());

        if (bends != null) {
            bends.forEach((end, bend) -> WORLD.erase(new BendKey(track.getBlockPos(), end), bend));
        }
    }

    /** Cuts the pixels of all bends in a mud block and in the blocks around it. */
    static void cut(BlockAndTintGetter level, BlockPos position, RutGrooves.Pixels target) {
        BendGrooves grooves = level instanceof PonderLevel ponder ? PONDERS.get(ponder) : WORLD;

        if (grooves == null || grooves.pixels.isEmpty()) {
            return;
        }

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos block = position.offset(x, 0, z);

                for (byte[] depths : grooves.pixels.getOrDefault(block, Map.of()).values()) {
                    cut(block, depths, target);
                }
            }
        }
    }

    private static void cut(BlockPos block, byte[] depths, RutGrooves.Pixels pixels) {
        for (int index = 0; index < depths.length; index++) {
            if (depths[index] > 0) {
                pixels.cut(block.getX() * SIZE + index / SIZE, block.getZ() * SIZE + index % SIZE,
                    depths[index]);
            }
        }
    }

    private Bend press(BendKey key, BezierConnection connection, Level level) {
        Map<Place, Footing> ground = new HashMap<>();
        Map<BlockPos, byte[]> cut = new HashMap<>();
        MudDepth.Ground sinkDepth = (x, halfY, z) -> ground.computeIfAbsent(new Place(x, halfY, z),
            place -> footing(level, place)).sinkDepth;
        SteppedSlope slope = ((SteppedBezier) connection).createTrucksAndStuff$steppedSlope();
        // twice as close as the mesh: the outer rut is longer than the middle of the road
        int samples = RoadSlopes.sampleCount(connection) * 2;
        List<RoadPoint> road = new ArrayList<>();

        for (int index = 0; index < samples; index++) {
            double t = (index + 0.5) / samples;
            Vec3 derivative = RoadSlopes.smoothDerivative(connection, t);

            road.add(new RoadPoint(connection.getPosition(t), new Vec3(derivative.x, 0, derivative.z).normalize()));
        }

        press(road, slope, ground, sinkDepth, cut);

        List<FixedAxleLines.Line> fixedAxles = FixedAxleLines.of(connection).lines;

        for (FixedAxleLines.Line line : fixedAxles) {
            press(line, slope, ground, sinkDepth, cut);
        }

        cut.forEach((block, depths) -> pixels.computeIfAbsent(block, missing -> new ConcurrentHashMap<>())
            .put(key, depths));
        redraw(cut.keySet());

        return new Bend(connection, connection.starts.getFirst(), connection.starts.getSecond(), fixedAxles, ground,
            new HashSet<>(cut.keySet()));
    }

    /** The height of the mud the road lies on in a block column, in half blocks; empty when it lies on no mud there. */
    private static OptionalInt groundHeight(@Nullable SteppedSlope slope, int blockX, double roadY, int blockZ,
        MudDepth.Ground ground) {
        Double known = slope == null ? null : slope.knownCellHeight(blockX, blockZ);
        int nearest = (int) Math.round((known == null ? roadY : known) * 2);

        if (slope == null && Math.abs(roadY - nearest / 2.0) > ON_GROUND) {
            return OptionalInt.empty();
        }

        if (ground.sinkDepth(blockX, nearest, blockZ) > 0) {
            return OptionalInt.of(nearest);
        }

        // only the edge of a rut lies here, maybe already past a step
        if (slope != null && known == null) {
            for (int halfY = nearest - 1; halfY <= nearest + 1; halfY += 2) {
                if (ground.sinkDepth(blockX, halfY, blockZ) > 0) {
                    return OptionalInt.of(halfY);
                }
            }
        }

        return OptionalInt.empty();
    }

    /** The tracks of a fixed axle, one piece for every half a pixel. */
    private static void press(FixedAxleLines.Line line, @Nullable SteppedSlope slope, Map<Place, Footing> ground,
        MudDepth.Ground sinkDepth, Map<BlockPos, byte[]> cut) {
        List<RoadPoint> road = new ArrayList<>();
        int last = line.x().length - 1;

        for (int index = 0; index < last; index++) {
            double[] forward = line.forward(index);
            Vec3 from = new Vec3(line.x()[index], line.y()[index], line.z()[index]);
            Vec3 to = new Vec3(line.x()[index + 1], line.y()[index + 1], line.z()[index + 1]);

            for (int step = 0; step < STEPS_PER_SAMPLE; step++) {
                Vec3 middle = from.lerp(to, (step + 0.5) / STEPS_PER_SAMPLE);
                Vec3 onRoad = slope == null ? middle : new Vec3(middle.x, steppedHeight(slope, middle), middle.z);

                road.add(new RoadPoint(onRoad, new Vec3(forward[0], 0, forward[1])));
            }
        }

        press(road, slope, ground, sinkDepth, cut);
    }

    private static void press(List<RoadPoint> road, @Nullable SteppedSlope slope, Map<Place, Footing> ground,
        MudDepth.Ground sinkDepth, Map<BlockPos, byte[]> cut) {
        for (int start = 0; start < road.size(); start += POINTS_PER_LOOK) {
            List<RoadPoint> stretch = road.subList(start, Math.min(start + POINTS_PER_LOOK, road.size()));

            if (!isNearMud(stretch, slope, sinkDepth)) {
                continue;
            }

            for (RoadPoint point : stretch) {
                press(point.middle, point.forward, slope, ground, sinkDepth, cut);
            }
        }
    }

    /** Whether any block the ruts of a stretch of road can touch is mud. */
    private static boolean isNearMud(List<RoadPoint> stretch, @Nullable SteppedSlope slope, MudDepth.Ground sinkDepth) {
        for (int index = 0; index < stretch.size(); index += POINTS_BETWEEN_LOOKS) {
            RoadPoint point = stretch.get(index);

            for (int side = -1; side <= 1; side += 2) {
                double railX = point.middle.x + side * point.forward.z * RoadSlopes.RAIL_OFFSET;
                double railZ = point.middle.z - side * point.forward.x * RoadSlopes.RAIL_OFFSET;

                if (isNearMud(railX, point.middle.y, railZ, slope, sinkDepth)) {
                    return true;
                }
            }
        }

        return false;
    }

    private static boolean isNearMud(double railX, double roadY, double railZ, @Nullable SteppedSlope slope,
        MudDepth.Ground sinkDepth) {
        for (int blockX = (int) Math.floor(railX - LOOK_REACH); blockX <= Math.floor(railX + LOOK_REACH); blockX++) {
            for (int blockZ = (int) Math.floor(railZ - LOOK_REACH); blockZ <= Math.floor(railZ + LOOK_REACH); blockZ++) {
                if (groundHeight(slope, blockX, roadY, blockZ, sinkDepth).isPresent()) {
                    return true;
                }
            }
        }

        return false;
    }

    private static double steppedHeight(SteppedSlope slope, Vec3 place) {
        Double known = slope.knownCellHeight((int) Math.floor(place.x), (int) Math.floor(place.z));

        return known == null ? Math.round(place.y / SteppedSlope.STEP) * SteppedSlope.STEP : known;
    }

    /** Both tracks at one place in the middle of the road. */
    private static void press(Vec3 middle, Vec3 forward, @Nullable SteppedSlope slope, Map<Place, Footing> ground,
        MudDepth.Ground sinkDepth, Map<BlockPos, byte[]> cut) {
        double roadY = middle.y;
        double sideX = forward.z * RoadSlopes.RAIL_OFFSET;
        double sideZ = -forward.x * RoadSlopes.RAIL_OFFSET;
        double middleDepth = RutGrooves.depth(middle.x, middle.y, middle.z, forward.x, forward.z, sinkDepth);
        RutGrooves.Profiles profiles = (blockX, blockZ) -> {
            OptionalInt halfY = groundHeight(slope, blockX, roadY, blockZ, sinkDepth);

            return halfY.isEmpty() ? RutProfile.MUD
                : ground.get(new Place(blockX, halfY.getAsInt(), blockZ)).rutProfile;
        };
        RutGrooves.Pixels pixels = (pixelX, pixelZ, depth) -> {
            int blockX = Math.floorDiv(pixelX, SIZE);
            int blockZ = Math.floorDiv(pixelZ, SIZE);
            OptionalInt halfY = groundHeight(slope, blockX, roadY, blockZ, sinkDepth);

            if (halfY.isEmpty()) {
                return;
            }

            BlockPos block = RoadGround.blockBelow(blockX, halfY.getAsInt(), blockZ);
            byte[] depths = cut.computeIfAbsent(block, missing -> new byte[SIZE * SIZE]);
            int pixel = Math.floorMod(pixelX, SIZE) * SIZE + Math.floorMod(pixelZ, SIZE);

            depths[pixel] = (byte) Math.max(depths[pixel], depth);
        };

        RutGrooves.across(middle.x + sideX, middle.z + sideZ, forward.x, forward.z, middleDepth, profiles, pixels);
        RutGrooves.across(middle.x - sideX, middle.z - sideZ, forward.x, forward.z, middleDepth, profiles, pixels);
    }

    private void erase(BendKey key, @Nullable Bend bend) {
        if (bend == null) {
            return;
        }

        for (BlockPos block : bend.blocks) {
            pixels.computeIfPresent(block, (position, bends) -> {
                bends.remove(key);

                return bends.isEmpty() ? null : bends;
            });
        }

        redraw(bend.blocks);
    }

    private void redraw(Set<BlockPos> blocks) {
        if (this != WORLD) {
            return;
        }

        for (BlockPos block : blocks) {
            Minecraft.getInstance().levelRenderer.setBlocksDirty(block.getX(), block.getY(), block.getZ(), block.getX(),
                block.getY(), block.getZ());
        }
    }

    private static Footing footing(Level level, Place place) {
        return new Footing(RoadGround.sinkDepth(level, place.x, place.halfY, place.z),
            RoadGround.rutProfile(level, place.x, place.halfY, place.z));
    }
}
