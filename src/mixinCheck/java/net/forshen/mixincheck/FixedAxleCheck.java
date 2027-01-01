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
import net.forshen.createtrucksandstuff.fixedaxle.TrackSizes;
import net.forshen.createtrucksandstuff.fixedaxle.client.BendRoutes;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines.Line;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** Drives a truck over Create's own track graph and holds it against the ruts that are drawn for it. */
final class FixedAxleCheck {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 WEST = new Vec3(-1, 0, 0);
    private static final Vec3 NORTH = new Vec3(0, 0, -1);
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
            result("no sizes, no lines", FixedAxleCheck::noSizes),
            result("the straight road between two bends is shared", FixedAxleCheck::twoBends),
            result("a fork behind the bend gives both ways a line", FixedAxleCheck::fork),
            result("two bends at one fork each have lines", FixedAxleCheck::forkOfBends),
            result("a fixed axle drives on its ruts", () -> drive(0.1)),
            result("a fixed axle drives on its ruts in reverse", () -> drive(-0.1)),
            result("a truck that turns off does not jump", FixedAxleCheck::turnOff),
            result("only the fixed axle of a truck has a size", FixedAxleCheck::sizes));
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
        TrackNode node = new TrackNode(new TrackNodeLocation(x, Y, z).in(Level.OVERWORLD), ++nodeCount, UP);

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
}
