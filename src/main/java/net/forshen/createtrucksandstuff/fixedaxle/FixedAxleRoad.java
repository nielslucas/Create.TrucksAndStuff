package net.forshen.createtrucksandstuff.fixedaxle;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Map.Entry;
import java.util.OptionalDouble;
import net.createmod.catnip.data.Pair;
import net.forshen.createtrucksandstuff.bogey.RoadEnd;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps one driving bogey on the line of its track size: how far it stands beside the road, worked out once per place.
 * At a junction it knows the way the truck took; past the truck's front it guesses straight on.
 */
public final class FixedAxleRoad {
    private static final int REMEMBERED_STRETCHES = 32;
    /** How fast it slides to its line, in blocks per tick, when a guess was wrong; faster while it drives. */
    private static final double SLOWEST_SLIDE = 0.05;
    private static final int SEARCH_STEPS = 10;
    /** As a share of its size; an axle that is further off is on its way to another road. */
    private static final double FURTHEST_SLIDE = 0.5;
    private static final double NEARBY = 0.1;
    private static final double SMALLEST_DISTANCE = 0.001;

    private final Deque<Stretch> drivenStretches = new ArrayDeque<>();
    private long lastTick = Long.MIN_VALUE;
    private @Nullable Vec3 lastPlace;
    private @Nullable Vec3 place;
    private Vec3 lastShift = Vec3.ZERO;
    private Vec3 shift = Vec3.ZERO;
    /** The road around the bogey, where it is on it and its size; null for a bogey that stays on the road. */
    private @Nullable RoadLine road;
    private double ownDistance;
    private double size;
    /** How far along the road from its own place the axle really stands, forwards is positive. */
    private double slide;

    /** Gives access to what is kept with each of Create's bogeys. */
    public interface Holder {
        FixedAxleRoad createTrucksAndStuff$fixedAxleRoad();
    }

    /** The road between two nodes, whichever way it is driven. */
    private record Stretch(TrackNode from, TrackNode to) {
        static Stretch of(TrackEdge edge) {
            return new Stretch(edge.node1, edge.node2);
        }

        static Stretch of(TravellingPoint point) {
            return new Stretch(point.node1, point.node2);
        }

        boolean joins(Stretch other) {
            return from == other.from && to == other.to || from == other.to && to == other.from;
        }
    }

    /** From the bogey's place on the road to its place on its line; nothing for a bogey that stays on the road. */
    public static Vec3 shiftOf(CarriageBogey bogey, Level level) {
        return shiftOf(bogey, level.dimension(), level.getGameTime());
    }

    public static Vec3 shiftOf(CarriageBogey bogey, ResourceKey<Level> dimension, long tick) {
        FixedAxleRoad axle = ((Holder) bogey).createTrucksAndStuff$fixedAxleRoad();
        Train train = bogey.carriage.train;

        // also for a moment when the road under a parked truck changes: it must not hop to the road and back
        if (train.derailed || train.graph == null || bogey.leading().edge == null || bogey.trailing().edge == null) {
            return axle.shift;
        }

        OptionalDouble size = dimension.equals(bogey.getDimension()) ? TrackSizes.of(bogey) : OptionalDouble.empty();

        if (size.isEmpty()) {
            axle.road = null;
            axle.slide = 0;
        }

        return size.isEmpty() ? Vec3.ZERO : axle.shift(bogey, size.getAsDouble(), tick);
    }

    /** The same within a tick as long as the bogey does not move. */
    public Vec3 shift(CarriageBogey bogey, double size, long tick) {
        Vec3 now = bogey.getAnchorPosition();

        if (tick != lastTick) {
            lastTick = tick;
            lastPlace = place;
            lastShift = shift;
        } else if (now.equals(place)) {
            return shift;
        }

        remember(bogey.leading());

        Vec3 target = target(bogey, size, now);

        place = now;
        shift = lastPlace == null ? target : slide(lastShift, target, SLOWEST_SLIDE + lastPlace.distanceTo(now));

        return shift;
    }

    /**
     * A trailer keeps its length, so where it cuts a corner its axle stands further back on its line than on the road.
     * Gives how much higher the road is there.
     *
     * @param axle where the axle stands, seen from above
     */
    public double slideTo(Vec3 axle) {
        slide = 0;

        if (road == null) {
            return 0;
        }

        for (int step = 0; step < SEARCH_STEPS; step++) {
            double distance = ownDistance + slide;
            double[] place = road.axlePlace(distance, size);
            double[] ahead = road.axlePlace(distance + NEARBY, size);
            double aheadX = ahead[0] - place[0];
            double aheadZ = ahead[1] - place[1];
            double length = Math.hypot(aheadX, aheadZ);

            // past the end of the road there is no way ahead
            if (length < SMALLEST_DISTANCE) {
                break;
            }

            double missing = ((axle.x - place[0]) * aheadX + (axle.z - place[1]) * aheadZ) / length;

            slide = Math.clamp(slide + missing, -FURTHEST_SLIDE * size, FURTHEST_SLIDE * size);

            if (Math.abs(missing) < SMALLEST_DISTANCE) {
                break;
            }
        }

        return rise(1) / 2 + rise(-1) / 2;
    }

    /** For a bogey that is not pulled along by another carriage. */
    public void stayOnOwnPlace() {
        slide = 0;
    }

    /** How much higher the road is a few blocks ahead of where the axle really stands than that far ahead of its own place. */
    public double rise(double blocksAhead) {
        if (road == null || slide == 0) {
            return 0;
        }

        double distance = ownDistance + blocksAhead;

        return road.drivenHeightAt(distance + slide) - road.drivenHeightAt(distance);
    }

    private static Vec3 slide(Vec3 from, Vec3 to, double furthest) {
        Vec3 way = to.subtract(from);
        double distance = way.length();

        return distance <= furthest ? to : from.add(way.scale(furthest / distance));
    }

    private Vec3 target(CarriageBogey bogey, double trackSize, Vec3 now) {
        TrackGraph graph = bogey.carriage.train.graph;
        TravellingPoint point = bogey.leading();
        TrackEdge backwards = RoadLine.reversed(graph, point.edge);

        if (backwards == null) {
            return shift;
        }

        double halfSpacing = point.getPosition(graph).distanceTo(now);
        double reach = AxleLine.reach(trackSize) + halfSpacing;
        List<TrackEdge> edges = new ArrayList<>();

        for (TrackEdge edge : RoadLine.follow(graph, backwards, reach, choice(bogey, false)).reversed()) {
            TrackEdge forwards = RoadLine.reversed(graph, edge);

            if (forwards == null) {
                return shift;
            }

            edges.add(forwards);
        }

        int ownIndex = edges.size();

        edges.add(point.edge);
        edges.addAll(RoadLine.follow(graph, point.edge, reach, choice(bogey, true)));

        road = RoadLine.of(edges);
        size = trackSize;

        double share = point.position / point.edge.getLength();

        ownDistance = road.distanceAt(ownIndex, share) - halfSpacing;

        double[] onLine = road.axlePlace(ownDistance, size);

        return new Vec3(onLine[0] - now.x, 0, onLine[1] - now.z);
    }

    private void remember(TravellingPoint point) {
        Stretch entered = Stretch.of(point);

        if (!drivenStretches.isEmpty() && drivenStretches.getFirst().joins(entered)) {
            return;
        }

        drivenStretches.addFirst(entered);

        if (drivenStretches.size() > REMEMBERED_STRETCHES) {
            drivenStretches.removeLast();
        }
    }

    private RoadLine.Choice choice(CarriageBogey bogey, boolean forward) {
        TrackGraph graph = bogey.carriage.train.graph;
        List<CarriageBogey> others = bogeysBeyond(bogey, forward);
        List<Stretch> occupied = new ArrayList<>();

        for (CarriageBogey other : others) {
            occupied.add(Stretch.of(other.leading()));
            occupied.add(Stretch.of(other.trailing()));
        }

        return (from, ways) -> {
            // behind the last one it drove over there is nothing left to follow
            while (!others.isEmpty() && Stretch.of(farPoint(others.getFirst(), forward)).joins(Stretch.of(from))) {
                others.removeFirst();
            }

            Entry<TrackNode, TrackEdge> way = firstOf(occupied, ways);

            if (way == null && !others.isEmpty()) {
                way = towards(others.getFirst().leading(), graph, forward, ways);
            }

            if (way == null) {
                way = firstOf(drivenStretches, ways);
            }

            return way == null ? RoadEnd.straightest(from, true, ways) : way;
        };
    }

    private static @Nullable Entry<TrackNode, TrackEdge> towards(TravellingPoint point, TrackGraph graph,
        boolean forward, List<Entry<TrackNode, TrackEdge>> ways) {
        MutableBoolean found = new MutableBoolean();
        Entry<TrackNode, TrackEdge> way =
            new TravellingPoint().follow(point, found::setValue).apply(graph, Pair.of(forward, ways));

        return found.isTrue() ? way : null;
    }

    private static @Nullable Entry<TrackNode, TrackEdge> firstOf(Iterable<Stretch> stretches,
        List<Entry<TrackNode, TrackEdge>> ways) {
        for (Stretch stretch : stretches) {
            for (Entry<TrackNode, TrackEdge> way : ways) {
                if (stretch.joins(Stretch.of(way.getValue()))) {
                    return way;
                }
            }
        }

        return null;
    }

    private static TravellingPoint farPoint(CarriageBogey bogey, boolean forward) {
        return forward ? bogey.leading() : bogey.trailing();
    }

    /** The truck's other bogeys on one side of this one, nearest first. */
    private static List<CarriageBogey> bogeysBeyond(CarriageBogey bogey, boolean forward) {
        List<CarriageBogey> bogeys = new ArrayList<>();

        for (Carriage carriage : bogey.carriage.train.carriages) {
            bogeys.add(carriage.leadingBogey());

            if (carriage.isOnTwoBogeys()) {
                bogeys.add(carriage.trailingBogey());
            }
        }

        int own = bogeys.indexOf(bogey);
        List<CarriageBogey> beyond =
            new ArrayList<>(forward ? bogeys.subList(0, own) : bogeys.subList(own + 1, bogeys.size()));

        if (forward) {
            Collections.reverse(beyond);
        }

        beyond.removeIf(other -> other.leading().edge == null || other.trailing().edge == null);

        return beyond;
    }
}
