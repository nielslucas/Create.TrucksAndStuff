package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheelBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Create finds the controls of a carriage by asking whether a block is exactly its Train Controls block. A Truck
 * Steering Wheel counts as controls too; every other part of Create already accepts any controls block.
 */
@Mixin(value = CarriageContraption.class, remap = false)
public abstract class CarriageControlsMixin {
    @WrapOperation(method = {"inControl", "capture"}, require = 2, allow = 2, at = @At(value = "INVOKE",
        target = "Lcom/tterrag/registrate/util/entry/BlockEntry;has(Lnet/minecraft/world/level/block/state/BlockState;)Z"))
    private boolean createTrucksAndStuff$steeringWheelIsControls(BlockEntry<?> controls, BlockState state,
        Operation<Boolean> original) {
        return original.call(controls, state) || state.getBlock() instanceof TruckSteeringWheelBlock;
    }
}
