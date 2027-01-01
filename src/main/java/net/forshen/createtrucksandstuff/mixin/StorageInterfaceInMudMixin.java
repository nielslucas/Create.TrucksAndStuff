package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.actors.psi.PortableStorageInterfaceMovement;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleBody;
import net.forshen.createtrucksandstuff.ground.TruckMud;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * A Portable Storage Interface looks for the other one from its own place. On a truck in mud that is too low, and on one
 * whose fixed axles cut a corner too far aside, so it looks from where it would be on firm ground and on the road.
 */
@Mixin(value = PortableStorageInterfaceMovement.class, remap = false)
public abstract class StorageInterfaceInMudMixin {
    @ModifyVariable(method = "findInterface", at = @At("HEAD"), argsOnly = true)
    private BlockPos createTrucksAndStuff$lookFromRoad(BlockPos position,
        @Local(argsOnly = true) MovementContext context) {
        if (!(context.contraption.entity instanceof CarriageContraptionEntity entity)) {
            return position;
        }

        double depth = TruckMud.bodyAt(entity, context.position);
        Vec3 onRoad = FixedAxleBody.onRoad(entity, context.position);

        return depth == 0 && onRoad.equals(context.position) ? position : BlockPos.containing(onRoad.add(0, depth, 0));
    }
}
