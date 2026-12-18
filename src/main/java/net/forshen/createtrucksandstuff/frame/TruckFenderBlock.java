package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A truck fender over the tyres, placed beside the truck frame. Like a fence it joins its neighbours: fenders in a row
 * along their axis make one long fender, and only an end without a fender next to it curves down past the tyre. One on
 * its own is a single arch.
 */
public class TruckFenderBlock extends Block {
    public static final MapCodec<TruckFenderBlock> CODEC = simpleCodec(TruckFenderBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** A fender joins on the model's north or south end; see {@link AxisEnds} for where that is in the world. */
    public static final BooleanProperty JOINED_NORTH = BooleanProperty.create("joined_north");
    public static final BooleanProperty JOINED_SOUTH = BooleanProperty.create("joined_south");

    // only the plate: the curved ends hang outside the block
    private static final VoxelShape PLATE_Z = box(1, 14, 0, 15, 16, 16);
    private static final VoxelShape PLATE_X = box(0, 14, 1, 16, 16, 15);

    public TruckFenderBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(JOINED_NORTH, false)
            .setValue(JOINED_SOUTH, false));
    }

    @Override
    protected MapCodec<TruckFenderBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, JOINED_NORTH, JOINED_SOUTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(AXIS, placementAxis(context, position));
        Direction modelNorth = AxisEnds.modelNorth(state.getValue(AXIS));
        BlockState northNeighbour = context.getLevel().getBlockState(position.relative(modelNorth));
        BlockState southNeighbour = context.getLevel().getBlockState(position.relative(modelNorth.getOpposite()));

        return state
            .setValue(JOINED_NORTH, joins(state, northNeighbour))
            .setValue(JOINED_SOUTH, joins(state, southNeighbour));
    }

    /**
     * Along the truck: the axis of a truck frame or fender next to it. With neither, across the player's view, since a
     * player places fenders standing beside the truck and looking at its side.
     */
    private static Direction.Axis placementAxis(BlockPlaceContext context, BlockPos position) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = context.getLevel().getBlockState(position.relative(side));

            if (neighbourState.getBlock() instanceof TruckFrameBlock || neighbourState.getBlock() instanceof TruckFenderBlock) {
                return neighbourState.getValue(AXIS);
            }
        }

        return context.getHorizontalDirection().getClockWise().getAxis();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
        LevelAccessor level, BlockPos position, BlockPos neighbourPosition) {
        Direction modelNorth = AxisEnds.modelNorth(state.getValue(AXIS));

        if (direction == modelNorth) {
            return state.setValue(JOINED_NORTH, joins(state, neighbourState));
        }

        if (direction == modelNorth.getOpposite()) {
            return state.setValue(JOINED_SOUTH, joins(state, neighbourState));
        }

        return state;
    }

    /** Fenders join when they run along the same axis. */
    private static boolean joins(BlockState state, BlockState neighbourState) {
        return neighbourState.getBlock() instanceof TruckFenderBlock && neighbourState.getValue(AXIS) == state.getValue(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? PLATE_X : PLATE_Z;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return AxisEnds.rotate(state, rotation, JOINED_NORTH, JOINED_SOUTH);
    }
}
