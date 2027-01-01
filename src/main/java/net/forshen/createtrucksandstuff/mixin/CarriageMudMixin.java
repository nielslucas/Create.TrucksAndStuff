package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.ground.BodyDepth;
import net.forshen.createtrucksandstuff.ground.TruckMud;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * A truck in mud is placed lower than its road, with the end that is deeper tilted down. The anchors themselves stay on
 * the road: Create saves them, sends them to clients and measures the distance between carriages with them.
 */
@Mixin(value = Carriage.DimensionalCarriageEntity.class, remap = false)
public abstract class CarriageMudMixin {
    /** Worked out when the position is set, just before the pitch. */
    @Unique
    private BodyDepth createTrucksAndStuff$mudDepth = BodyDepth.NONE;

    @ModifyArg(method = "alignEntity", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;setPos(Lnet/minecraft/world/phys/Vec3;)V"))
    private Vec3 createTrucksAndStuff$sinkIntoMud(Vec3 position,
        @Local(argsOnly = true) CarriageContraptionEntity entity) {
        Carriage carriage = entity.getCarriage();

        createTrucksAndStuff$mudDepth = carriage == null ? BodyDepth.NONE : TruckMud.body(carriage, entity.level());

        return position.subtract(0, createTrucksAndStuff$mudDepth.position(), 0);
    }

    @ModifyArg(method = "alignEntity", index = 0,
        at = @At(value = "INVOKE", target = "Ljava/lang/Math;atan2(DD)D"))
    private double createTrucksAndStuff$tiltIntoMud(double rise) {
        return rise - (createTrucksAndStuff$mudDepth.first() - createTrucksAndStuff$mudDepth.second());
    }
}
