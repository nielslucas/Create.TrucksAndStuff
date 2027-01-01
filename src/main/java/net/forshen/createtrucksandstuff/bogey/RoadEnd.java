package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.entity.TravellingPoint.ITrackSelector;
import com.simibubi.create.content.trains.graph.TrackEdge;
import com.simibubi.create.content.trains.graph.TrackNode;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Map.Entry;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jetbrains.annotations.Nullable;

/**
 * The road past the front or the rear point of a bogey, where its outer axles stand. Picks the branch at a junction
 * there: towards the next bogey of the truck, else where this bogey was before, else straight on. The last one is a
 * guess, and {@link #follow} tells when the bogey itself took another branch.
 */
public final class RoadEnd {
    /** Roads are cut into short stretches; this many reach past the outermost axle. */
    private static final int REMEMBERED_STRETCHES = 8;

    private final Deque<Stretch> drivenStretches = new ArrayDeque<>();
    /** The branch chosen at the junction nearest to the bogey; null when there is no junction under the outer axles. */
    @Nullable
    private Stretch chosenBranch;

    /** The road between two nodes, whichever way it is driven. */
    private record Stretch(TrackNode from, TrackNode to) {
        boolean joins(TrackNode first, TrackNode second) {
            return from == first && to == second || from == second && to == first;
        }

        boolean touches(TrackNode node) {
            return from == node || to == node;
        }
    }

    /** Takes in where the bogey's own point is this tick. True when it turned onto another branch than was chosen. */
    boolean follow(TravellingPoint point) {
        Stretch branch = chosenBranch;
        Stretch driven = drivenStretches.peekFirst();

        chosenBranch = null;

        if (driven != null && driven.joins(point.node1, point.node2)) {
            return false;
        }

        Stretch entered = new Stretch(point.node1, point.node2);

        drivenStretches.addFirst(entered);

        if (drivenStretches.size() > REMEMBERED_STRETCHES) {
            drivenStretches.removeLast();
        }

        return driven != null && branch != null && driven.touches(branch.from) && entered.touches(branch.from)
            && !entered.touches(branch.to);
    }

    /** Chooses the branches for a point that travels from the bogey's own point past this end. */
    ITrackSelector selector(TravellingPoint travelling, @Nullable TravellingPoint nextBogey) {
        return (graph, choice) -> {
            boolean forward = choice.getFirst();
            List<Entry<TrackNode, TrackEdge>> targets = choice.getSecond();
            TrackNode junction = forward ? travelling.node2 : travelling.node1;
            Entry<TrackNode, TrackEdge> target = null;

            if (nextBogey != null) {
                MutableBoolean found = new MutableBoolean();
                Entry<TrackNode, TrackEdge> towardsNextBogey =
                    travelling.follow(nextBogey, found::setValue).apply(graph, choice);

                target = found.isTrue() ? towardsNextBogey : null;
            }

            if (target == null) {
                target = drivenBefore(junction, targets);
            }

            if (target == null) {
                target = straightest(travelling.edge, forward, targets);
            }

            if (chosenBranch == null) {
                chosenBranch = new Stretch(junction, target.getKey());
            }

            return target;
        };
    }

    @Nullable
    private Entry<TrackNode, TrackEdge> drivenBefore(TrackNode junction, List<Entry<TrackNode, TrackEdge>> targets) {
        for (Stretch stretch : drivenStretches) {
            for (Entry<TrackNode, TrackEdge> target : targets) {
                if (stretch.joins(junction, target.getKey())) {
                    return target;
                }
            }
        }

        return null;
    }

    public static Entry<TrackNode, TrackEdge> straightest(TrackEdge edge, boolean forward,
        List<Entry<TrackNode, TrackEdge>> targets) {
        Vec3 heading = forward ? edge.getDirection(false) : edge.getDirection(true).reverse();
        Entry<TrackNode, TrackEdge> best = targets.getFirst();
        double bestAlignment = Double.NEGATIVE_INFINITY;

        for (Entry<TrackNode, TrackEdge> target : targets) {
            double alignment = heading.dot(target.getValue().getDirection(true));

            if (alignment <= bestAlignment) {
                continue;
            }

            best = target;
            bestAlignment = alignment;
        }

        return best;
    }
}
