package net.forshen.createtrucksandstuff.fixedaxle;

import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackGraph;
import com.simibubi.create.content.trains.graph.TrackNode;
import com.simibubi.create.content.trains.track.BezierConnection;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import net.forshen.createtrucksandstuff.track.mesh.RailLine;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The middle of the road along a row of track edges, seen from above. Driving and drawing the ruts both use it, so both
 * average the very same points. Past its ends it goes on straight.
 */
public final class RoadLine {
    private static final int SAMPLES_PER_BLOCK = 8;

    public final RailLine line;
    /** The distance along the line at which each edge starts, and the whole length at the end. */
    private final double[] edgeStarts;
    /** Per sample its distance along the line and its height. */
    private final double[] distances;
    private final double[] heights;
    private final List<TrackEdge> edges;

    private RoadLine(RailLine line, double[] edgeStarts, double[] distances, double[] heights,
        List<TrackEdge> edges) {
        this.line = line;
        this.edgeStarts = edgeStarts;
        this.distances = distances;
        this.heights = heights;
        this.edges = edges;
    }

    /** Chooses where to go on after an edge; only asked when there is more than one way. */
    @FunctionalInterface
    public interface Choice {
        Entry<TrackNode, TrackEdge> next(TrackEdge from, List<Entry<TrackNode, TrackEdge>> ways);
    }

    /** @param edges each one starting where the one before it ends */
    public static RoadLine of(List<TrackEdge> edges) {
        List<Vec3> points = new ArrayList<>();
        int[] firstPoints = new int[edges.size() + 1];

        for (int index = 0; index < edges.size(); index++) {
            firstPoints[index] = Math.max(0, points.size() - 1);
            addPoints(points, edges.get(index));
        }

        firstPoints[edges.size()] = points.size() - 1;

        double[] x = new double[points.size()];
        double[] z = new double[points.size()];
        double[] heights = new double[points.size()];
        double[] distances = new double[points.size()];

        for (int index = 0; index < points.size(); index++) {
            x[index] = points.get(index).x;
            z[index] = points.get(index).z;
            heights[index] = points.get(index).y;
            distances[index] = index == 0 ? 0
                : distances[index - 1] + Math.hypot(x[index] - x[index - 1], z[index] - z[index - 1]);
        }

        double[] edgeStarts = new double[firstPoints.length];

        for (int index = 0; index < firstPoints.length; index++) {
            edgeStarts[index] = distances[firstPoints[index]];
        }

        return new RoadLine(RailLine.of(x, z), edgeStarts, distances, heights, List.copyOf(edges));
    }

    /** The edges that follow on an edge, as far as the distance reaches; a portal ends the road. */
    public static List<TrackEdge> follow(TrackGraph graph, TrackEdge start, double distance, Choice choice) {
        List<TrackEdge> edges = new ArrayList<>();
        TrackEdge last = start;
        double left = distance;

        while (left > 0) {
            List<Entry<TrackNode, TrackEdge>> ways = waysAfter(graph, last);

            if (ways.isEmpty()) {
                break;
            }

            last = ways.size() == 1 ? ways.getFirst().getValue() : choice.next(last, ways).getValue();
            edges.add(last);
            left -= last.getLength();
        }

        return edges;
    }

    public static List<Entry<TrackNode, TrackEdge>> waysAfter(TrackGraph graph, TrackEdge edge) {
        List<Entry<TrackNode, TrackEdge>> ways = new ArrayList<>();
        Map<TrackNode, TrackEdge> connections = graph.getConnectionsFrom(edge.node2);

        if (connections == null) {
            return ways;
        }

        for (Entry<TrackNode, TrackEdge> way : connections.entrySet()) {
            if (way.getKey() != edge.node1 && !way.getValue().isInterDimensional() && edge.canTravelTo(way.getValue())) {
                ways.add(way);
            }
        }

        return ways;
    }

    /** The same road driven the other way; null when the graph just changed. */
    public static @Nullable TrackEdge reversed(TrackGraph graph, TrackEdge edge) {
        Map<TrackNode, TrackEdge> connections = graph.getConnectionsFrom(edge.node2);

        return connections == null ? null : connections.get(edge.node1);
    }

    public double startOf(int edgeIndex) {
        return edgeStarts[edgeIndex];
    }

    /** The distance along the line of a place on an edge, as Create counts it: a share of the edge from 0 to 1. */
    public double distanceAt(int edgeIndex, double share) {
        int first = sampleAt(edgeStarts[edgeIndex]);
        int last = sampleAt(edgeStarts[edgeIndex + 1]);
        double sample = first + Math.clamp(share, 0, 1) * (last - first);
        int lower = Math.min((int) sample, distances.length - 2);

        return distances[lower] + (distances[lower + 1] - distances[lower]) * (sample - lower);
    }

    /** The height of the road, without the steps of a slope. */
    public double heightAt(double distance) {
        int after = Math.clamp(sampleAt(distance), 1, distances.length - 1);
        double stretch = distances[after] - distances[after - 1];
        double share = stretch == 0 ? 0 : Math.clamp((distance - distances[after - 1]) / stretch, 0, 1);

        return heights[after - 1] + (heights[after] - heights[after - 1]) * share;
    }

    /** The height a wheel drives at: on a slope with its steps. */
    public double drivenHeightAt(double distance) {
        int index = edges.size() - 1;

        while (index > 0 && distance < edgeStarts[index]) {
            index--;
        }

        BezierConnection turn = edges.get(index).getTurn();

        if (turn == null || distance < edgeStarts[index] || distance > edgeStarts[index + 1]) {
            return heightAt(distance);
        }

        int first = sampleAt(edgeStarts[index]);
        int last = sampleAt(edgeStarts[index + 1]);
        int after = Math.clamp(sampleAt(distance), first + 1, last);
        double stretch = distances[after] - distances[after - 1];
        double part = stretch == 0 ? 0 : (distance - distances[after - 1]) / stretch;

        return turn.getPosition((after - 1 - first + part) / (last - first)).y;
    }

    /** Where an axle of this size runs when its own place on the road is at a distance along the line. */
    public double[] axlePlace(double distance, double size) {
        return AxleLine.place(offset -> line.point(distance + offset), size);
    }

    /** The first sample at or past a distance. */
    private int sampleAt(double distance) {
        int lowest = 0;
        int highest = distances.length - 1;

        while (lowest < highest) {
            int middle = (lowest + highest) >>> 1;

            if (distances[middle] >= distance) {
                highest = middle;
                continue;
            }

            lowest = middle + 1;
        }

        return lowest;
    }

    private static void addPoints(List<Vec3> points, TrackEdge edge) {
        BezierConnection turn = edge.getTurn();

        if (points.isEmpty()) {
            points.add(turn == null ? edge.node1.getLocation().getLocation() : RoadSlopes.smoothPosition(turn, 0));
        }

        if (turn == null) {
            points.add(edge.node2.getLocation().getLocation());

            return;
        }

        int samples = Math.max(SAMPLES_PER_BLOCK, (int) Math.ceil(turn.getLength() * SAMPLES_PER_BLOCK));

        for (int sample = 1; sample <= samples; sample++) {
            points.add(RoadSlopes.smoothPosition(turn, sample / (double) samples));
        }
    }
}
