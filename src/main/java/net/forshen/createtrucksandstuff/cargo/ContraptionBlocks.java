package net.forshen.createtrucksandstuff.cargo;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import org.jetbrains.annotations.Nullable;

/** The blocks a contraption took, at their positions on it; everything else is air. It has no block entities. */
public record ContraptionBlocks(Map<BlockPos, StructureBlockInfo> blocks) implements BlockGetter {
    @Override
    @Nullable
    public BlockEntity getBlockEntity(BlockPos position) {
        return null;
    }

    @Override
    public BlockState getBlockState(BlockPos position) {
        StructureBlockInfo info = blocks.get(position);

        return info == null ? Blocks.AIR.defaultBlockState() : info.state();
    }

    @Override
    public FluidState getFluidState(BlockPos position) {
        return Fluids.EMPTY.defaultFluidState();
    }

    @Override
    public int getHeight() {
        return 4096;
    }

    @Override
    public int getMinBuildHeight() {
        return -2048;
    }
}
