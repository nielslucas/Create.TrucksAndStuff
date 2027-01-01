package net.forshen.createtrucksandstuff.pipe;

import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.content.schematics.requirement.ItemRequirement;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/** A straight Steel Fluid Pipe with a window, made with the wrench. */
public class SteelGlassFluidPipeBlock extends GlassFluidPipeBlock {
    public SteelGlassFluidPipeBlock(Properties properties) {
        super(properties);
    }

    // what the wrench turns it back into
    @Override
    public BlockState toRegularPipe(LevelAccessor level, BlockPos position, BlockState state) {
        Direction side = Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS));

        return SteelFluidPipes.PIPE.get()
            .updateBlockState(straightPipe(state), side, null, level, position);
    }

    private static BlockState straightPipe(BlockState state) {
        return SteelFluidPipes.PIPE.get().getAxisState(state.getValue(AXIS));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hitResult) {
        return SteelFluidPipes.PIPE.get()
            .tryEncase(straightPipe(state), level, position, stack, player, hand, hitResult);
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
    public BlockEntityType<? extends StraightPipeBlockEntity> getBlockEntityType() {
        return SteelFluidPipes.GLASS_PIPE_ENTITY.get();
    }
}
