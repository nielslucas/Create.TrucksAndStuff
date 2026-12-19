package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.Contraption;
import net.forshen.createtrucksandstuff.frame.TruckKingpinBlock;
import net.forshen.createtrucksandstuff.frame.TruckSaddleBlock;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Super glue never joins the Truck Saddle and the Truck Kingpin above it, so a tractor and its trailer assemble as two
 * carriages even when one glue box covers both. Every other face of both blocks keeps its glue.
 */
@Mixin(value = Contraption.class, remap = false)
public abstract class ContraptionSaddleGlueMixin {
    // locals of moveBlock: BlockState 0 is the moved block, 1 is stateBelow, 2 the neighbour on this face; Direction 0
    // is forcedDirection, 1 the face being checked
    @ModifyExpressionValue(method = "moveBlock", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/contraptions/glue/SuperGlueEntity;isGlued(Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/Direction;Ljava/util/Set;)Z"))
    private boolean createTrucksAndStuff$skipSaddleGlue(boolean faceHasGlue,
        @Local(ordinal = 0) BlockState state, @Local(ordinal = 2) BlockState neighbour,
        @Local(ordinal = 1) Direction offset) {
        if (!faceHasGlue) {
            return false;
        }

        boolean saddleToKingpin = state.getBlock() instanceof TruckSaddleBlock && offset == Direction.UP
            && neighbour.getBlock() instanceof TruckKingpinBlock;
        boolean kingpinToSaddle = state.getBlock() instanceof TruckKingpinBlock && offset == Direction.DOWN
            && neighbour.getBlock() instanceof TruckSaddleBlock;

        return !saddleToKingpin && !kingpinToSaddle;
    }
}
