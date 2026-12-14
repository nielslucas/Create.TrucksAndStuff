package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The radiator grille on the front of a truck: a panel flat against the block behind it. Grilles next to each other in
 * the same plane, looking the same way, join into one big grille: only the sides without a grille next to them get the
 * chrome rim, so the rim runs around the whole of it.
 */
public class TruckGrilleBlock extends Block {
    public static final MapCodec<TruckGrilleBlock> CODEC = simpleCodec(TruckGrilleBlock::new);
    /** The side the grille looks out to; the panel sits against the opposite side of the block. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    // true where that side joins another grille; left and right are seen from the front
    public static final BooleanProperty UP = BlockStateProperties.UP;
    public static final BooleanProperty DOWN = BlockStateProperties.DOWN;
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");

    // the panel with its rim, at the back of the block
    private static final VoxelShape SHAPE_NORTH = box(0, 0, 11, 16, 16, 16);
    private static final VoxelShape SHAPE_EAST = box(0, 0, 0, 5, 16, 16);
    private static final VoxelShape SHAPE_SOUTH = box(0, 0, 0, 16, 16, 5);
    private static final VoxelShape SHAPE_WEST = box(11, 0, 0, 16, 16, 16);

    public TruckGrilleBlock(Properties properties) {
        super(properties);
        registerDefaultState(withSides(defaultBlockState().setValue(FACING, Direction.NORTH),
            new GrilleSides(false, false, false, false)));
    }

    @Override
    protected MapCodec<? extends TruckGrilleBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, UP, DOWN, LEFT, RIGHT);
    }

    public static GrilleSides sides(BlockState state) {
        return new GrilleSides(state.getValue(UP), state.getValue(DOWN), state.getValue(LEFT), state.getValue(RIGHT));
    }

    public static BlockState withSides(BlockState state, GrilleSides sides) {
        return state
            .setValue(UP, sides.up())
            .setValue(DOWN, sides.down())
            .setValue(LEFT, sides.left())
            .setValue(RIGHT, sides.right());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction facing = placementFacing(context);
        BlockState state = defaultBlockState().setValue(FACING, facing);
        BlockPos position = context.getClickedPos();
        LevelAccessor level = context.getLevel();
        Direction left = leftOf(facing);

        return withSides(state, new GrilleSides(
            joins(state, level.getBlockState(position.above())),
            joins(state, level.getBlockState(position.below())),
            joins(state, level.getBlockState(position.relative(left))),
            joins(state, level.getBlockState(position.relative(left.getOpposite())))));
    }

    /**
     * Placed against another block of its own kind, it looks the same way, so clicking the side or top of a grille makes
     * it wider or higher. Else it looks away from the block clicked on, so the panel sits flat against it; placed on a
     * top or bottom face, it looks at the player.
     */
    private Direction placementFacing(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();
        BlockPos clickedPosition = context.getClickedPos().relative(clickedFace.getOpposite());
        BlockState clickedState = context.getLevel().getBlockState(clickedPosition);

        if (clickedState.is(this)) {
            return clickedState.getValue(FACING);
        }

        if (clickedFace.getAxis().isHorizontal()) {
            return clickedFace;
        }

        return context.getHorizontalDirection().getOpposite();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
        LevelAccessor level, BlockPos position, BlockPos neighbourPosition) {
        Direction left = leftOf(state.getValue(FACING));
        boolean joined = joins(state, neighbourState);

        if (direction == Direction.UP) {
            return state.setValue(UP, joined);
        }

        if (direction == Direction.DOWN) {
            return state.setValue(DOWN, joined);
        }

        if (direction == left) {
            return state.setValue(LEFT, joined);
        }

        if (direction == left.getOpposite()) {
            return state.setValue(RIGHT, joined);
        }

        return state;
    }

    /** Seen from the front, looking at the grille, its left side. */
    static Direction leftOf(Direction facing) {
        return facing.getClockWise();
    }

    /**
     * Grilles of the same block join when they look the same way. A panel never joins a Truck Grille Block: their fronts
     * lie 5 px apart.
     */
    private static boolean joins(BlockState state, BlockState neighbourState) {
        return neighbourState.is(state.getBlock())
            && neighbourState.getValue(FACING) == state.getValue(FACING);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return switch (state.getValue(FACING)) {
            case EAST -> SHAPE_EAST;
            case SOUTH -> SHAPE_SOUTH;
            case WEST -> SHAPE_WEST;
            default -> SHAPE_NORTH;
        };
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    /** A mirror turns the grille around, so its left side becomes its right side. */
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }

        return withSides(state.setValue(FACING, mirror.mirror(state.getValue(FACING))), sides(state).mirrored());
    }
}
