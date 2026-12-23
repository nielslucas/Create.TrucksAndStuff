package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageCouplingRenderer;
import net.forshen.createtrucksandstuff.hitch.TrailerLinks;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create draws a coupling bar between two neighbouring carriages. A trailer on a Truck Saddle turns around the saddle
 * instead, so that pair gets no bar: the loop skips a pair whose trailing anchor is null.
 */
@Mixin(value = CarriageCouplingRenderer.class, remap = false)
public abstract class CarriageCouplingRendererMixin {
    @ModifyExpressionValue(method = "renderAll", at = @At(value = "INVOKE",
        target = "Lnet/createmod/catnip/data/Couple;getSecond()Ljava/lang/Object;"))
    @Nullable
    private static Object createTrucksAndStuff$noBarOnSaddle(Object anchor,
        @Local(ordinal = 0) Carriage carriage, @Local(ordinal = 1) Carriage nextCarriage) {
        if (TrailerLinks.isSaddleCoupled(carriage, nextCarriage)) {
            return null;
        }

        return anchor;
    }
}
