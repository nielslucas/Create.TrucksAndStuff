package net.forshen.createtrucksandstuff.pipe;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.fluids.FluidPropagator;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import java.util.Arrays;
import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/** Create's Fluid Pipe in steel. It joins Create's pipes because it is a {@link FluidPipeBlock} too. */
public class SteelFluidPipeBlock extends FluidPipeBlock {
    public static final MapCodec<SteelFluidPipeBlock> CODEC = simpleCodec(SteelFluidPipeBlock::new);

    public SteelFluidPipeBlock(Properties properties) {
        super(properties);
    }

    // Create's own wrenching turns the pipe into the copper glass pipe
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (tryRemoveBracket(context)) {
            return InteractionResult.SUCCESS;
        }

        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        Direction.Axis straightAxis = FluidPropagator.getStraightPipeAxis(state);
        Direction.Axis axis = straightAxis == null ? clickedAxis(context) : straightAxis;

        if (context.getClickedFace().getAxis() == axis) {
            return InteractionResult.PASS;
        }

        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }

        FluidTransportBehaviour.cacheFlows(level, position);
        level.setBlockAndUpdate(position, SteelFluidPipes.GLASS_PIPE.get().defaultBlockState()
            .setValue(SteelGlassFluidPipeBlock.AXIS, axis)
            .setValue(BlockStateProperties.WATERLOGGED, state.getValue(BlockStateProperties.WATERLOGGED)));
        FluidTransportBehaviour.loadFlows(level, position);

        return InteractionResult.SUCCESS;
    }

    // a corner or crossing goes the way of the side nearest to the click
    private static Direction.Axis clickedAxis(UseOnContext context) {
        Vec3 click = context.getClickLocation().subtract(Vec3.atLowerCornerOf(context.getClickedPos()));

        return Arrays.stream(Direction.values())
            .filter(side -> side.getAxis() != context.getClickedFace().getAxis())
            .min(Comparator.comparingDouble(side -> Vec3.atCenterOf(side.getNormal()).distanceToSqr(click)))
            .map(Direction::getAxis)
            .orElseThrow();
    }

    @Override
    public BlockEntityType<? extends FluidPipeBlockEntity> getBlockEntityType() {
        return SteelFluidPipes.PIPE_ENTITY.get();
    }

    @Override
    protected MapCodec<? extends PipeBlock> codec() {
        return CODEC;
    }
}
