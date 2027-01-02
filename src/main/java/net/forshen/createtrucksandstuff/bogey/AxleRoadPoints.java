package net.forshen.createtrucksandstuff.bogey;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TravellingPoint;
import com.simibubi.create.content.trains.entity.TravellingPoint.ITrackSelector;
import com.simibubi.create.content.trains.graph.TrackGraph;
import java.util.ArrayList;
import java.util.List;
import net.forshen.createtrucksandstuff.bogey.AxleRoad.Point;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleRoad;
import net.forshen.createtrucksandstuff.ground.TruckMud;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The road points under the axles of one driving truck bogey with independent suspension, looked up once per client
 * tick. Create only follows two points per bogey; the others are found by driving copies of those along the road.
 */
public final class AxleRoadPoints {
    /** Create's own two points stand this far before and behind the middle of the bogey. */
    private static final int OWN_POINT_DISTANCE = 1;
    /** Each axle stands between two road points this far apart. */
    private static final int POINT_SPACING = 2;
    private static final double SMALLEST_DISTANCE = 0.001;

    private final RoadEnd frontEnd = new RoadEnd();
    private final RoadEnd rearEnd = new RoadEnd();
    private final List<BranchEasing> easings = new ArrayList<>();
    private List<Point> previous = List.of();
    private List<Point> current = List.of();

    /** Gives access to the road points that are kept with each of Create's bogeys. */
    public interface Holder {
        AxleRoadPoints createTrucksAndStuff$roadPoints();
    }

    /** The points for this frame, front first, relative to the middle of the bogey; none when it is drawn as rigid. */
    public List<Point> at(float partialTicks) {
        return current.isEmpty() ? List.of() : AxleRoad.blend(previous, current, partialTicks);
    }

    public void tick(CarriageBogey bogey, CarriageContraptionEntity entity) {
        AxleAttributes attributes = AxleAttributesData.read(bogey.bogeyData);

        if (!attributes.independent() || !isOnRoad(bogey, entity)) {
            previous = List.of();
            current = List.of();

            return;
        }

        List<Point> points = lookUp(bogey, attributes.axles(), entity.level());

        previous = current.size() == points.size() ? current : points;
        current = points;
    }

    private static boolean isOnRoad(CarriageBogey bogey, CarriageContraptionEntity entity) {
        Train train = bogey.carriage.train;

        if (train.derailed || train.graph == null || bogey.leading().edge == null || bogey.trailing().edge == null) {
            return false;
        }

        return entity.level().dimension().equals(bogey.getDimension());
    }

    private List<Point> lookUp(CarriageBogey bogey, int axles, Level level) {
        List<Vec3> positions = new ArrayList<>();
        List<Point> points = new ArrayList<>();
        Vec3 middle = bogey.getAnchorPosition();
        double middleDepth = TruckMud.meanDepth(bogey, level);
        Vec3 shift = FixedAxleRoad.shiftOf(bogey, level);
        FixedAxleRoad axleRoad = ((FixedAxleRoad.Holder) bogey).createTrucksAndStuff$fixedAxleRoad();
        double middleRise = (axleRoad.rise(OWN_POINT_DISTANCE) + axleRoad.rise(-OWN_POINT_DISTANCE)) / 2;
        boolean frontTurnedOff = frontEnd.follow(bogey.leading());
        boolean rearTurnedOff = rearEnd.follow(bogey.trailing());

        for (int distance = axles; distance >= -axles; distance -= POINT_SPACING) {
            positions.add(roadPosition(bogey, distance));
        }

        for (int distance = axles; distance >= -axles; distance -= POINT_SPACING) {
            int index = points.size();
            Vec3 position = positions.get(index).subtract(middle);
            Vec3 heading = positions.get(Math.max(index - 1, 0))
                .subtract(positions.get(Math.min(index + 1, positions.size() - 1)));
            double depth = TruckMud.at(level, positions.get(index).add(shift), heading.x, heading.z);
            Point target = new Point(position.x,
                position.y + axleRoad.rise(distance) - middleRise - (depth - middleDepth), position.z);
            boolean turnedOff = distance > OWN_POINT_DISTANCE && frontTurnedOff
                || distance < -OWN_POINT_DISTANCE && rearTurnedOff;

            if (easings.size() == index) {
                easings.add(new BranchEasing());
            }

            if (turnedOff && index < current.size()) {
                easings.get(index).start(current.get(index), target);
            }

            points.add(easings.get(index).apply(target));
        }

        return points;
    }

    /** The place on the road this far (in blocks, forwards is positive) from the middle of the bogey. */
    private Vec3 roadPosition(CarriageBogey bogey, int distance) {
        if (distance <= -OWN_POINT_DISTANCE) {
            TravellingPoint point = copy(bogey.trailing());

            return travel(bogey, point, distance + OWN_POINT_DISTANCE,
                rearEnd.selector(point, nextBogeyBehind(bogey)));
        }

        TravellingPoint point = copy(bogey.leading());
        ITrackSelector selector = distance < OWN_POINT_DISTANCE
            ? point.follow(bogey.trailing())
            : frontEnd.selector(point, nextBogeyAhead(bogey));

        return travel(bogey, point, distance - OWN_POINT_DISTANCE, selector);
    }

    /** Drives the point along the road; where the road or the dimension ends, it goes on in a straight line. */
    private static Vec3 travel(CarriageBogey bogey, TravellingPoint point, int distance, ITrackSelector selector) {
        TrackGraph graph = bogey.carriage.train.graph;
        double travelled = AxleRoad.driveInSteps(distance, step -> point.travel(graph, step, selector,
            point.ignoreEdgePoints(), point.ignoreTurns(), portal -> true));
        double missing = distance - travelled;
        Vec3 position = point.getPosition(graph);

        if (Math.abs(missing) < SMALLEST_DISTANCE) {
            return position;
        }

        return position.add(point.edge.getDirectionAt(point.position).scale(missing));
    }

    private static TravellingPoint copy(TravellingPoint point) {
        return new TravellingPoint(point.node1, point.node2, point.edge, point.position, point.upsideDown);
    }

    @Nullable
    private static TravellingPoint nextBogeyAhead(CarriageBogey bogey) {
        Carriage carriage = bogey.carriage;

        if (bogey != carriage.leadingBogey()) {
            return onRoad(carriage.leadingBogey().trailing());
        }

        List<Carriage> carriages = carriage.train.carriages;
        int carriageAhead = carriages.indexOf(carriage) - 1;

        return carriageAhead < 0 ? null : onRoad(carriages.get(carriageAhead).getTrailingPoint());
    }

    @Nullable
    private static TravellingPoint nextBogeyBehind(CarriageBogey bogey) {
        Carriage carriage = bogey.carriage;

        if (bogey != carriage.trailingBogey()) {
            return onRoad(carriage.trailingBogey().leading());
        }

        List<Carriage> carriages = carriage.train.carriages;
        int carriageBehind = carriages.indexOf(carriage) + 1;

        return carriageBehind >= carriages.size() ? null : onRoad(carriages.get(carriageBehind).getLeadingPoint());
    }

    @Nullable
    private static TravellingPoint onRoad(TravellingPoint point) {
        return point.edge == null ? null : point;
    }
}
