package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import java.util.Optional;
import net.forshen.createtrucksandstuff.hitch.TrailerHitch;
import net.forshen.createtrucksandstuff.hitch.TrailerLink;
import net.forshen.createtrucksandstuff.hitch.TrailerLinks;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A trailer resting with its Truck Kingpin on a Truck Saddle points from its own axle toward the saddle, so it turns
 * around the saddle instead of along its own wheels. Only the rotation anchors change: Create's train spacing reads
 * the position anchor, which stays on the trailer's axle.
 */
@Mixin(value = Carriage.class, remap = false)
public abstract class CarriageTrailerAnchorsMixin {
    @Inject(method = "updateContraptionAnchors", at = @At("TAIL"))
    private void createTrucksAndStuff$pointTrailerAtSaddle(CallbackInfo callbackInfo) {
        Carriage trailer = (Carriage) (Object) this;
        Optional<TrailerLink> found = TrailerLinks.find(trailer);

        if (found.isEmpty()) {
            return;
        }

        TrailerLink link = found.get();

        for (ResourceKey<Level> dimension : trailer.getPresentDimensions()) {
            DimensionalCarriageEntity trailerDimensional = trailer.getDimensionalIfPresent(dimension);
            DimensionalCarriageEntity tractorDimensional = link.tractor().getDimensionalIfPresent(dimension);

            if (!hasAnchors(trailerDimensional) || !hasAnchors(tractorDimensional)
                || isStaleOnClient(trailerDimensional, tractorDimensional)) {
                continue;
            }

            double[] saddle = TrailerHitch.saddlePoint(toArray(tractorDimensional.positionAnchor),
                toArray(tractorDimensional.rotationAnchors.getFirst()),
                toArray(tractorDimensional.rotationAnchors.getSecond()), link.saddleAhead());
            double[][] anchors = TrailerHitch.trailerAnchors(saddle, toArray(trailerDimensional.positionAnchor),
                link.kingpinAhead());

            trailerDimensional.rotationAnchors.setFirst(toVector(anchors[0]));
            trailerDimensional.rotationAnchors.setSecond(toVector(anchors[1]));
        }
    }

    private static boolean hasAnchors(DimensionalCarriageEntity dimensional) {
        return dimensional != null && dimensional.positionAnchor != null
            && dimensional.rotationAnchors.getFirst() != null && dimensional.rotationAnchors.getSecond() != null;
    }

    /**
     * On the client a carriage's anchors only move in its own entity tick, and Create keeps the last ones when that
     * entity leaves the client, so without the tractor's entity its anchors may be old. The server moves every
     * carriage's anchors each train tick (Carriage.travel), entity or not. A carriage without an entity here is only
     * updated by the server.
     */
    private static boolean isStaleOnClient(DimensionalCarriageEntity trailerDimensional,
        DimensionalCarriageEntity tractorDimensional) {
        CarriageContraptionEntity trailerEntity = trailerDimensional.entity.get();
        boolean isClient = trailerEntity != null && trailerEntity.level().isClientSide();

        return isClient && tractorDimensional.entity.get() == null;
    }

    private static double[] toArray(Vec3 vector) {
        return new double[] {vector.x, vector.y, vector.z};
    }

    private static Vec3 toVector(double[] point) {
        return new Vec3(point[0], point[1], point[2]);
    }
}
