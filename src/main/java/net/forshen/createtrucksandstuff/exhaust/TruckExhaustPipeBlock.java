package net.forshen.createtrucksandstuff.exhaust;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A piece of a truck's exhaust stack: a steel or copper pipe held by steel clamps against the cab. Every piece is an item of its
 * own, and the Fitting Table turns one into another.
 */
public class TruckExhaustPipeBlock extends Block implements IWrenchable {
    public static final MapCodec<TruckExhaustPipeBlock> CODEC = simpleCodec(TruckExhaustPipeBlock::new);
    /** The side the clamps hold on to. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    private static final VoxelShape SHAPE_NORTH = box(5, 0, 0, 11, 16, 7);
    private static final VoxelShape SHAPE_EAST = box(9, 0, 5, 16, 16, 11);
    private static final VoxelShape SHAPE_SOUTH = box(5, 0, 9, 11, 16, 16);
    private static final VoxelShape SHAPE_WEST = box(0, 0, 5, 7, 16, 11);

    public TruckExhaustPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends TruckExhaustPipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, placementFacing(context));
    }

    /**
     * Clamps towards the block the player clicked on, so a pipe placed against the cab holds on to it. Placed on top of
     * or under another pipe, it turns the same way. Else away from the player, who looks at the cab.
     */
    private static Direction placementFacing(BlockPlaceContext context) {
        Direction clickedFace = context.getClickedFace();

        if (clickedFace.getAxis().isHorizontal()) {
            return clickedFace.getOpposite();
        }

        BlockPos position = context.getClickedPos();
        BlockState clickedState = context.getLevel().getBlockState(position.relative(clickedFace.getOpposite()));

        if (clickedState.getBlock() instanceof TruckExhaustPipeBlock) {
            return clickedState.getValue(FACING);
        }

        return context.getHorizontalDirection();
    }

    /** A wrench only picks the pipe up. Create's default would turn the clamps away from the cab on a top or bottom click. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        return InteractionResult.PASS;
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

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }
}
