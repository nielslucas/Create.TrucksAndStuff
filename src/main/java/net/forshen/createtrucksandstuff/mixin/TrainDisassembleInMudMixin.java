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

/** Create only takes a level train apart. A truck that is tilted by mud alone stands on a level road, so it may. */
@Mixin(value = Train.class, remap = false)
public abstract class TrainDisassembleInMudMixin {
    @ModifyExpressionValue(method = "canDisassemble", at = @At(value = "FIELD",
        target = "Lcom/simibubi/create/content/trains/entity/CarriageContraptionEntity;pitch:F"))
    private float createTrucksAndStuff$leaveOutMud(float pitch, @Local Carriage carriage,
        @Local CarriageContraptionEntity entity) {
        DimensionalCarriageEntity dimensional = carriage.getDimensionalIfPresent(entity.level().dimension());

        if (!TruckEngines.isTruck((Train) (Object) this) || dimensional == null) {
            return pitch;
        }

        Vec3 first = dimensional.rotationAnchors.getFirst();
        Vec3 second = dimensional.rotationAnchors.getSecond();

        return first != null && second != null && Mth.equal(first.y, second.y) ? 0 : pitch;
    }
}
