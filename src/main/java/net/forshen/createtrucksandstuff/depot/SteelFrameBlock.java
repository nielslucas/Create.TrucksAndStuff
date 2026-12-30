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
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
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
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The rim of a Steel Glass Pane without the glass: an open window in the middle of its block, facing the player who
 * places it. Every frame keeps its whole rim, also next to another one.
 */
public class SteelFrameBlock extends Block implements SimpleWaterloggedBlock, IWrenchable {
    public static final MapCodec<SteelFrameBlock> CODEC = simpleCodec(SteelFrameBlock::new);
    private static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    // a frame across the z axis lies in the x-y plane, a frame across the x axis in the z-y plane
    private static final VoxelShape OUTLINE_Z = Block.box(0, 0, 7, 16, 16, 9);
    private static final VoxelShape OUTLINE_X = Block.box(7, 0, 0, 9, 16, 16);
    private static final VoxelShape RIM_Z = Shapes.or(Block.box(0, 0, 7, 2, 16, 9), Block.box(14, 0, 7, 16, 16, 9),
        Block.box(2, 0, 7, 14, 2, 9), Block.box(2, 14, 7, 14, 16, 9));
    private static final VoxelShape RIM_X = Shapes.or(Block.box(7, 0, 0, 9, 16, 2), Block.box(7, 0, 14, 9, 16, 16),
        Block.box(7, 0, 2, 9, 2, 14), Block.box(7, 14, 2, 9, 16, 14));

    public SteelFrameBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<SteelFrameBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, WATERLOGGED);
    }

    // the opening counts too, so the thin rim is not hard to click
    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? OUTLINE_X : OUTLINE_Z;
    }

    // items and arrows go through the opening
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position,
        CollisionContext context) {
        return state.getValue(AXIS) == Direction.Axis.X ? RIM_X : RIM_Z;
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        boolean waterlogged = context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER;

        return defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getAxis())
            .setValue(WATERLOGGED, waterlogged);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(position, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }

        return state;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return WrenchTurn.apply(context, state.cycle(AXIS));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        boolean isQuarterTurn = rotation == Rotation.CLOCKWISE_90 || rotation == Rotation.COUNTERCLOCKWISE_90;

        return isQuarterTurn ? state.cycle(AXIS) : state;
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
