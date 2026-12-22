package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.bogey.AxleRoadPoints;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create follows two points of the road per bogey. A truck bogey with independent suspension needs one more than it
 * has axles, so they are looked up right after Create worked out the bogey's own angles for this tick.
 */
@Mixin(value = CarriageBogey.class, remap = false)
public abstract class CarriageBogeyRoadMixin implements AxleRoadPoints.Holder {
    @Unique
    private AxleRoadPoints createTrucksAndStuff$roadPoints;

    @Override
    public AxleRoadPoints createTrucksAndStuff$roadPoints() {
        if (createTrucksAndStuff$roadPoints == null) {
            createTrucksAndStuff$roadPoints = new AxleRoadPoints();
        }

        return createTrucksAndStuff$roadPoints;
    }

    @Inject(method = "updateAngles", at = @At("TAIL"))
    private void createTrucksAndStuff$lookUpRoad(CarriageContraptionEntity entity, double distanceMoved,
        CallbackInfo callback) {
        CarriageBogey bogey = (CarriageBogey) (Object) this;

        if (bogey.getStyle() != TruckBogeyStyles.TRUCK) {
            return;
        }

        createTrucksAndStuff$roadPoints().tick(bogey, entity);
    }
}
