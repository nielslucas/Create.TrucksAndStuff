package net.forshen.createtrucksandstuff.exhaust;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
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
 * A truck's exhaust stack: a chrome pipe held by clamps against the cab. Pipes stacked on top of each other make one
 * tall pipe: the bottom one gets the heat shield, the top one the cut end. That join happens only when a player places
 * or breaks a pipe right above or below, so a piece picked with the wrench stays until the stack itself changes.
 */
public class TruckExhaustPipeBlock extends Block implements IWrenchable {
    public static final MapCodec<TruckExhaustPipeBlock> CODEC = simpleCodec(TruckExhaustPipeBlock::new);
    /** The side the clamps hold on to. */
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** The heat shield at the bottom of this block. */
    public static final BooleanProperty SHIELD = BooleanProperty.create("shield");
    /** The cut end at the top of this block, where the smoke comes out. */
    public static final BooleanProperty TIP = BooleanProperty.create("tip");

    private static final VoxelShape SHAPE_NORTH = box(5, 0, 0, 11, 16, 7);
    private static final VoxelShape SHAPE_EAST = box(9, 0, 5, 16, 16, 11);
    private static final VoxelShape SHAPE_SOUTH = box(5, 0, 9, 11, 16, 16);
    private static final VoxelShape SHAPE_WEST = box(0, 0, 5, 7, 16, 11);

    public TruckExhaustPipeBlock(Properties properties) {
        super(properties);
        registerDefaultState(withPiece(defaultBlockState().setValue(FACING, Direction.NORTH), ExhaustPipePiece.SINGLE));
    }

    @Override
    protected MapCodec<TruckExhaustPipeBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, SHIELD, TIP);
    }

    public static ExhaustPipePiece piece(BlockState state) {
        return new ExhaustPipePiece(state.getValue(SHIELD), state.getValue(TIP));
    }

    public static BlockState withPiece(BlockState state, ExhaustPipePiece piece) {
        return state.setValue(SHIELD, piece.shield()).setValue(TIP, piece.tip());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(FACING, placementFacing(context, position));

        return withPiece(state, joinedPiece(context.getLevel(), position));
    }

    /**
     * Clamps towards the block the player clicked on, so a pipe placed against the cab holds on to it. Placed on top of
     * or under another pipe, it turns the same way. Else away from the player, who looks at the cab.
     */
    private static Direction placementFacing(BlockPlaceContext context, BlockPos position) {
        Direction clickedFace = context.getClickedFace();

        if (clickedFace.getAxis().isHorizontal()) {
            return clickedFace.getOpposite();
        }

        BlockState clickedState = context.getLevel().getBlockState(position.relative(clickedFace.getOpposite()));

        if (clickedState.getBlock() instanceof TruckExhaustPipeBlock) {
            return clickedState.getValue(FACING);
        }

        return context.getHorizontalDirection();
    }

    private static ExhaustPipePiece joinedPiece(LevelReader level, BlockPos position) {
        return ExhaustPipePiece.joined(isPipe(level.getBlockState(position.above())),
            isPipe(level.getBlockState(position.below())));
    }

    private static boolean isPipe(BlockState state) {
        return state.getBlock() instanceof TruckExhaustPipeBlock;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos position, BlockState state, LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, position, state, placer, stack);

        // only a pipe placed from an item: a schematicannon print, a clone or a truck put back down keeps its pieces
        if (level.isClientSide) {
            return;
        }

        rejoin(level, position.above());
        rejoin(level, position.below());
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, position, newState, movedByPiston);

        // a truck that is picked up keeps its pieces
        if (level.isClientSide || movedByPiston || isPipe(newState)) {
            return;
        }

        rejoin(level, position.above());
        rejoin(level, position.below());
    }

    /** Gives the pipe at this position, if any, the piece of its place in the stack. */
    private static void rejoin(Level level, BlockPos position) {
        BlockState state = level.getBlockState(position);

        if (!isPipe(state)) {
            return;
        }

        BlockState joined = withPiece(state, joinedPiece(level, position));

        if (joined == state) {
            return;
        }

        level.setBlock(position, joined, UPDATE_ALL);
    }

    /** Switches to the next piece. Create's default would turn the clamps on a top or bottom click instead. */
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        level.setBlock(position, withPiece(state, piece(state).next()), UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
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
