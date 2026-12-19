package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import net.forshen.createtrucksandstuff.hitch.TrailerHitch;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The front of a trailer, right on top of the tractor's Truck Saddle: a flat plate with a pin poking out of its bottom
 * into the half-block saddle's slot. The plate hangs just under its own block, in the top of the saddle's block, so it
 * is level with Truck Steel Decks in the top half of that block around the saddle: the trailer's raised deck. It runs
 * along the truck, so its axis comes from the Truck Saddle below it or a neighbouring frame or fender, else from the
 * player's view.
 */
public class TruckKingpinBlock extends Block {
    public static final MapCodec<TruckKingpinBlock> CODEC = simpleCodec(TruckKingpinBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    // the plate under the block and the ridge on it; the pin has no outline
    private static final VoxelShape SHAPE = Shapes.or(box(0, -3, 0, 16, 0, 16), box(6, 0, 0, 10, 2, 16));
    private static final VoxelShape SHAPE_X = Shapes.or(box(0, -3, 0, 16, 0, 16), box(0, 0, 6, 16, 2, 10));

    public TruckKingpinBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z));
    }

    @Override
    protected MapCodec<TruckKingpinBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(AXIS, placementAxis(context, context.getClickedPos()));
    }

    /**
     * Along the truck: the axis of the Truck Saddle right below it (its facing), else of a truck frame or fender next to
     * it. With none of them, across the player's view, like the fender, since a player places truck parts standing
     * beside the truck.
     */
    private static Direction.Axis placementAxis(BlockPlaceContext context, BlockPos position) {
        BlockState saddleState = context.getLevel().getBlockState(position.below(TrailerHitch.KINGPIN_HEIGHT_ABOVE_SADDLE));

        if (saddleState.getBlock() instanceof TruckSaddleBlock) {
            return saddleState.getValue(TruckSaddleBlock.FACING).getAxis();
        }

        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = context.getLevel().getBlockState(position.relative(side));

            if (neighbourState.getBlock() instanceof TruckFrameBlock || neighbourState.getBlock() instanceof TruckFenderBlock) {
                return neighbourState.getValue(AXIS);
            }
        }

        return context.getHorizontalDirection().getClockWise().getAxis();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(AXIS, rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS))).getAxis());
    }
}
