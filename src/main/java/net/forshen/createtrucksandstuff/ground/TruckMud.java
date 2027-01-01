package net.forshen.createtrucksandstuff.ground;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import java.util.Optional;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleRoad;
import net.forshen.createtrucksandstuff.hitch.TrailerLink;
import net.forshen.createtrucksandstuff.hitch.TrailerLinks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * How deep trucks are in the mud under their wheels. The depth is only added where a truck is placed and drawn: its
 * points on the road stay where Create put them, which finds the axle blocks and the distance between carriages by them.
 */
public final class TruckMud {
    /** Create follows a road one block above its surface. */
    private static final double POINT_ABOVE_ROAD = 1;

    private TruckMud() {
    }

    /** The depth at one of Create's points on a road that runs in the given direction there. */
    public static double at(Level level, Vec3 point, double headingX, double headingZ) {
        return MudDepth.at(point.x, point.y - POINT_ABOVE_ROAD, point.z, headingX, headingZ,
            (blockX, halfY, blockZ) -> sinkDepth(level, blockX, halfY, blockZ));
    }

    /** The depths at the leading and the trailing point of a bogey; 0 when it is no truck axle on a road here. */
    public static double[] pointDepths(CarriageBogey bogey, Level level) {
        Train train = bogey.carriage.train;
        boolean isOnRoad = !train.derailed && train.graph != null && bogey.leading().edge != null
            && bogey.trailing().edge != null;

        if (!isOnRoad || bogey.getStyle() != TruckBogeyStyles.TRUCK || !level.dimension().equals(bogey.getDimension())) {
            return new double[] {0, 0};
        }

        Vec3 shift = FixedAxleRoad.shiftOf(bogey, level);
        Vec3 leading = bogey.leading().getPosition(train.graph).add(shift);
        Vec3 trailing = bogey.trailing().getPosition(train.graph).add(shift);
        double headingX = leading.x - trailing.x;
        double headingZ = leading.z - trailing.z;

        return new double[] {at(level, leading, headingX, headingZ), at(level, trailing, headingX, headingZ)};
    }

    public static double meanDepth(CarriageBogey bogey, Level level) {
        double[] depths = pointDepths(bogey, level);

        return (depths[0] + depths[1]) / 2;
    }

    public static BodyDepth body(Carriage carriage, Level level) {
        double leading = meanDepth(carriage.leadingBogey(), level);

        if (carriage.isOnTwoBogeys()) {
            return new BodyDepth(leading, leading, meanDepth(carriage.trailingBogey(), level));
        }

        Optional<TrailerLink> link = TrailerLinks.find(carriage);

        if (link.isPresent()) {
            return BodyDepth.trailer(saddleDepth(link.get(), level), leading, link.get().kingpinAhead());
        }

        double[] depths = pointDepths(carriage.leadingBogey(), level);

        return new BodyDepth(depths[0], leading, depths[1]);
    }

    /** How much lower mud puts this place on a carriage. */
    public static double bodyAt(CarriageContraptionEntity entity, Vec3 place) {
        Carriage carriage = entity.getCarriage();
        DimensionalCarriageEntity dimensional =
            carriage == null ? null : carriage.getDimensionalIfPresent(entity.level().dimension());

        if (dimensional == null || dimensional.rotationAnchors.either(anchor -> anchor == null)) {
            return 0;
        }

        Vec3 heading = dimensional.rotationAnchors.getFirst()
            .subtract(dimensional.rotationAnchors.getSecond())
            .multiply(1, 0, 1);
        double blocksAhead = place.subtract(entity.position()).dot(heading.normalize());

        return body(carriage, entity.level()).ahead(blocksAhead, heading.length());
    }

    private static double saddleDepth(TrailerLink link, Level level) {
        DimensionalCarriageEntity tractor = link.tractor().getDimensionalIfPresent(level.dimension());

        if (tractor == null || tractor.rotationAnchors.either(anchor -> anchor == null)) {
            return 0;
        }

        Vec3 first = tractor.rotationAnchors.getFirst();
        Vec3 second = tractor.rotationAnchors.getSecond();

        return body(link.tractor(), level).ahead(link.saddleAhead(), Math.hypot(first.x - second.x, first.z - second.z));
    }

    private static double sinkDepth(Level level, int blockX, int halfY, int blockZ) {
        boolean isLoaded = level.isLoaded(new BlockPos(blockX, Math.floorDiv(halfY, 2), blockZ));

        return isLoaded ? RoadGround.sinkDepth(level, blockX, halfY, blockZ) : 0;
    }
}
