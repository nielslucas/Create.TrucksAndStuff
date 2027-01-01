package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.actors.psi.PortableStorageInterfaceMovement;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.ground.TruckMud;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A Portable Storage Interface looks for the other one at its own height. On a truck in mud that is too low, so it looks
 * where it would be on firm ground.
 */
@Mixin(value = PortableStorageInterfaceMovement.class, remap = false)
public abstract class StorageInterfaceInMudMixin {
    @ModifyVariable(method = "findInterface", at = @At("HEAD"), argsOnly = true)
    private BlockPos createTrucksAndStuff$lookAboveMud(BlockPos position,
        @Local(argsOnly = true) MovementContext context) {
        if (!(context.contraption.entity instanceof CarriageContraptionEntity entity)) {
            return position;
        }

        double depth = TruckMud.bodyAt(entity, context.position);

        return depth == 0 ? position : BlockPos.containing(context.position.add(0, depth, 0));
    }
}
