package net.forshen.createtrucksandstuff.fixedaxle;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import java.util.Optional;
import net.forshen.createtrucksandstuff.hitch.TrailerHitch;
import net.forshen.createtrucksandstuff.hitch.TrailerLink;
import net.forshen.createtrucksandstuff.hitch.TrailerLinks;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Where a carriage's body goes: Create's three anchors, moved along with its fixed axles. Create's own stay on the road,
 * because it saves them and measures the distance between carriages with them.
 */
public record FixedAxleBody(Vec3 position, Vec3 first, Vec3 second) {
    /** Only for a carriage whose anchors are all known in this level. */
    public static FixedAxleBody of(Carriage carriage, Level level) {
        DimensionalCarriageEntity dimensional = carriage.getDimensionalIfPresent(level.dimension());
        FixedAxleBody onRoad = new FixedAxleBody(dimensional.positionAnchor, dimensional.rotationAnchors.getFirst(),
            dimensional.rotationAnchors.getSecond());
        Vec3 leading = FixedAxleRoad.shiftOf(carriage.leadingBogey(), level);

        if (carriage.isOnTwoBogeys()) {
            return onRoad.moved(leading, leading, FixedAxleRoad.shiftOf(carriage.trailingBogey(), level));
        }

        Optional<TrailerLink> link = TrailerLinks.find(carriage);

        if (link.isEmpty() || !TrailerLinks.canFollow(carriage, link.get(), level.dimension())) {
            return onRoad.moved(leading, leading, leading);
        }

        Vec3 saddle = saddleShift(link.get(), level);

        return link.get().kingpinAhead() ? onRoad.moved(leading, saddle, leading)
            : onRoad.moved(leading, leading, saddle);
    }

    FixedAxleBody moved(Vec3 positionShift, Vec3 firstShift, Vec3 secondShift) {
        return new FixedAxleBody(position.add(positionShift), first.add(firstShift), second.add(secondShift));
    }

    /** The place this many blocks ahead of the position anchor, along the body. */
    Vec3 ahead(double blocksAhead) {
        double[] point = TrailerHitch.saddlePoint(toArray(position), toArray(first), toArray(second), blocksAhead);

        return new Vec3(point[0], point[1], point[2]);
    }

    private static Vec3 saddleShift(TrailerLink link, Level level) {
        DimensionalCarriageEntity tractor = link.tractor().getDimensionalIfPresent(level.dimension());
        FixedAxleBody onRoad = new FixedAxleBody(tractor.positionAnchor, tractor.rotationAnchors.getFirst(),
            tractor.rotationAnchors.getSecond());

        return of(link.tractor(), level).ahead(link.saddleAhead())
            .subtract(onRoad.ahead(link.saddleAhead()));
    }

    private static double[] toArray(Vec3 vector) {
        return new double[] {vector.x, vector.y, vector.z};
    }
}
