package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A pane of glass standing in the middle of its block, facing the player who places it, like a windshield. Panes side
 * by side join into one seamless window; a rim of truck casing runs around where the window ends.
 */
public class TruckGlassPaneBlock extends Block implements SimpleWaterloggedBlock, IWrenchable {
    public static final MapCodec<TruckGlassPaneBlock> CODEC = simpleCodec(TruckGlassPaneBlock::new);
    private static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final BooleanProperty RIM_NORTH = BooleanProperty.create("rim_north");
    private static final BooleanProperty RIM_EAST = BooleanProperty.create("rim_east");
    private static final BooleanProperty RIM_SOUTH = BooleanProperty.create("rim_south");
    private static final BooleanProperty RIM_WEST = BooleanProperty.create("rim_west");
    private static final BooleanProperty RIM_UP = BooleanProperty.create("rim_up");
    private static final BooleanProperty RIM_DOWN = BooleanProperty.create("rim_down");
    // a pane across the z axis lies in the x-y plane, a pane across the x axis in the z-y plane
    private static final VoxelShape SHAPE_Z = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape SHAPE_X = Block.box(7, 0, 0, 9, 16, 16);

    public TruckGlassPaneBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(WATERLOGGED, false);

        for (Direction direction : Direction.values()) {
            state = state.setValue(rim(direction), false);
        }

        registerDefaultState(state);
    }

    @Override
    protected MapCodec<TruckGlassPaneBlock> codec() {
        return CODEC;
    }

    private static BooleanProperty rim(Direction direction) {
        return switch (direction) {
            case NORTH -> RIM_NORTH;
            case EAST -> RIM_EAST;
            case SOUTH -> RIM_SOUTH;
            case WEST -> RIM_WEST;
            case UP -> RIM_UP;
            case DOWN -> RIM_DOWN;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, WATERLOGGED, RIM_NORTH, RIM_EAST, RIM_SOUTH, RIM_WEST, RIM_UP, RIM_DOWN);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? SHAPE_X : SHAPE_Z;
    }

    // the pane faces the player: it stands across the way they look
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        boolean waterlogged = level.getFluidState(position).getType() == Fluids.WATER;

        return placedState(level, position, context.getHorizontalDirection().getAxis(), waterlogged);
    }

    // the state this pane takes at a position, standing across the given axis: rims worked out from the neighbours
    BlockState placedState(BlockGetter level, BlockPos position, Direction.Axis axis, boolean waterlogged) {
        BlockState state = defaultBlockState().setValue(AXIS, axis).setValue(WATERLOGGED, waterlogged);

        for (Direction direction : Direction.values()) {
            state = state.setValue(rim(direction), isRim(state, direction, level.getBlockState(position.relative(direction))));
        }

        return state;
    }

    // whether a flat pane has its glass going on in this direction: it stands across the other horizontal axis
    static boolean standsAcross(BlockState state, Direction direction) {
        return direction.getAxis().isHorizontal() && state.getValue(AXIS) != direction.getAxis();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(position, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return state.setValue(rim(direction), isRim(state, direction, neighborState));
    }

    // a pane gets a rim of casing on a side of its glass where the window ends. Front and back are no side of the glass,
    // and the window goes on into a pane next to it that faces the same way, into a half Edge Pane standing across its
    // end (its post is the corner post), or into a connected pane: above or below it, or beside it when that has an arm
    // to this pane
    private boolean isRim(BlockState state, Direction side, BlockState neighbor) {
        Direction.Axis axis = state.getValue(AXIS);

        if (side.getAxis() == axis) {
            return false;
        }

        if (neighbor.is(this)) {
            return neighbor.getValue(AXIS) != axis;
        }

        if (neighbor.is(TruckDepots.halfEdgePane(this))) {
            return neighbor.getValue(TruckGlassHalfEdgePaneBlock.FACING) != side.getOpposite();
        }

        if (!neighbor.is(TruckDepots.connectedPane(this))) {
            return true;
        }

        return side.getAxis().isHorizontal() && !neighbor.getValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side.getOpposite()));
    }

    // the wrench turns the sheet into a pane that joins its neighbours like a vanilla glass pane
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        TruckGlassPaneConnectedBlock connected = TruckDepots.connectedPane(this);
        BlockState connectedState = connected.defaultBlockState().setValue(TruckGlassPaneConnectedBlock.WATERLOGGED, state.getValue(WATERLOGGED));

        level.setBlock(position, connected.withNeighbours(connectedState, level, position), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    // a truck that turns takes its panes along: the axis and the rims turn with it
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = rotation.rotate(Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE)).getAxis();
        BlockState rotated = state.setValue(AXIS, axis);

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            rotated = rotated.setValue(rim(rotation.rotate(direction)), state.getValue(rim(direction)));
        }

        return rotated;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean propagatesSkylightDown(BlockState state, BlockGetter level, BlockPos position) {
        return state.getFluidState().isEmpty();
    }
}
