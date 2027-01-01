package net.forshen.createtrucksandstuff.track.mesh;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackMaterial;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.track.slope.BlockPath;
import net.forshen.createtrucksandstuff.track.slope.BuiltFrom;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.forshen.createtrucksandstuff.track.slope.SteppedBezier;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * The mesh of a road bend, built from the models of its material and kept on the connection. Client only: it reads
 * baked models.
 */
public final class RoadBendMeshes {
    private static final int VERTEX_SIZE = 8;
    private static final int UV_OFFSET = 4;
    private static final double LAYER_HEIGHT = 1 / 512.0;
    private static final int LAYER_COUNT = 15;
    /** Bends at a fork draw over each other, so they take turns: each has every third layer. */
    private static final int BENDS_APART = 3;

    private RoadBendMeshes() {}

    /** The quads of {@code connection} on the ground it lies on now: the same list as long as nothing changed. */
    public static List<MeshQuad> of(BezierConnection connection, Level level) {
        return mesh(connection).value.on(ground(level));
    }

    /** Whether the ground under {@code connection} changed since its quads were last asked for. */
    public static boolean isOutdated(BezierConnection connection, Level level) {
        BuiltFrom<BendMesh> cached = ((SteppedBezier) connection).createTrucksAndStuff$bendMesh();

        return cached != null && (cached != mesh(connection) || cached.value.isOutdated(ground(level)));
    }

    private static BendMesh.Ground ground(Level level) {
        return new BendMesh.Ground() {
            @Override
            public boolean isMud(int x, int halfY, int z) {
                return RoadGround.sinkDepth(level, x, halfY, z) > 0;
            }

            @Override
            public boolean isOpen(int x, int halfY, int z) {
                return !RoadGround.carriesRuts(level, x, halfY, z);
            }
        };
    }

    /**
     * The mesh of {@code connection}, built now when there is none yet or one of the things it is built from changed.
     * Only for road track: this does not check {@code isRoad}.
     */
    private static BuiltFrom<BendMesh> mesh(BezierConnection connection) {
        SteppedBezier bezier = (SteppedBezier) connection;
        TrackMaterial.TrackModelHolder models = connection.getMaterial().getModelHolder();
        // a model reload bakes new model objects, so a mesh built from the old ones is stale
        Object[] sources = {
            connection.starts.getFirst(),
            connection.starts.getSecond(),
            connection.axes.getFirst(),
            connection.axes.getSecond(),
            connection.normals.getFirst(),
            connection.normals.getSecond(),
            connection.getMaterial(),
            models.leftSegment().get(),
            models.rightSegment().get(),
            models.tie().get(),
            FixedAxleLines.of(connection)
        };
        BuiltFrom<BendMesh> cached = bezier.createTrucksAndStuff$bendMesh();

        if (cached != null && cached.isBuiltFrom(sources)) {
            return cached;
        }

        BuiltFrom<BendMesh> built = new BuiltFrom<>(new BendMesh(build(connection), buildFixedAxleRuts(connection),
            connection.bePositions.getFirst().getY()), sources);

        bezier.createTrucksAndStuff$bendMesh(built);

        return built;
    }

    private static List<MeshQuad> build(BezierConnection connection) {
        TrackMaterial.TrackModelHolder models = connection.getMaterial().getModelHolder();
        SteppedSlope slope = ((SteppedBezier) connection).createTrucksAndStuff$steppedSlope();
        CellHeights heights = slope == null ? CellHeights.smooth() : CellHeights.stepped(slope);
        int samples = RoadSlopes.sampleCount(connection);
        double[][] first = new double[2][samples];
        double[][] second = new double[2][samples];

        for (int index = 0; index < samples; index++) {
            double t = index / (samples - 1.0);
            Vec3 position = RoadSlopes.smoothPosition(connection, t);
            Vec3 side = RoadSlopes.railSide(connection, t);

            first[0][index] = position.x + side.x;
            first[1][index] = position.z + side.z;
            second[0][index] = position.x - side.x;
            second[1][index] = position.z - side.z;
        }

        // Create pairs its first rail with the left segment
        List<RoadBendMesh.Rut> ruts = List.of(
                rut(connection, first, models.leftSegment()), rut(connection, second, models.rightSegment()));

        return build(connection, ruts, heights);
    }

    /** The ruts beside the main ones. Each line lies a little lower than the one before it, or they would flicker. */
    private static List<MeshQuad> buildFixedAxleRuts(BezierConnection connection) {
        TrackMaterial.TrackModelHolder models = connection.getMaterial().getModelHolder();
        SteppedSlope slope = ((SteppedBezier) connection).createTrucksAndStuff$steppedSlope();
        CellHeights heights = slope == null ? CellHeights.smooth() : CellHeights.stepped(slope);
        List<RoadBendMesh.Rut> ruts = new ArrayList<>();
        FixedAxleLines fixedAxles = FixedAxleLines.of(connection);
        int layer = fixedAxles.rank % BENDS_APART;

        for (FixedAxleLines.Line line : fixedAxles.lines) {
            double sink = (layer % LAYER_COUNT + 1) * LAYER_HEIGHT;

            ruts.add(rut(line, 1, sink, models.leftSegment()));
            ruts.add(rut(line, -1, sink, models.rightSegment()));
            layer += BENDS_APART;
        }

        return build(connection, ruts, heights);
    }

    private static RoadBendMesh.Rut rut(FixedAxleLines.Line line, int side, double sink, PartialModel model) {
        double[][] rail = line.rail(side);
        RailLine railLine = RailLine.of(rail[0], rail[1]);
        BlockPath path = BlockPath.of(rail[0], rail[1]);
        DoubleUnaryOperator height = distance -> line.heightAt(path.tAt(distance));

        return new RoadBendMesh.Rut(railLine, lowered(modelQuads(model), sink), height);
    }

    private static List<ModelQuad> lowered(List<ModelQuad> quads, double sink) {
        List<ModelQuad> lowered = new ArrayList<>();

        for (ModelQuad quad : quads) {
            lowered.add(new ModelQuad(quad.corners().stream()
                .map(corner -> new MeshVertex(corner.x(), corner.y() - sink, corner.z(), corner.u(), corner.v(), corner.along()))
                .toList()));
        }

        return lowered;
    }

    private static List<MeshQuad> build(BezierConnection connection, List<RoadBendMesh.Rut> ruts, CellHeights heights) {
        TrackMaterial.TrackModelHolder models = connection.getMaterial().getModelHolder();
        BlockPos origin = connection.bePositions.getFirst();
        List<MeshQuad> quads = new ArrayList<>();

        for (MeshQuad quad : RoadBendMesh.build(ruts, heights, riserSprite(models.tie(), models.leftSegment()))) {
            quads.add(new MeshQuad(
                    shift(quad.a(), origin),
                    shift(quad.b(), origin),
                    shift(quad.c(), origin),
                    shift(quad.d(), origin),
                    quad.normalX(),
                    quad.normalY(),
                    quad.normalZ(),
                    quad.cellX(),
                    quad.cellY(),
                    quad.cellZ()));
        }

        return List.copyOf(quads);
    }

    private static RoadBendMesh.Rut rut(BezierConnection connection, double[][] rail, PartialModel model) {
        BlockPath path = BlockPath.of(rail[0], rail[1]);
        DoubleUnaryOperator curveY = distance -> RoadSlopes.smoothPosition(connection, path.tAt(distance)).y;

        return new RoadBendMesh.Rut(RailLine.of(rail[0], rail[1]), modelQuads(model), curveY);
    }

    private static List<ModelQuad> modelQuads(PartialModel model) {
        List<ModelQuad> quads = new ArrayList<>();

        for (BakedQuad quad : bakedQuads(model)) {
            quads.add(modelQuad(quad));
        }

        return quads;
    }

    private static List<BakedQuad> bakedQuads(PartialModel model) {
        return model.get().getQuads(null, null, RandomSource.create(42), ModelData.EMPTY, null);
    }

    private static ModelQuad modelQuad(BakedQuad quad) {
        List<MeshVertex> corners = new ArrayList<>();

        for (int corner = 0; corner < 4; corner++) {
            corners.add(vertex(quad.getVertices(), corner));
        }

        return new ModelQuad(corners);
    }

    /** Position and texture coordinates of one corner; the distance along the rail line is not known here. */
    private static MeshVertex vertex(int[] data, int corner) {
        int base = corner * VERTEX_SIZE;

        return new MeshVertex(
                Float.intBitsToFloat(data[base]),
                Float.intBitsToFloat(data[base + 1]),
                Float.intBitsToFloat(data[base + 2]),
                Float.intBitsToFloat(data[base + UV_OFFSET]),
                Float.intBitsToFloat(data[base + UV_OFFSET + 1]),
                0);
    }

    /**
     * The texture area of the tie's standing face: the quad that faces most sideways; without one, the first quad of
     * the segment, and without that an empty area.
     */
    private static SpriteRect riserSprite(PartialModel tie, PartialModel segment) {
        BakedQuad standing = null;
        double sideways = 0;

        for (BakedQuad quad : bakedQuads(tie)) {
            double length = Math.hypot(quad.getDirection().getStepX(), quad.getDirection().getStepZ());

            if (length > sideways) {
                standing = quad;
                sideways = length;
            }
        }

        if (standing == null && !bakedQuads(segment).isEmpty()) {
            standing = bakedQuads(segment).getFirst();
        }

        if (standing == null) {
            return new SpriteRect(0, 0, 0, 0);
        }

        float minimumU = Float.MAX_VALUE;
        float minimumV = Float.MAX_VALUE;
        float maximumU = -Float.MAX_VALUE;
        float maximumV = -Float.MAX_VALUE;

        for (int corner = 0; corner < 4; corner++) {
            MeshVertex vertex = vertex(standing.getVertices(), corner);

            minimumU = Math.min(minimumU, (float) vertex.u());
            minimumV = Math.min(minimumV, (float) vertex.v());
            maximumU = Math.max(maximumU, (float) vertex.u());
            maximumV = Math.max(maximumV, (float) vertex.v());
        }

        return new SpriteRect(minimumU, minimumV, maximumU, maximumV);
    }

    private static MeshVertex shift(MeshVertex vertex, BlockPos origin) {
        return new MeshVertex(
                vertex.x() - origin.getX(),
                vertex.y() - origin.getY(),
                vertex.z() - origin.getZ(),
                vertex.u(),
                vertex.v(),
                vertex.along());
    }
}
