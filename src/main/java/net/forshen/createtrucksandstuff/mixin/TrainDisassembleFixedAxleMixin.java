package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create only takes a train apart that is square to the blocks. Close to a bend a fixed axle already stands beside the
 * road and turns its truck a little, so the road under the truck counts. Create rounds the turn itself when it places
 * the blocks.
 */
@Mixin(value = Train.class, remap = false)
public abstract class TrainDisassembleFixedAxleMixin {
    @ModifyExpressionValue(method = "canDisassemble", at = @At(value = "FIELD",
        target = "Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;yaw:F"))
    private float createTrucksAndStuff$goByTheRoad(float yaw, @Local Carriage carriage,
        @Local CarriageContraptionEntity entity) {
        DimensionalCarriageEntity dimensional = carriage.getDimensionalIfPresent(entity.level().dimension());

        if (!TruckEngines.isTruck((Train) (Object) this) || dimensional == null) {
            return yaw;
        }

        Vec3 first = dimensional.rotationAnchors.getFirst();
        Vec3 second = dimensional.rotationAnchors.getSecond();

        if (first == null || second == null) {
            return yaw;
        }

        return (float) (Mth.atan2(first.z - second.z, first.x - second.x) * 180 / Math.PI) + 180;
    }
}
