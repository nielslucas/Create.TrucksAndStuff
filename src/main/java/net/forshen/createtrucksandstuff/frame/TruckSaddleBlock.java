package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The saddle (fifth wheel) of a truck tractor: a plate with a V-shaped slot, on the tractor's Truck Frame. The trailer's
 * Truck Kingpin in the block above couples to it: the saddle is half a block high, the kingpin's plate hangs down into
 * the top of the saddle's block and its pin into the slot. FACING is the front of the tractor, so the slot opens toward
 * the rear. A deck in the top half of a block next to the saddle runs on into the kingpin plate: no side beam there.
 */
public class TruckSaddleBlock extends Block implements DeckJoint {
    public static final MapCodec<TruckSaddleBlock> CODEC = simpleCodec(TruckSaddleBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    // the plate and the brackets under it, half a block high; the V-slot is left out
    private static final VoxelShape SHAPE = Shapes.or(box(0, 5, 0, 16, 8, 16), box(1, 0, 1, 15, 5, 15));

    public TruckSaddleBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<TruckSaddleBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
    }

    // the trailer's raised deck around the saddle, level with the kingpin plate above it
    @Override
    public boolean meetsDeck(BlockState state, Direction side, Half half) {
        return half == Half.TOP;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }
}
