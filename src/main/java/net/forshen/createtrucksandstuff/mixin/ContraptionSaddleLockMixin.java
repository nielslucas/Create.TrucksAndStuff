package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import java.util.Map;
import net.forshen.createtrucksandstuff.frame.TruckKingpinBlock;
import net.forshen.createtrucksandstuff.frame.TruckSaddleBlock;
import net.forshen.createtrucksandstuff.hitch.TrailerHitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * An assembled tractor closes the slot of its Truck Saddle behind the pin of the Truck Kingpin on it. A saddle without
 * a kingpin stays open. Disassembled, the saddle opens again ({@link TruckSaddleBlock}).
 */
@Mixin(value = Contraption.class, remap = false)
public abstract class ContraptionSaddleLockMixin {
    @Shadow
    public BlockPos anchor;

    @Shadow
    protected Map<BlockPos, StructureBlockInfo> blocks;

    // the kingpin is looked up in the world: it belongs to the trailer's carriage, and Create only removes the blocks
    // once every carriage is found
    @Inject(method = "searchMovedStructure", at = @At("RETURN"))
    private void createTrucksAndStuff$closeSaddles(Level world, BlockPos position, @Nullable Direction forcedDirection,
        CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValueZ() || !((Object) this instanceof CarriageContraption)) {
            return;
        }

        blocks.replaceAll((localPosition, info) -> {
            if (!(info.state().getBlock() instanceof TruckSaddleBlock)) {
                return info;
            }

            BlockPos kingpinPosition = localPosition.offset(anchor).above(TrailerHitch.KINGPIN_HEIGHT_ABOVE_SADDLE);
            boolean hasKingpin = world.getBlockState(kingpinPosition).getBlock() instanceof TruckKingpinBlock;

            return new StructureBlockInfo(info.pos(), info.state().setValue(TruckSaddleBlock.CLOSED, hasKingpin), info.nbt());
        });
    }
}
