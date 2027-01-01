package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.createmod.catnip.data.Couple;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleBody;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A fixed axle cuts corners instead of sliding along the road, and takes the body with it. Only the placed entity moves:
 * Create's anchors stay on the road.
 */
@Mixin(value = Carriage.DimensionalCarriageEntity.class, remap = false)
public abstract class CarriageFixedAxleMixin {
    @Shadow
    public Vec3 positionAnchor;

    @Shadow
    public Couple<Vec3> rotationAnchors;

    /** Worked out before the entity is placed; null when Create's own anchors count. */
    @Unique
    private @Nullable FixedAxleBody createTrucksAndStuff$body;

    @Inject(method = "alignEntity", at = @At("HEAD"))
    private void createTrucksAndStuff$findBody(CarriageContraptionEntity entity, CallbackInfo callback) {
        Carriage carriage = entity.getCarriage();
        boolean isKnown = carriage != null && positionAnchor != null && rotationAnchors.getFirst() != null
            && rotationAnchors.getSecond() != null
            && (Object) carriage.getDimensionalIfPresent(entity.level().dimension()) == this;

        createTrucksAndStuff$body = isKnown ? FixedAxleBody.of(carriage, entity.level()) : null;
    }

    @ModifyExpressionValue(method = "alignEntity", at = @At(value = "INVOKE",
        target = "Lnet/createmod/catnip/data/Couple;getFirst()Ljava/lang/Object;"))
    private Object createTrucksAndStuff$moveFirst(Object anchor) {
        return createTrucksAndStuff$body == null ? anchor : createTrucksAndStuff$body.first();
    }

    @ModifyExpressionValue(method = "alignEntity", at = @At(value = "INVOKE",
        target = "Lnet/createmod/catnip/data/Couple;getSecond()Ljava/lang/Object;"))
    private Object createTrucksAndStuff$moveSecond(Object anchor) {
        return createTrucksAndStuff$body == null ? anchor : createTrucksAndStuff$body.second();
    }

    @ModifyArg(method = "alignEntity", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;setPos(Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 createTrucksAndStuff$movePosition(Vec3 position) {
        FixedAxleBody body = createTrucksAndStuff$body;

        // the mud may have lowered it already
        return body == null ? position : position.add(body.position().subtract(positionAnchor));
    }
}
