package net.forshen.createtrucksandstuff.fixedaxle.client;

import com.simibubi.create.CreateClient;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.BezierConnection;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.forshen.createtrucksandstuff.fixedaxle.AxleLine;
import net.forshen.createtrucksandstuff.fixedaxle.NetworkSizesSync;
import net.forshen.createtrucksandstuff.fixedaxle.RoadLine;
import net.forshen.createtrucksandstuff.fixedaxle.client.BendRoutes.Route;
import net.forshen.createtrucksandstuff.track.mesh.RutLayers;
import net.forshen.createtrucksandstuff.track.mesh.RutLayers.Ruts;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Where fixed axles run in and around a bend: a line for every track size of the road network. The lines belong to those
 * sizes, whichever trucks they come from. Client only.
 */
public final class FixedAxleLines {
    /** Closer than this to the main ruts or to another line, a line is left out. More would show as a step there. */
    private static final double SMALLEST_DISTANCE = 1 / 64.0;
    private static final double SAMPLE_DISTANCE = 1 / 8.0;
    /** From the middle of the road to past the outside of a rut. */
    private static final double RUT_REACH = 2;
    /** A shorter stretch is not worth a rut. */
    private static final int FEWEST_SAMPLES = 8;
    /** Ruts are compared every half block, which is close enough for ruts of a block wide. */
    private static final int SAMPLES_APART = 4;
    private static final int FEWEST_MAIN_SAMPLES = 8;
    private static final double MAIN_SAMPLES_PER_BLOCK = 2;
    private static final FixedAxleLines NONE = new FixedAxleLines(List.of(), List.of(), List.of(), List.of(), false);

    /** Flywheel reads it from its own threads. */
    private static final Map<BezierConnection, FixedAxleLines> BY_BEND = Collections.synchronizedMap(new WeakHashMap<>());

    public final List<Line> lines;
    private final List<Double> sizes;
    private final List<List<TrackNode>> roads;
    /** The main ruts of the bend and then those on the lines, each on a layer of its own; empty before the first look. */
    private final List<Ruts> ruts;
    private final boolean isInWorld;

    /** The middle of an axle along a stretch of road: from above, and the height a wheel drives at there. */
    public record Line(double[] x, double[] z, double[] y) {
        /** The points {x, z} of the rut on one side (1 is the side Create calls first, -1 the other). */
        public double[][] rail(int side) {
            double[][] rail = new double[2][x.length];

            for (int index = 0; index < x.length; index++) {
                double[] forward = forward(index);

                rail[0][index] = x[index] + side * forward[1] * RoadSlopes.RAIL_OFFSET;
                rail[1][index] = z[index] - side * forward[0] * RoadSlopes.RAIL_OFFSET;
            }

            return rail;
        }

        /** The direction {x, z} of the line at a sample. */
        public double[] forward(int index) {
            int before = Math.max(0, index - 1);
            int after = Math.min(x.length - 1, index + 1);
            double length = Math.hypot(x[after] - x[before], z[after] - z[before]);

            return new double[] {(x[after] - x[before]) / length, (z[after] - z[before]) / length};
        }

        /** The stretch of the line that lies in a box, seen from above; the line may not leave it halfway. */
        Line within(AABB box) {
            int[] inside = IntStream.range(0, x.length)
                .filter(index -> x[index] >= box.minX && x[index] <= box.maxX && z[index] >= box.minZ && z[index] <= box.maxZ)
                .toArray();
            int first = inside[0];
            int end = inside[inside.length - 1] + 1;

            return new Line(Arrays.copyOfRange(x, first, end), Arrays.copyOfRange(z, first, end),
                Arrays.copyOfRange(y, first, end));
        }

        /** The same line with fewer samples, and still its last one. */
        private Line thinned() {
            int last = x.length - 1;
            int[] kept = IntStream.rangeClosed(0, (last + SAMPLES_APART - 1) / SAMPLES_APART)
                .map(index -> Math.min(index * SAMPLES_APART, last))
                .toArray();

            return new Line(pick(x, kept), pick(z, kept), pick(y, kept));
        }

        private static double[] pick(double[] values, int[] kept) {
            return Arrays.stream(kept)
                .mapToDouble(index -> values[index])
                .toArray();
        }

        /** The height a wheel drives at, at a share of the samples, from 0 to 1. */
        public double heightAt(double share) {
            double sample = share * (y.length - 1);
            int lower = Math.min((int) sample, y.length - 2);

            return y[lower] + (y[lower + 1] - y[lower]) * (sample - lower);
        }
    }

    private FixedAxleLines(List<Line> lines, List<Ruts> ruts, List<Double> sizes, List<List<TrackNode>> roads,
        boolean isInWorld) {
        this.lines = lines;
        this.ruts = ruts;
        this.sizes = sizes;
        this.roads = roads;
        this.isInWorld = isInWorld;
    }

    /** The lines as they were last looked up: the same object as long as nothing changed. */
    public static FixedAxleLines of(BezierConnection bend) {
        return BY_BEND.getOrDefault(bend, NONE);
    }

    /** The layer of the main ruts, see {@link RutLayers}. */
    public int mainLayer() {
        return ruts.isEmpty() ? RutLayers.MAIN : ruts.getFirst().layer();
    }

    public int layer(int lineIndex) {
        return ruts.get(lineIndex + 1).layer();
    }

    /** Adds the sections of the world that the ruts on these lines lie in. */
    public void addSections(LongSet sections) {
        for (Line line : lines) {
            for (int index = 0; index < line.x.length; index++) {
                addSections(sections, line.x[index], line.y[index], line.z[index]);
            }
        }
    }

    private static void addSections(LongSet sections, double x, double y, double z) {
        for (int side = 0; side < 8; side++) {
            double offsetX = (side & 1) == 0 ? -RUT_REACH : RUT_REACH;
            double offsetY = (side & 2) == 0 ? -1 : 1;
            double offsetZ = (side & 4) == 0 ? -RUT_REACH : RUT_REACH;

            sections.add(SectionPos.asLong(BlockPos.containing(x + offsetX, y + offsetY, z + offsetZ)));
        }
    }

    /** Looks whether the sizes on this network or the road around the bend changed. */
    public static void refresh(BezierConnection bend, Level level) {
        List<Double> sizes = List.of();
        List<Route> routes = List.of();

        for (TrackGraph graph : CreateClient.RAILWAYS.trackNetworks.values()) {
            SortedSet<Double> onNetwork = NetworkSizesSync.onClient(graph.id);
            TrackEdge edge = onNetwork.isEmpty() ? null : BendRoutes.find(graph, bend, level.dimension());

            if (edge == null) {
                continue;
            }

            sizes = List.copyOf(onNetwork);
            routes = BendRoutes.of(graph, edge, AxleLine.reach(onNetwork.last()));

            break;
        }

        FixedAxleLines known = of(bend);
        List<List<TrackNode>> roads = routes.stream()
            .map(Route::nodes)
            .toList();

        if (known != NONE && known.sizes.equals(sizes) && known.roads.equals(roads)) {
            return;
        }

        List<Line> lines = List.copyOf(build(routes, sizes));

        BY_BEND.put(bend, new FixedAxleLines(lines, place(bend, lines, others(bend)), sizes, roads, true));
    }

    /** The ruts of all other bends in the world. */
    private static List<Ruts> others(BezierConnection bend) {
        synchronized (BY_BEND) {
            // after a change Create makes the same bend anew, and the old one can still be here
            return BY_BEND.entrySet().stream()
                .filter(entry -> entry.getValue().isInWorld && !entry.getKey().bePositions.equals(bend.bePositions))
                .flatMap(entry -> entry.getValue().ruts.stream())
                .toList();
        }
    }

    /** The main ruts and those on the lines, each on the lowest layer that is free there. */
    public static List<Ruts> place(BezierConnection bend, List<Line> lines, List<Ruts> others) {
        List<Ruts> placed = new ArrayList<>(others);

        placed.add(place(mainLine(bend), RutLayers.MAIN, placed));
        lines.forEach(line -> placed.add(place(line.thinned(), RutLayers.FIRST_RAISED, placed)));

        return List.copyOf(placed.subList(others.size(), placed.size()));
    }

    private static Ruts place(Line line, int lowest, List<Ruts> others) {
        return RutLayers.place(line.rail(1), line.rail(-1), line.y, lowest, others);
    }

    private static Line mainLine(BezierConnection bend) {
        int samples = Math.max(FEWEST_MAIN_SAMPLES, (int) Math.ceil(bend.getLength() * MAIN_SAMPLES_PER_BLOCK) + 1);
        List<double[]> points = new ArrayList<>();

        for (int index = 0; index < samples; index++) {
            Vec3 point = RoadSlopes.smoothPosition(bend, index / (samples - 1.0));

            points.add(new double[] {point.x, point.z, point.y});
        }

        return new Line(column(points, 0), column(points, 1), column(points, 2));
    }

    /** Gives a bend in a ponder the lines of these sizes: there is no road network to take them from. */
    public static void showInPonder(BezierConnection bend, List<Double> sizes, AABB plate) {
        Vec3 startPlace = bend.starts.getFirst();
        Vec3 endPlace = bend.starts.getSecond();
        // straight road on both sides, to past the plate
        double reach = 2 * AxleLine.reach(Collections.max(sizes));
        TrackNode before = ponderNode(startPlace.subtract(bend.axes.getFirst().normalize().scale(reach)),
            bend.normals.getFirst(), 0);
        TrackNode start = ponderNode(startPlace, bend.normals.getFirst(), 1);
        TrackNode end = ponderNode(endPlace, bend.normals.getSecond(), 2);
        TrackNode after = ponderNode(endPlace.subtract(bend.axes.getSecond().normalize().scale(reach)),
            bend.normals.getSecond(), 3);
        Route route = new Route(List.of(new TrackEdge(before, start, null, bend.getMaterial()),
            new TrackEdge(start, end, bend, bend.getMaterial()), new TrackEdge(end, after, null, bend.getMaterial())), 1);
        List<Line> lines = build(List.of(route), sizes).stream()
            .map(line -> line.within(plate))
            .toList();

        BY_BEND.put(bend, new FixedAxleLines(lines, place(bend, lines, List.of()), sizes, List.of(), false));
    }

    /** A node needs a dimension; which one makes no difference in a ponder. */
    private static TrackNode ponderNode(Vec3 place, Vec3 normal, int id) {
        return new TrackNode(new TrackNodeLocation(place).in(Level.OVERWORLD), id, normal);
    }

    /** The lines of all sizes on all ways through one bend, without the parts that lie on each other. */
    public static List<Line> build(List<Route> routes, List<Double> sizes) {
        List<Line> lines = new ArrayList<>();
        // by size, what the ways before this one already have; the place along the road counts from the bend's start
        List<Map<Integer, double[]>> covered = new ArrayList<>();

        for (Route route : routes) {
            RoadLine road = RoadLine.of(route.edges());

            for (double size : sizes) {
                addLines(lines, covered, route, road, size);
            }
        }

        return lines;
    }

    private static void addLines(List<Line> lines, List<Map<Integer, double[]>> covered, Route route, RoadLine road,
        double size) {
        double reach = AxleLine.reach(size);
        double start = road.startOf(route.bendIndex());
        double end = road.startOf(route.bendIndex() + 1);
        // rounded outwards, so the lines of two bends meet
        int first = (int) Math.floor(-Math.min(reach, route.ownBefore(road)) / SAMPLE_DISTANCE);
        int last = (int) Math.ceil((end - start + Math.min(reach, route.ownAfter(road))) / SAMPLE_DISTANCE);
        Map<Integer, double[]> own = new HashMap<>();
        List<double[]> stretch = new ArrayList<>();

        for (int sample = first; sample <= last; sample++) {
            double distance = start + sample * SAMPLE_DISTANCE;
            double[] place = road.axlePlace(distance, size);

            if (isNear(place, road.line.point(distance)) || isCovered(covered, sample, place)) {
                finish(lines, stretch);

                continue;
            }

            own.put(sample, place);
            stretch.add(new double[] {place[0], place[1], road.drivenHeightAt(distance)});
        }

        finish(lines, stretch);
        covered.add(own);
    }

    private static boolean isCovered(List<Map<Integer, double[]>> covered, int sample, double[] place) {
        return covered.stream()
            .map(line -> line.get(sample))
            .anyMatch(other -> other != null && isNear(place, other));
    }

    private static boolean isNear(double[] place, double[] other) {
        return Math.hypot(place[0] - other[0], place[1] - other[1]) < SMALLEST_DISTANCE;
    }

    /** Makes a line of the stretch so far and starts a new one. */
    private static void finish(List<Line> lines, List<double[]> stretch) {
        if (stretch.size() >= FEWEST_SAMPLES) {
            lines.add(new Line(column(stretch, 0), column(stretch, 1), column(stretch, 2)));
        }

        stretch.clear();
    }

    private static double[] column(List<double[]> rows, int index) {
        return rows.stream()
            .mapToDouble(row -> row[index])
            .toArray();
    }
}
