package net.forshen.mixincheck;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.BezierConnection;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.function.Supplier;
import net.createmod.catnip.data.Couple;
import net.forshen.createtrucksandstuff.bogey.AxleAttributes;
import net.forshen.createtrucksandstuff.bogey.AxleAttributesData;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.forshen.createtrucksandstuff.fixedaxle.AxleLine;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleRoad;
import net.forshen.createtrucksandstuff.fixedaxle.RoadLine;
import net.forshen.createtrucksandstuff.fixedaxle.TrackSize;
import net.forshen.createtrucksandstuff.fixedaxle.TrackSizes;
import net.forshen.createtrucksandstuff.fixedaxle.client.BendRoutes;
import net.forshen.createtrucksandstuff.fixedaxle.client.BendRoutes.Route;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines.Line;
import net.forshen.createtrucksandstuff.hitch.TrailerHitch;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.track.mesh.RutLayers;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Drives a truck over Create's own track graph and holds it against the ruts that are drawn for it. */
final class FixedAxleCheck {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 WEST = new Vec3(-1, 0, 0);
    private static final Vec3 NORTH = new Vec3(0, 0, -1);
    private static final Vec3 SOUTH = new Vec3(0, 0, 1);
    private static final int Y = 64;
    private static final double TRUCK = 5;
    private static final double TRAILER = 9.5;

    private final TrackGraph graph = new TrackGraph();
    private int nodeCount;

    private FixedAxleCheck() {
    }

    static List<MixinCheck.Result> checkAll() {
        return List.of(
            result("one bend has a line per size", FixedAxleCheck::oneBend),
            result("a line leaves the main ruts without a step", FixedAxleCheck::smoothStart),
            result("no sizes, no lines", FixedAxleCheck::noSizes),
            result("a bend in a ponder has lines on its plate only", FixedAxleCheck::ponderBend),
            result("the straight road between two bends is shared", FixedAxleCheck::twoBends),
            result("the lines of two bends in a U meet", FixedAxleCheck::uTurn),
            result("a fork behind the bend gives both ways a line", FixedAxleCheck::fork),
            result("two bends at one fork each have lines", FixedAxleCheck::forkOfBends),
            result("a fixed axle drives on its ruts", () -> drive(0.1)),
            result("a fixed axle drives on its ruts in reverse", () -> drive(-0.1)),
            result("a truck that turns off does not jump", FixedAxleCheck::turnOff),
            result("only the fixed axle of a truck has a size", FixedAxleCheck::sizes),
            result("bends at one fork lie at other heights", FixedAxleCheck::forkHeights),
            result("a pulled trailer stays on its ruts", FixedAxleCheck::pulledTrailer),
            result("a pulled trailer is as high as its road on a slope", FixedAxleCheck::trailerOnSlope),
            result("ruts stop where the road ends", FixedAxleCheck::deadEnd),
            result("a truck stays in place while its road is gone", FixedAxleCheck::roadGone));
    }

    private static MixinCheck.Result result(String name, Supplier<String> check) {
        String failure;

        try {
            failure = check.get();
        } catch (RuntimeException exception) {
            failure = exception + " at " + exception.getStackTrace()[0];
        }

        return new MixinCheck.Result("fixed axles", name, failure);
    }

    private TrackNode node(double x, double z) {
        return node(x, Y, z);
    }

    private TrackNode node(double x, double y, double z) {
        TrackNode node = new TrackNode(new TrackNodeLocation(x, y, z).in(Level.OVERWORLD), ++nodeCount, UP);

        graph.addNode(node);

        return node;
    }

    private TrackEdge connect(TrackNode from, TrackNode to, BezierConnection bend) {
        TrackEdge edge = new TrackEdge(from, to, bend, RoadTracks.DIRT_WHEEL_RUTS);

        graph.putConnection(from, to, edge);
        graph.putConnection(to, from,
            new TrackEdge(to, from, bend == null ? null : bend.secondary(), RoadTracks.DIRT_WHEEL_RUTS));

        return edge;
    }

    private TrackEdge straight(TrackNode from, TrackNode to) {
        return connect(from, to, null);
    }

    /** @param endAxis from the end back into the bend, as Create keeps it */
    private TrackEdge bend(TrackNode from, TrackNode to, Vec3 startAxis, Vec3 endAxis) {
        Vec3 start = from.getLocation().getLocation();
        Vec3 end = to.getLocation().getLocation();

        return connect(from, to, new BezierConnection(Couple.create(BlockPos.containing(start), BlockPos.containing(end)),
            Couple.create(start, end), Couple.create(startAxis, endAxis), Couple.create(UP, UP), true, false,
            RoadTracks.DIRT_WHEEL_RUTS));
    }

    private List<Line> lines(TrackEdge bend, Double... sizes) {
        double reach = sizes.length == 0 ? 0 : AxleLine.reach(sizes[sizes.length - 1]);

        return FixedAxleLines.build(BendRoutes.of(graph, bend, reach), List.of(sizes));
    }

    /** A road east, a quarter turn to the south with radius 12 and a road south. */
    private TrackEdge quarterTurn() {
        TrackNode start = node(0, 0);
        TrackNode end = node(12, 12);

        straight(node(-60, 0), start);

        TrackEdge bend = bend(start, end, EAST, NORTH);

        straight(end, node(12, 72));

        return bend;
    }

    private static double distance(Line line, Vec3 place) {
        double nearest = Double.MAX_VALUE;

        for (int index = 0; index < line.x().length; index++) {
            nearest = Math.min(nearest, Math.hypot(line.x()[index] - place.x, line.z()[index] - place.z));
        }

        return nearest;
    }

    private static String oneBend() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();
        List<Line> lines = road.lines(bend, TRUCK, TRAILER);

        if (lines.size() != 2) {
            return lines.size() + " lines";
        }

        Vec3 middle = bend.getPosition(null, 0.5);
        double truck = distance(lines.get(0), middle);
        double trailer = distance(lines.get(1), middle);

        // inside is towards (0, 12)
        boolean isInside = lines.get(1).x()[lines.get(1).x().length / 2] < middle.x;

        return isInside && truck > 0.5 && trailer > truck + 0.5 && trailer < 5 ? null : truck + " and " + trailer + " inwards";
    }

    /** The bend of the trailer ponders, on a plate of 17 x 17. */
    private static String ponderBend() {
        BezierConnection bend = new BezierConnection(Couple.create(new BlockPos(4, 1, 12), new BlockPos(12, 1, 4)),
            Couple.create(new Vec3(5, 1, 12.5), new Vec3(12.5, 1, 5)), Couple.create(EAST, NORTH.scale(-1)),
            Couple.create(UP, UP), true, false, RoadTracks.DIRT_WHEEL_RUTS);

        FixedAxleLines.showInPonder(bend, List.of(5.0, 7.5), new AABB(0, 0, 0, 17, 1, 17));

        List<Line> lines = FixedAxleLines.of(bend).lines;
        boolean isOnPlate = lines.stream()
            .allMatch(line -> Arrays.stream(line.x()).allMatch(x -> x >= 0) && Arrays.stream(line.z()).allMatch(z -> z >= 0));
        boolean reachesEdges = lines.stream()
            .allMatch(line -> line.x()[0] < 0.2 && line.z()[line.z().length - 1] < 0.2);

        return lines.size() == 2 && isOnPlate && reachesEdges ? null
            : lines.size() + " lines, on the plate: " + isOnPlate + ", up to its edges: " + reachesEdges;
    }

    /** The road before the bend is at z 0 and the one after it at x 12. */
    private static String smoothStart() {
        FixedAxleCheck road = new FixedAxleCheck();
        double worst = 0;

        for (Line line : road.lines(road.quarterTurn(), TRUCK, TRAILER)) {
            worst = Math.max(worst, Math.abs(line.z()[0]));
            worst = Math.max(worst, Math.abs(line.x()[line.x().length - 1] - 12));
        }

        // half a pixel
        return worst < 1 / 32.0 ? null : "a step of " + worst;
    }

    private static String noSizes() {
        FixedAxleCheck road = new FixedAxleCheck();

        return road.lines(road.quarterTurn()).isEmpty() ? null : "has lines";
    }

    /** An S-bend with six blocks of straight road in it. */
    private static String twoBends() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackNode start = road.node(0, 0);
        TrackNode middleStart = road.node(12, 12);
        TrackNode middleEnd = road.node(12, 18);
        TrackNode end = road.node(24, 30);

        road.straight(road.node(-60, 0), start);

        TrackEdge first = road.bend(start, middleStart, EAST, NORTH);

        road.straight(middleStart, middleEnd);

        TrackEdge second = road.bend(middleEnd, end, new Vec3(0, 0, 1), WEST);

        road.straight(end, road.node(84, 30));

        double lastOfFirst = furthest(road.lines(first, TRAILER), 1);
        double firstOfSecond = -furthest(road.lines(second, TRAILER), -1);

        return lastOfFirst <= 15.2 && firstOfSecond >= 14.8 ? null
            : "the first reaches " + lastOfFirst + ", the second starts at " + firstOfSecond;
    }

    /** Two bends the same way: halfway between them the lines are still beside the road. */
    private static String uTurn() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackNode start = road.node(0, 0);
        TrackNode middleStart = road.node(12, 12);
        TrackNode middleEnd = road.node(12, 15.5);
        TrackNode end = road.node(0, 27.5);

        road.straight(road.node(-60, 0), start);

        TrackEdge first = road.bend(start, middleStart, EAST, NORTH);

        road.straight(middleStart, middleEnd);

        TrackEdge second = road.bend(middleEnd, end, new Vec3(0, 0, 1), EAST);

        road.straight(end, road.node(-60, 27.5));

        double lastOfFirst = furthest(road.lines(first, TRAILER), 1);
        double firstOfSecond = -furthest(road.lines(second, TRAILER), -1);

        return lastOfFirst >= firstOfSecond ? null : lastOfFirst + " and then " + firstOfSecond;
    }

    private static double furthest(List<Line> lines, int direction) {
        double furthest = Double.NEGATIVE_INFINITY;

        for (Line line : lines) {
            for (double z : line.z()) {
                furthest = Math.max(furthest, z * direction);
            }
        }

        return furthest;
    }

    private static String fork() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();
        int before = road.lines(bend, TRAILER).size();
        TrackNode fork = bend.node2;

        road.bend(fork, road.node(0, 24), new Vec3(0, 0, 1), EAST);

        int after = road.lines(bend, TRAILER).size();

        return before == 1 && after == 2 ? null : before + " and then " + after + " lines";
    }

    private static String forkOfBends() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge right = road.quarterTurn();
        TrackEdge left = road.bend(right.node1, road.node(12, -12), EAST, new Vec3(0, 0, 1));

        return road.lines(right, TRAILER).size() == 1 && road.lines(left, TRAILER).size() == 1 ? null
            : "other numbers of lines";
    }

    private Train truck(TrackEdge edge, double position) {
        List<CarriageBogey> bogeys = new ArrayList<>();

        for (boolean steering : new boolean[] {true, false}) {
            double middle = steering ? position : position - TRUCK;
            CompoundTag data = new CompoundTag();

            AxleAttributesData.write(data, AxleAttributes.DEFAULT.withSteering(steering));
            bogeys.add(new CarriageBogey(TruckBogeys.TRUCK_BOGEY.get(), false, data,
                new TravellingPoint(edge.node1, edge.node2, edge, middle + 1, false),
                new TravellingPoint(edge.node1, edge.node2, edge, middle - 1, false)));
        }

        for (CarriageBogey bogey : bogeys) {
            bogey.bogeyData.putString("BogeyStyle", TruckBogeyStyles.TRUCK.id.toString());
        }

        Carriage carriage = new Carriage(bogeys.get(0), bogeys.get(1), (int) TRUCK);

        return new Train(UUID.randomUUID(), UUID.randomUUID(), graph, List.of(carriage), List.of(), false, 0);
    }

    private static void travel(Train train, TrackGraph graph, double step, TravellingPoint.ITrackSelector way) {
        Carriage carriage = train.carriages.getFirst();

        for (CarriageBogey bogey : List.of(carriage.leadingBogey(), carriage.trailingBogey())) {
            for (TravellingPoint point : List.of(bogey.leading(), bogey.trailing())) {
                point.travel(graph, step, way);
            }
        }
    }

    private static String drive(double step) {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();
        List<Line> lines = road.lines(bend, TRUCK);
        boolean forwards = step > 0;
        TrackEdge start = forwards ? road.graph.getConnectionsFrom(bend.node1).values().stream()
            .filter(edge -> !edge.isTurn()).findFirst().orElseThrow() : road.graph.getConnectionsFrom(bend.node2).values()
            .stream().filter(edge -> !edge.isTurn()).findFirst().orElseThrow();
        TrackEdge own = forwards ? road.graph.getConnectionsFrom(start.node2).get(start.node1) : start;
        Train train = road.truck(own, 30);
        CarriageBogey fixed = train.carriages.getFirst().trailingBogey();
        FixedAxleRoad axle = ((FixedAxleRoad.Holder) fixed).createTrucksAndStuff$fixedAxleRoad();
        double worst = 0;
        double furthest = 0;

        for (int tick = 0; tick < 800; tick++) {
            travel(train, road.graph, step, new TravellingPoint().follow(new TravellingPoint()));

            Vec3 shift = axle.shift(fixed, TRUCK, tick);
            Vec3 place = fixed.getAnchorPosition().add(shift);

            furthest = Math.max(furthest, shift.length());

            if (shift.length() > 0.3) {
                worst = Math.max(worst, distance(lines.getFirst(), place));
            }
        }

        // a sample lies at most half an eighth of a block away
        return furthest > 0.5 && worst < 0.08 ? null : worst + " beside its ruts, " + furthest + " inwards";
    }

    /** Straight on is assumed at the fork, and the truck takes the bend. */
    private static String turnOff() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();

        road.straight(bend.node1, road.node(60, 0));

        TrackEdge start = road.graph.getConnectionsFrom(bend.node1).values().stream()
            .filter(edge -> !edge.isTurn() && edge.node2.getLocation().getX() < 0).findFirst().orElseThrow();
        Train train = road.truck(road.graph.getConnectionsFrom(start.node2).get(start.node1), 40);
        CarriageBogey fixed = train.carriages.getFirst().trailingBogey();
        FixedAxleRoad axle = ((FixedAxleRoad.Holder) fixed).createTrucksAndStuff$fixedAxleRoad();
        Vec3 last = null;
        double worst = 0;
        double furthest = 0;

        for (int tick = 0; tick < 500; tick++) {
            travel(train, road.graph, 0.1, (graph, ways) -> ways.getSecond().stream()
                .filter(way -> way.getValue().isTurn()).findFirst().orElse(ways.getSecond().getFirst()));

            Vec3 shift = axle.shift(fixed, TRUCK, tick);

            worst = last == null ? 0 : Math.max(worst, shift.distanceTo(last));
            furthest = Math.max(furthest, shift.length());
            last = shift;
        }

        return worst <= 0.16 && furthest > 0.5 ? null : "jumps " + worst + ", " + furthest + " inwards";
    }

    private static String sizes() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();
        Train train = road.truck(road.graph.getConnectionsFrom(bend.node2).values().stream()
            .filter(edge -> !edge.isTurn()).findFirst().orElseThrow(), 30);
        Carriage carriage = train.carriages.getFirst();

        return TrackSizes.of(carriage.leadingBogey()).isEmpty()
            && TrackSizes.of(carriage.trailingBogey()).orElse(0) == TRUCK ? null : "other sizes";
    }

    private static String forkHeights() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge right = road.quarterTurn();
        TrackEdge left = road.bend(right.node1, road.node(12, -12), EAST, new Vec3(0, 0, 1));
        // a second exit a little further on
        TrackNode further = road.node(4, 0);

        road.straight(right.node1, further);

        TrackEdge second = road.bend(further, road.node(16, 12), EAST, NORTH);
        List<RutLayers.Ruts> placed = new ArrayList<>();

        for (TrackEdge bend : List.of(right, left, second)) {
            placed.addAll(FixedAxleLines.place(bend.getTurn(), road.lines(bend, TRUCK, TRAILER), placed));
        }

        long layers = placed.stream().mapToInt(RutLayers.Ruts::layer).distinct().count();

        // all three bends start together
        return layers >= 6 && layers <= 12 ? null : layers + " layers for " + placed.size() + " ruts";
    }

    /** The trailer's axle is 8 blocks behind a saddle above the truck's own fixed axle. */
    private static String pulledTrailer() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();
        Route route = BendRoutes.of(road.graph, bend, AxleLine.reach(TRAILER)).getFirst();
        RoadLine line = RoadLine.of(route.edges());
        double size = TrackSize.rounded(TrackSize.trailer(TRUCK, 0, 8));
        double bendStart = line.startOf(route.bendIndex());
        double worst = 0;

        for (double distance = bendStart - 10; distance < bendStart + 35; distance += 0.25) {
            double[] saddle = line.axlePlace(distance, TRUCK);
            double[] onLine = line.axlePlace(distance - 8, size);
            double[] axle = TrailerHitch.pulledAxle(new double[] {saddle[0], Y, saddle[1]},
                new double[] {onLine[0], Y, onLine[1]}, 8);
            double beside = Double.MAX_VALUE;

            for (double along = distance - 14; along < distance - 2; along += 0.02) {
                double[] rut = line.axlePlace(along, size);

                beside = Math.min(beside, Math.hypot(axle[0] - rut[0], axle[2] - rut[1]));
            }

            worst = Math.max(worst, beside);
        }

        return worst < 0.25 ? null : worst + " beside its ruts";
    }

    /**
     * A U-turn over a hill two blocks high. The trailer's axle is 8 blocks behind a saddle above the truck's own fixed
     * axle, and has to stand as high as the ruts of its line there.
     */
    private static String trailerOnSlope() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackNode start = road.node(0, 0);
        TrackNode topStart = road.node(7.5, Y + 2, 7.5);
        TrackNode topEnd = road.node(7.5, Y + 2, 8.5);
        TrackNode end = road.node(0, 16);

        road.straight(road.node(-60, 0), start);

        TrackEdge up = road.bend(start, topStart, EAST, NORTH);

        road.straight(topStart, topEnd);

        TrackEdge down = road.bend(topEnd, end, SOUTH, EAST);

        road.straight(end, road.node(-60, 16));

        double size = TrackSize.rounded(TrackSize.trailer(TRUCK, 0, 8));
        RoadLine line = RoadLine.of(BendRoutes.of(road.graph, up, AxleLine.reach(size) + 20).getFirst().edges());
        double worst = 0;

        for (TrackEdge bend : List.of(up, down)) {
            int edgeIndex = bend == up ? 1 : 3;

            for (double position = 1.5; position < bend.getLength() - 1.5; position += 0.25) {
                CarriageBogey trailer = new CarriageBogey(TruckBogeys.TRUCK_BOGEY.get(), false, new CompoundTag(),
                    new TravellingPoint(bend.node1, bend.node2, bend, position + 1, false),
                    new TravellingPoint(bend.node1, bend.node2, bend, position - 1, false));

                new Train(UUID.randomUUID(), UUID.randomUUID(), road.graph, List.of(new Carriage(trailer, null, 0)),
                    List.of(), false, 0);

                FixedAxleRoad axleRoad = ((FixedAxleRoad.Holder) trailer).createTrucksAndStuff$fixedAxleRoad();
                Vec3 onRoad = trailer.getAnchorPosition();
                Vec3 onLine = onRoad.add(axleRoad.shift(trailer, size, 0));
                double own = line.distanceAt(edgeIndex, position / bend.getLength());
                double[] roadSaddle = line.line.point(own + 8);
                double length = Math.hypot(roadSaddle[0] - onRoad.x, roadSaddle[1] - onRoad.z);
                double[] saddle = line.axlePlace(own + 8, TRUCK);
                double[] axle = TrailerHitch.pulledAxle(new double[] {saddle[0], onRoad.y, saddle[1]},
                    new double[] {onLine.x, onRoad.y, onLine.z}, length);
                double height = onRoad.y - 1 + axleRoad.slideTo(new Vec3(axle[0], axle[1], axle[2]));
                double nearest = Double.MAX_VALUE;
                double rutHeight = 0;

                for (double along = own - 6; along < own + 6; along += 0.05) {
                    double[] rut = line.axlePlace(along, size);
                    double distance = Math.hypot(axle[0] - rut[0], axle[2] - rut[1]);

                    if (distance < nearest) {
                        nearest = distance;
                        rutHeight = line.heightAt(along);
                    }
                }

                worst = Math.max(worst, Math.abs(height - rutHeight));
            }
        }

        // the ruts follow the smooth curve here, the truck its steps of half a block
        return worst < 0.6 ? null : worst + " above or below its ruts";
    }

    /** A bend with a block of road on both sides and nothing after that. */
    private static String deadEnd() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackNode start = road.node(0, 0);
        TrackNode end = road.node(12, 12);

        road.straight(road.node(-1, 0), start);

        TrackEdge bend = road.bend(start, end, EAST, NORTH);

        road.straight(end, road.node(12, 13));

        for (Line line : road.lines(bend, TRUCK, TRAILER)) {
            for (int index = 0; index < line.x().length; index++) {
                if (line.x()[index] < -1.2 || line.z()[index] > 13.2) {
                    return "a rut at " + line.x()[index] + ", " + line.z()[index];
                }
            }
        }

        return null;
    }

    private static String roadGone() {
        FixedAxleCheck road = new FixedAxleCheck();
        TrackEdge bend = road.quarterTurn();
        Train train = road.truck(bend, 12);
        CarriageBogey fixed = train.carriages.getFirst().trailingBogey();
        Vec3 before = FixedAxleRoad.shiftOf(fixed, Level.OVERWORLD, 0);

        train.graph = null;
        train.derailed = true;

        Vec3 after = FixedAxleRoad.shiftOf(fixed, Level.OVERWORLD, 1);

        return before.length() > 0.5 && after.equals(before) ? null : before + " and then " + after;
    }
}
