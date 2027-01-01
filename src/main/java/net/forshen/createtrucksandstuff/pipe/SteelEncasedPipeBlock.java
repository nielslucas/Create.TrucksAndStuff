package net.forshen.createtrucksandstuff.pipe;

import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import java.util.Arrays;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;

/** A Steel Fluid Pipe inside a Truck Casing. The casing is not used up and the wrench does not give it back. */
public class SteelEncasedPipeBlock extends EncasedPipeBlock {
    public SteelEncasedPipeBlock(Properties properties, Supplier<Block> casing) {
        super(properties, casing);
    }

    // Create's own wrenching leaves the copper pipe
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        SteelFluidPipeBlock pipe = SteelFluidPipes.PIPE.get();
        BlockState samePipe = transferSixWayProperties(state, pipe.defaultBlockState());
        Direction openSide = Arrays.stream(Direction.values())
            .filter(side -> state.getValue(FACING_TO_PROPERTY_MAP.get(side)))
            .findFirst()
            .orElse(Direction.UP);

        level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, position, Block.getId(state));
        FluidTransportBehaviour.cacheFlows(level, position);
        level.setBlockAndUpdate(position, pipe.updateBlockState(samePipe, openSide, null, level, position));
        FluidTransportBehaviour.loadFlows(level, position);

        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack getCloneItemStack(BlockState state, HitResult target, LevelReader level, BlockPos position,
        Player player) {
        return SteelFluidPipes.PIPE_ITEM.toStack();
    }

    @Override
    public ItemRequirement getRequiredItems(BlockState state, BlockEntity blockEntity) {
        return ItemRequirement.of(SteelFluidPipes.PIPE.get().defaultBlockState(), blockEntity);
    }

    @Override
    public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
        return SteelFluidPipes.PIPE_ENTITY.get();
    }
}
