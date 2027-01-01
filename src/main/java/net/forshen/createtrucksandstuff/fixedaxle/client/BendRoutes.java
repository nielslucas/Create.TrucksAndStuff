package net.forshen.createtrucksandstuff.fixedaxle.client;

import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.graph.TrackNodeLocation;
import com.simibubi.create.content.trains.track.BezierConnection;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import net.forshen.createtrucksandstuff.bogey.RoadEnd;
import net.forshen.createtrucksandstuff.fixedaxle.RoadLine;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** The ways trucks can drive through a bend, with the road before and after it. */
public final class BendRoutes {
    private static final int MOST_ROUTES = 4;

    /** A bend by its two ends, the same from both sides. */
    private record Ends(BlockPos first, BlockPos second) implements Comparable<Ends> {
        static Ends of(TrackEdge edge) {
            BlockPos start = edge.getTurn().bePositions.getFirst();
            BlockPos end = edge.getTurn().bePositions.getSecond();

            return start.compareTo(end) <= 0 ? new Ends(start, end) : new Ends(end, start);
        }

        @Override
        public int compareTo(Ends other) {
            int byFirst = first.compareTo(other.first);

            return byFirst == 0 ? second.compareTo(other.second) : byFirst;
        }
    }

    /** One way through a bend. The edges follow each other; the one at {@code bendIndex} is the bend itself. */
    public record Route(List<TrackEdge> edges, int bendIndex) {
        /** The nodes it passes: the same road as long as these are the same. */
        List<TrackNode> nodes() {
            List<TrackNode> nodes = new ArrayList<>();

            nodes.add(edges.getFirst().node1);
            edges.forEach(edge -> nodes.add(edge.node2));

            return nodes;
        }

        /** How much of the straight road before the bend is its own: up to halfway to the bend before it. */
        double ownBefore(RoadLine road) {
            for (int index = bendIndex - 1; index >= 0; index--) {
                if (edges.get(index).isTurn()) {
                    return (road.startOf(bendIndex) - road.startOf(index + 1)) / 2;
                }
            }

            return Double.MAX_VALUE;
        }

        double ownAfter(RoadLine road) {
            for (int index = bendIndex + 1; index < edges.size(); index++) {
                if (edges.get(index).isTurn()) {
                    return (road.startOf(index) - road.startOf(bendIndex + 1)) / 2;
                }
            }

            return Double.MAX_VALUE;
        }
    }

    private BendRoutes() {
    }

    /** The bend as a part of this road network; null when it is not on it. */
    public static @Nullable TrackEdge find(TrackGraph graph, BezierConnection bend, ResourceKey<Level> dimension) {
        TrackNodeLocation start = new TrackNodeLocation(bend.starts.getFirst()).in(dimension);

        start.yOffsetPixels = bend.yOffsetAt(bend.starts.getFirst());

        TrackNode node = graph.locateNode(start);

        if (node == null) {
            return null;
        }

        for (TrackEdge edge : graph.getConnectionsFrom(node).values()) {
            if (edge.isTurn() && edge.getTurn().bePositions.equals(bend.bePositions)) {
                return edge;
            }
        }

        return null;
    }

    /** How many of the bends around this one, whose lines can lie over its own, come before it. */
    public static int rank(TrackGraph graph, TrackEdge bend, double reach) {
        Map<TrackNode, Double> reached = new HashMap<>();
        Deque<TrackNode> open = new ArrayDeque<>(List.of(bend.node1, bend.node2));
        Set<Ends> before = new HashSet<>();

        open.forEach(node -> reached.put(node, 2 * reach));

        while (!open.isEmpty()) {
            TrackNode node = open.removeFirst();

            for (TrackEdge edge : graph.getConnectionsFrom(node).values()) {
                double left = reached.get(node) - edge.getLength();

                if (edge.isTurn() && Ends.of(edge).compareTo(Ends.of(bend)) < 0) {
                    before.add(Ends.of(edge));
                }

                if (left > reached.getOrDefault(edge.node2, 0.0) && !edge.isInterDimensional()) {
                    reached.put(edge.node2, left);
                    open.addLast(edge.node2);
                }
            }
        }

        return before.size();
    }

    /**
     * @param reach how far lines go past the bend; the road counts twice as far, but only a fork within reach gives
     *     another way
     */
    public static List<Route> of(TrackGraph graph, TrackEdge bend, double reach) {
        TrackEdge backwards = RoadLine.reversed(graph, bend);

        if (backwards == null) {
            return List.of();
        }

        List<List<TrackEdge>> before = ways(graph, backwards, reach);
        List<List<TrackEdge>> after = ways(graph, bend, reach);
        List<Route> routes = new ArrayList<>();

        // the first ways on both sides first
        for (int sum = 0; sum < before.size() + after.size() - 1; sum++) {
            for (int index = Math.max(0, sum - after.size() + 1); index <= Math.min(sum, before.size() - 1); index++) {
                Route route = route(graph, before.get(index), bend, after.get(sum - index));

                if (route != null && routes.size() < MOST_ROUTES) {
                    routes.add(route);
                }
            }
        }

        return routes;
    }

    private static @Nullable Route route(TrackGraph graph, List<TrackEdge> before, TrackEdge bend,
        List<TrackEdge> after) {
        List<TrackEdge> edges = new ArrayList<>();

        for (TrackEdge edge : before.reversed()) {
            TrackEdge forwards = RoadLine.reversed(graph, edge);

            if (forwards == null) {
                return null;
            }

            edges.add(forwards);
        }

        edges.add(bend);
        edges.addAll(after);

        return new Route(edges, before.size());
    }

    /** Every way on from an edge, as rows of edges; at least one, which can be empty. */
    private static List<List<TrackEdge>> ways(TrackGraph graph, TrackEdge from, double reach) {
        List<List<TrackEdge>> ways = new ArrayList<>();

        addWays(graph, from, 2 * reach, reach, List.of(), ways);

        return ways;
    }

    private static void addWays(TrackGraph graph, TrackEdge from, double left, double reach, List<TrackEdge> driven,
        List<List<TrackEdge>> ways) {
        List<Entry<TrackNode, TrackEdge>> next = left > 0 ? RoadLine.waysAfter(graph, from) : List.of();

        if (ways.size() >= MOST_ROUTES) {
            return;
        }

        if (next.isEmpty()) {
            ways.add(driven);

            return;
        }

        boolean isFar = left < reach;

        for (Entry<TrackNode, TrackEdge> way : isFar ? List.of(RoadEnd.straightest(from, true, next)) : next) {
            List<TrackEdge> longer = new ArrayList<>(driven);

            longer.add(way.getValue());
            addWays(graph, way.getValue(), left - way.getValue().getLength(), reach, longer, ways);
        }
    }
}
