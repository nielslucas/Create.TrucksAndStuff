package net.forshen.createtrucksandstuff.depot;

import com.google.common.collect.ImmutableMap;
import com.mojang.serialization.MapCodec;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.block.MultifaceSpreader;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A 2 px sheet of truck casing on one side of its block, for thin cab walls. Like Glow Lichen one block holds a panel
 * on every side (a cab corner holds both walls), but a panel needs nothing behind it: it holds on a truck frame or in
 * the air and never falls off.
 */
public class TruckBodyPanelBlock extends MultifaceBlock implements SimpleWaterloggedBlock {
    public static final MapCodec<TruckBodyPanelBlock> CODEC = simpleCodec(TruckBodyPanelBlock::new);
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final Map<Direction, VoxelShape> PANEL_SHAPES = Map.of(
        Direction.NORTH, Block.box(0, 0, 0, 16, 16, 2),
        Direction.SOUTH, Block.box(0, 0, 14, 16, 16, 16),
        Direction.WEST, Block.box(0, 0, 0, 2, 16, 16),
        Direction.EAST, Block.box(14, 0, 0, 16, 16, 16),
        Direction.DOWN, Block.box(0, 0, 0, 16, 2, 16),
        Direction.UP, Block.box(0, 14, 0, 16, 16, 16));

    private final MultifaceSpreader spreader = new MultifaceSpreader(this);
    private final ImmutableMap<BlockState, VoxelShape> shapes;

    public TruckBodyPanelBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
        shapes = getShapeForEachState(TruckBodyPanelBlock::panelsShape);
    }

    private static VoxelShape panelsShape(BlockState state) {
        VoxelShape shape = Shapes.empty();

        for (Direction direction : DIRECTIONS) {
            if (!hasFace(state, direction)) {
                continue;
            }

            shape = Shapes.or(shape, PANEL_SHAPES.get(direction));
        }

        return shape;
    }

    @Override
    protected MapCodec<TruckBodyPanelBlock> codec() {
        return CODEC;
    }

    @Override
    public MultifaceSpreader getSpreader() {
        return spreader;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(WATERLOGGED);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return shapes.get(state);
    }

    // a click near an edge of a face stands the panel up on that edge; in the middle it lies against the clicked face.
    // Adding to a panel block only takes the side clicked: when that is full, nothing is placed
    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        BlockState current = level.getBlockState(position);
        Direction clickedFace = context.getClickedFace();
        Direction edgeSide = edgeSide(clickedFace, context.getClickLocation().subtract(Vec3.atLowerCornerOf(position)));

        for (Direction side : new Direction[] {edgeSide, clickedFace.getOpposite()}) {
            BlockState placed = side == null ? null : getStateForPlacement(current, level, position, side);

            if (placed != null) {
                return placed;
            }
        }

        return current.is(this) ? null : super.getStateForPlacement(context);
    }

    @Nullable
    private static Direction edgeSide(Direction clickedFace, Vec3 spot) {
        Direction.Axis[] along = switch (clickedFace.getAxis()) {
            case X -> new Direction.Axis[] {Direction.Axis.Y, Direction.Axis.Z};
            case Y -> new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Z};
            case Z -> new Direction.Axis[] {Direction.Axis.X, Direction.Axis.Y};
        };
        PanelEdge edge = PanelEdge.of(Mth.clamp(spot.get(along[0]), 0, 1), Mth.clamp(spot.get(along[1]), 0, 1));

        return switch (edge) {
            case MIDDLE -> null;
            case FIRST_LOW -> Direction.fromAxisAndDirection(along[0], Direction.AxisDirection.NEGATIVE);
            case FIRST_HIGH -> Direction.fromAxisAndDirection(along[0], Direction.AxisDirection.POSITIVE);
            case SECOND_LOW -> Direction.fromAxisAndDirection(along[1], Direction.AxisDirection.NEGATIVE);
            case SECOND_HIGH -> Direction.fromAxisAndDirection(along[1], Direction.AxisDirection.POSITIVE);
        };
    }

    // any free side takes a panel: nothing has to be behind it
    @Override
    public boolean isValidStateForPlacement(BlockGetter level, BlockState state, BlockPos position, Direction direction) {
        return isFaceSupported(direction) && (!state.is(this) || !hasFace(state, direction));
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos position) {
        return true;
    }

    // a neighbour going away never takes a panel with it, so a cab keeps its walls when the frame behind is broken
    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(position, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return state;
    }

    // only another panel goes into a panel block, and only from a click inside it: a click on the block's boundary (a
    // panel's outside or its thin edge) places in the next block, so a wall can be built on from its edge
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem()) || !super.canBeReplaced(state, context)) {
            return false;
        }

        if (!context.replacingClickedOnBlock()) {
            return true;
        }

        Direction.Axis across = context.getClickedFace().getAxis();
        BlockPos position = context.getClickedPos();

        return PanelEdge.insideBlock(context.getClickLocation().get(across) - position.get(across));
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
