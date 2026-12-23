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
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The front of a trailer, right on top of the tractor's Truck Saddle: a flat plate with a pin poking out of its bottom
 * into the half-block saddle's slot. It runs along the truck, so its axis comes from the Truck Saddle below it or a
 * neighbouring chassis part, else from the player's view. A Truck Steel Deck in the bottom half next to it is the
 * trailer's raised deck: it runs on into the plate, with no side beam there.
 */
public class TruckKingpinBlock extends Block implements DeckJoint {
    public static final MapCodec<TruckKingpinBlock> CODEC = simpleCodec(TruckKingpinBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;

    // the plate; the pin under the block has no outline
    private static final VoxelShape SHAPE = box(0, 0, 0, 16, 3, 16);

    @Override
    public boolean meetsDeck(BlockState state, Direction side, Half half) {
        return half == Half.BOTTOM;
    }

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
     * Along the truck: the axis of the Truck Saddle right below it (its facing), else that of the chassis part next to it.
     */
    private static Direction.Axis placementAxis(BlockPlaceContext context, BlockPos position) {
        BlockState saddleState = context.getLevel().getBlockState(position.below(TrailerHitch.KINGPIN_HEIGHT_ABOVE_SADDLE));

        if (saddleState.getBlock() instanceof TruckSaddleBlock) {
            return saddleState.getValue(TruckSaddleBlock.FACING).getAxis();
        }

        return AlongTruck.placementAxis(context);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(AXIS, rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE, state.getValue(AXIS))).getAxis());
    }
}
