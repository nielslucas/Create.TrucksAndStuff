package net.forshen.createtrucksandstuff.exhaust;

import com.mojang.serialization.MapCodec;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;

/** The cut end of an exhaust. */
public class TruckExhaustTipBlock extends TruckExhaustPipeBlock {
    public static final MapCodec<TruckExhaustTipBlock> CODEC = simpleCodec(TruckExhaustTipBlock::new);

    public TruckExhaustTipBlock(Properties properties) {
        super(properties);
        registerDefaultState(ExhaustOpening.awayFromCab(defaultBlockState()));
    }

    @Override
    protected MapCodec<TruckExhaustTipBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(ExhaustOpening.OPENING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return ExhaustOpening.awayFromCab(super.getStateForPlacement(context));
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return ExhaustOpening.turn(state, context);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return ExhaustOpening.rotate(super.rotate(state, rotation), rotation);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return ExhaustOpening.mirror(super.mirror(state, mirror), mirror);
    }
}
