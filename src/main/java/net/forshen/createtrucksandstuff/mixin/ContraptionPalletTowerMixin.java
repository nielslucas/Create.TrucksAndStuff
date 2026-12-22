package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlock;
import net.forshen.createtrucksandstuff.cargo.CargoPalletBlockEntity;
import net.forshen.createtrucksandstuff.cargo.CargoPalletHolder;
import net.forshen.createtrucksandstuff.cargo.CargoPalletLogic;
import net.forshen.createtrucksandstuff.cargo.ContraptionBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A truck or train that takes stacked Cargo Pallets hides the pallets of a tower once it has found all its blocks, so
 * their loads draw as one tower; disassembled, the pallets show again. Every pallet on it also learns where the
 * front is, so the tower draws front stack first, the way its Postbox loads.
 */
@Mixin(value = Contraption.class, remap = false)
public abstract class ContraptionPalletTowerMixin {
    @Shadow
    public BlockPos anchor;

    @Shadow
    protected Map<BlockPos, CompoundTag> updateTags;

    @Shadow
    protected Map<BlockPos, StructureBlockInfo> blocks;

    // decided from what the truck took, not from the world: a pallet whose lower pallet stays behind stays visible
    @Inject(method = "searchMovedStructure", at = @At("RETURN"))
    private void createTrucksAndStuff$hideStackedPallets(Level world, BlockPos position, @Nullable Direction forcedDirection,
        CallbackInfoReturnable<Boolean> callback) {
        if (!callback.getReturnValueZ() || !((Object) this instanceof CarriageContraption)) {
            return;
        }

        BlockGetter taken = new ContraptionBlocks(blocks);
        List<StructureBlockInfo> stacked = new ArrayList<>();

        for (StructureBlockInfo info : blocks.values()) {
            if (!(info.state().getBlock() instanceof CargoPalletBlock) || !CargoPalletLogic.joinsTower(taken, info.pos())) {
                continue;
            }

            stacked.add(new StructureBlockInfo(info.pos(), info.state().setValue(CargoPalletBlock.STACKED, true), info.nbt()));
        }

        stacked.forEach(info -> blocks.put(info.pos(), info));
    }

    // the client builds its pallets from these update tags, and Create saves them with the carriage
    @Inject(method = "addBlock", at = @At("TAIL"))
    private void createTrucksAndStuff$tellPalletTheFront(Level level, BlockPos position,
        Pair<StructureBlockInfo, BlockEntity> pair, CallbackInfo callback) {
        if (!((Object) this instanceof CarriageContraption carriage) || !(pair.getKey().state().getBlock() instanceof CargoPalletHolder)) {
            return;
        }

        CompoundTag updateTag = updateTags.get(position.subtract(anchor));

        if (updateTag == null) {
            return;
        }

        updateTag.putString(CargoPalletBlockEntity.ASSEMBLY_DIRECTION, carriage.getAssemblyDirection().getSerializedName());
    }
}
