package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntityRenderer;
import java.util.List;
import net.forshen.createtrucksandstuff.bogey.AxleRoad;
import net.forshen.createtrucksandstuff.bogey.AxleRoadPoints;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.bogey.TruckSteering;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create turns the whole bogey to its own track direction. A truck axle stays straight under the truck body instead,
 * and only the wheels of a steering axle turn: the pose faces the body and the difference (the steering angle) is
 * handed to the truck bogey renderer or visual that draws this bogey next. With rigid suspension the pitch is left as
 * Create sets it; with independent suspension the pose is level and a pose per axle is handed over too.
 */
@Mixin(value = CarriageContraptionEntityRenderer.class, remap = false)
public abstract class TruckBogeyPoseMixin {
    @ModifyExpressionValue(method = "translateBogey", at = @At(value = "INVOKE",
        target = "Lnet/createmod/catnip/animation/LerpedFloat;getValue(F)F", ordinal = 0))
    private static float createTrucksAndStuff$faceTheBody(float bogeyYaw,
        @Local(argsOnly = true) CarriageBogey bogey, @Local(argsOnly = true, ordinal = 0) float viewYRot,
        @Local(argsOnly = true, ordinal = 1) float viewXRot, @Local(argsOnly = true, ordinal = 2) float partialTicks) {
        if (bogey.getStyle() != TruckBogeyStyles.TRUCK) {
            return bogeyYaw;
        }

        float poseYaw = TruckSteering.poseYaw(bogeyYaw, viewYRot);
        List<AxleRoad.Point> roadPoints = createTrucksAndStuff$roadPoints(bogey, partialTicks);

        TruckSteering.offer(TruckSteering.steeringAngle(bogeyYaw, viewYRot));

        if (roadPoints != null) {
            TruckSteering.offerAxles(AxleRoad.poses(roadPoints, poseYaw, viewYRot, -viewXRot));
        }

        return poseYaw;
    }

    @ModifyExpressionValue(method = "translateBogey", at = @At(value = "INVOKE",
        target = "Lnet/createmod/catnip/animation/LerpedFloat;getValue(F)F", ordinal = 1))
    private static float createTrucksAndStuff$levelForIndependentAxles(float bogeyPitch,
        @Local(argsOnly = true) CarriageBogey bogey, @Local(argsOnly = true, ordinal = 2) float partialTicks) {
        return createTrucksAndStuff$roadPoints(bogey, partialTicks) == null ? bogeyPitch : 0;
    }

    /** The road under each axle of a truck bogey with independent suspension; null for every other bogey. */
    @Unique
    @Nullable
    private static List<AxleRoad.Point> createTrucksAndStuff$roadPoints(CarriageBogey bogey, float partialTicks) {
        if (bogey.getStyle() != TruckBogeyStyles.TRUCK) {
            return null;
        }

        return ((AxleRoadPoints.Holder) bogey).createTrucksAndStuff$roadPoints().at(partialTicks);
    }
}
