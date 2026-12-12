package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.CarriageBogey;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntityRenderer;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.bogey.TruckSteering;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create turns the whole bogey to its own track direction. A truck axle stays straight under the truck body instead,
 * and only the wheels of a steering axle turn: the pose faces the body and the difference (the steering angle) is
 * handed to the truck bogey renderer or visual that draws this bogey next. The pitch is left as Create sets it.
 */
@Mixin(value = CarriageContraptionEntityRenderer.class, remap = false)
public abstract class TruckBogeyPoseMixin {
    @ModifyExpressionValue(method = "translateBogey", at = @At(value = "INVOKE",
        target = "Lnet/createmod/catnip/animation/LerpedFloat;getValue(F)F", ordinal = 0))
    private static float createTrucksAndStuff$faceTheBody(float bogeyYaw,
        @Local(argsOnly = true) CarriageBogey bogey, @Local(argsOnly = true, ordinal = 0) float viewYRot) {
        if (bogey.getStyle() != TruckBogeyStyles.TRUCK) {
            return bogeyYaw;
        }

        TruckSteering.offer(TruckSteering.steeringAngle(bogeyYaw, viewYRot));

        return TruckSteering.poseYaw(bogeyYaw, viewYRot);
    }
}
