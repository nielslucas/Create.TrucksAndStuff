package net.forshen.createtrucksandstuff.fixedaxle;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import java.util.Optional;
import net.forshen.createtrucksandstuff.hitch.TrailerHitch;
import net.forshen.createtrucksandstuff.hitch.TrailerLink;
import net.forshen.createtrucksandstuff.hitch.TrailerLinks;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where a carriage's body goes: Create's three anchors, moved along with its fixed axles. Create's own stay on the road,
 * because it saves them and measures the distance between carriages with them.
 */
public record FixedAxleBody(Vec3 position, Vec3 first, Vec3 second) {
    /** Null when the entity has no carriage, or its anchors are not known yet. */
    public static @Nullable FixedAxleBody of(CarriageContraptionEntity entity) {
        Carriage carriage = entity.getCarriage();
        boolean isKnown = carriage != null
            && TrailerLinks.hasAnchors(carriage.getDimensionalIfPresent(entity.level().dimension()));

        return isKnown ? of(carriage, entity.level()) : null;
    }

    /** Where a place on a carriage would be if its fixed axles had stayed on the road. */
    public static Vec3 onRoad(CarriageContraptionEntity entity, Vec3 place) {
        FixedAxleBody body = of(entity);
        FixedAxleBody onRoad = body == null ? null : onRoad(entity.getCarriage(), entity.level());

        return body == null || body.equals(onRoad) ? place : body.toRoad(onRoad, place);
    }

    private static FixedAxleBody of(Carriage carriage, Level level) {
        FixedAxleBody onRoad = onRoad(carriage, level);
        Vec3 leading = FixedAxleRoad.shiftOf(carriage.leadingBogey(), level);

        if (carriage.isOnTwoBogeys()) {
            return onRoad.moved(leading, leading, FixedAxleRoad.shiftOf(carriage.trailingBogey(), level));
        }

        FixedAxleRoad axleRoad = ((FixedAxleRoad.Holder) carriage.leadingBogey()).createTrucksAndStuff$fixedAxleRoad();
        Optional<TrailerLink> link = TrailerLinks.find(carriage);

        if (link.isEmpty() || !TrailerLinks.canFollow(carriage, link.get(), level.dimension())) {
            axleRoad.stayOnOwnPlace();

            return onRoad.moved(leading, leading, leading);
        }

        return onRoad.pulled(link.get(), level, leading, axleRoad);
    }

    /** The trailer keeps its length: its axle stays as far from the saddle as on the road, or the kingpin would leave it. */
    private FixedAxleBody pulled(TrailerLink link, Level level, Vec3 axleShift, FixedAxleRoad axleRoad) {
        double saddleAhead = link.saddleAhead();
        Vec3 saddleOnRoad = onRoad(link.tractor(), level).ahead(saddleAhead);
        Vec3 saddle = of(link.tractor(), level).ahead(saddleAhead);
        double length = saddleOnRoad.subtract(position).horizontalDistance();
        Vec3 atOldHeight = toVector(TrailerHitch.pulledAxle(toArray(saddle), toArray(position.add(axleShift)), length));
        Vec3 axle = atOldHeight.add(0, axleRoad.slideTo(atOldHeight), 0);

        return link.kingpinAhead() ? new FixedAxleBody(axle, saddle, axle) : new FixedAxleBody(axle, axle, saddle);
    }

    private Vec3 toRoad(FixedAxleBody onRoad, Vec3 place) {
        Vec3 heading = heading();
        Vec3 offset = place.subtract(position);
        double ahead = offset.x * heading.x + offset.z * heading.z;
        double aside = offset.x * heading.z - offset.z * heading.x;
        Vec3 roadHeading = onRoad.heading();

        return new Vec3(onRoad.position.x + roadHeading.x * ahead + roadHeading.z * aside, place.y,
            onRoad.position.z + roadHeading.z * ahead - roadHeading.x * aside);
    }

    private Vec3 heading() {
        return first.subtract(second).multiply(1, 0, 1).normalize();
    }

    private static FixedAxleBody onRoad(Carriage carriage, Level level) {
        DimensionalCarriageEntity dimensional = carriage.getDimensionalIfPresent(level.dimension());

        return new FixedAxleBody(dimensional.positionAnchor, dimensional.rotationAnchors.getFirst(),
            dimensional.rotationAnchors.getSecond());
    }

    private FixedAxleBody moved(Vec3 positionShift, Vec3 firstShift, Vec3 secondShift) {
        return new FixedAxleBody(position.add(positionShift), first.add(firstShift), second.add(secondShift));
    }

    /** The place this many blocks ahead of the position anchor, along the body. */
    private Vec3 ahead(double blocksAhead) {
        return toVector(TrailerHitch.saddlePoint(toArray(position), toArray(first), toArray(second), blocksAhead));
    }

    private static Vec3 toVector(double[] point) {
        return new Vec3(point[0], point[1], point[2]);
    }

    private static double[] toArray(Vec3 vector) {
        return new double[] {vector.x, vector.y, vector.z};
    }
}
