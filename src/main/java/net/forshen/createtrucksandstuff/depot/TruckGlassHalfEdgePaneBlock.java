package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Truck Glass Edge Pane after a wrench click: the same pane on one side of its block, but only the half toward one
 * end (9 of 16 px), so a Truck Glass Pane in the next block meets it in a clean corner. The cut end always gets a post
 * of casing, the corner post. Has no item of its own: it drops the Edge Pane, and the wrench turns it back.
 */
public class TruckGlassHalfEdgePaneBlock extends Block implements SimpleWaterloggedBlock, IWrenchable {
    public static final MapCodec<TruckGlassHalfEdgePaneBlock> CODEC = simpleCodec(TruckGlassHalfEdgePaneBlock::new);
    // the side of the block the pane stands on
    static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    // which half is kept: the one toward the clockwise turn of FACING, or the other one
    static final BooleanProperty CLOCKWISE = BooleanProperty.create("clockwise");
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final BooleanProperty RIM_UP = BooleanProperty.create("rim_up");
    private static final BooleanProperty RIM_DOWN = BooleanProperty.create("rim_down");
    // the rim at the full end, at the edge of the block
    private static final BooleanProperty RIM_END = BooleanProperty.create("rim_end");

    public TruckGlassHalfEdgePaneBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
            .setValue(FACING, Direction.NORTH)
            .setValue(CLOCKWISE, true)
            .setValue(WATERLOGGED, false)
            .setValue(RIM_UP, false)
            .setValue(RIM_DOWN, false)
            .setValue(RIM_END, false));
    }

    @Override
    protected MapCodec<TruckGlassHalfEdgePaneBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, CLOCKWISE, WATERLOGGED, RIM_UP, RIM_DOWN, RIM_END);
    }

    // the way from the cut end to the full end
    static Direction keptEnd(BlockState state) {
        Direction facing = state.getValue(FACING);

        return state.getValue(CLOCKWISE) ? facing.getClockWise() : facing.getCounterClockWise();
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        Direction end = keptEnd(state);
        VoxelShape side = switch (facing) {
            case SOUTH -> Block.box(0, 0, 14, 16, 16, 16);
            case WEST -> Block.box(0, 0, 0, 2, 16, 16);
            case EAST -> Block.box(14, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 0, 16, 16, 2);
        };
        VoxelShape half = switch (end) {
            case SOUTH -> Block.box(0, 0, 7, 16, 16, 16);
            case WEST -> Block.box(0, 0, 0, 9, 16, 16);
            case EAST -> Block.box(7, 0, 0, 16, 16, 16);
            default -> Block.box(0, 0, 0, 16, 16, 9);
        };

        return Shapes.join(side, half, BooleanOp.AND);
    }

    // the state this pane takes at a position: rims worked out from the neighbours there
    BlockState placedState(BlockGetter level, BlockPos position, Direction facing, boolean clockwise, boolean waterlogged) {
        BlockState state = defaultBlockState().setValue(FACING, facing).setValue(CLOCKWISE, clockwise).setValue(WATERLOGGED, waterlogged);

        for (Direction direction : Direction.values()) {
            state = withNeighbour(state, direction, level.getBlockState(position.relative(direction)));
        }

        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(position, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return withNeighbour(state, direction, neighborState);
    }

    // above and below the window goes on into the same half pane; at the full end into an Edge Pane on the same side
    private BlockState withNeighbour(BlockState state, Direction direction, BlockState neighbor) {
        boolean sameHalf = neighbor.is(this) && neighbor.getValue(FACING) == state.getValue(FACING)
            && neighbor.getValue(CLOCKWISE) == state.getValue(CLOCKWISE);

        if (direction == Direction.UP) {
            return state.setValue(RIM_UP, !sameHalf);
        }

        if (direction == Direction.DOWN) {
            return state.setValue(RIM_DOWN, !sameHalf);
        }

        if (direction != keptEnd(state)) {
            return state;
        }

        TruckGlassEdgePaneBlock edge = TruckDepots.edgePane(this);
        boolean goesOn = neighbor.is(edge) && TruckGlassEdgePaneBlock.hasFace(neighbor, state.getValue(FACING));

        return state.setValue(RIM_END, !goesOn);
    }

    // the wrench goes on to the other half, and from there back to the full Edge Pane
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        Direction facing = state.getValue(FACING);
        boolean waterlogged = state.getValue(WATERLOGGED);
        BlockState next = state.getValue(CLOCKWISE)
            ? placedState(level, position, facing, false, waterlogged)
            : TruckDepots.edgePane(this).placedState(level, position, facing, waterlogged);

        level.setBlock(position, next, Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    // a truck that turns takes the pane along; the half it keeps turns with it
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    // a mirror image turns left into right: the kept half is then the other turn of the mirrored side
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        if (mirror == Mirror.NONE) {
            return state;
        }

        return state.setValue(FACING, mirror.mirror(state.getValue(FACING))).setValue(CLOCKWISE, !state.getValue(CLOCKWISE));
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos position, BlockState state) {
        return new ItemStack(TruckDepots.edgePane(this));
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
