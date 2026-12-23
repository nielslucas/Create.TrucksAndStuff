package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.forshen.createtrucksandstuff.part.WrenchTurn;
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
import org.jetbrains.annotations.Nullable;

/**
 * A pane of glass standing in the middle of its block, facing the player who places it, like a windshield. Panes side
 * by side join into one seamless window; a rim of truck casing runs around where the window ends.
 */
public class TruckGlassPaneBlock extends Block implements SimpleWaterloggedBlock, IWrenchable {
    public static final MapCodec<TruckGlassPaneBlock> CODEC = simpleCodec(TruckGlassPaneBlock::new);
    private static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    // a pane across the z axis lies in the x-y plane, a pane across the x axis in the z-y plane
    private static final VoxelShape SHAPE_Z = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape SHAPE_X = Block.box(7, 0, 0, 9, 16, 16);

    public TruckGlassPaneBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(GlassRim.without(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(WATERLOGGED, false)));
    }

    @Override
    protected MapCodec<TruckGlassPaneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, WATERLOGGED);
        GlassRim.addTo(builder);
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
            state = state.setValue(GlassRim.side(direction), isRim(state, direction, level.getBlockState(position.relative(direction))));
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

        return state.setValue(GlassRim.side(direction), isRim(state, direction, neighborState));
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

        return WrenchTurn.apply(context, connected.withNeighbours(connectedState, level, position));
    }

    // a truck that turns takes its panes along: the axis and the rims turn with it
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction.Axis axis = rotation.rotate(Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.POSITIVE)).getAxis();
        BlockState rotated = state.setValue(AXIS, axis);

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            rotated = rotated.setValue(GlassRim.side(rotation.rotate(direction)), state.getValue(GlassRim.side(direction)));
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
