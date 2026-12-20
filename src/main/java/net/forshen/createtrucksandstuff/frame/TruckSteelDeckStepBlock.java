package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Where a trailer's raised deck drops to its low deck: inside one block, from a deck in the top half to a deck in the
 * bottom half, sloping down toward {@link #FACING}. Steps side by side with the same facing make one wide step; only its
 * outer sides get the side beam, following the slope. {@link #LEFT} and {@link #RIGHT} are seen looking downhill.
 */
public class TruckSteelDeckStepBlock extends Block implements IWrenchable, DeckJoint {
    public static final MapCodec<TruckSteelDeckStepBlock> CODEC = simpleCodec(TruckSteelDeckStepBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    /** Whether a step with the same facing is next to it on that side. */
    public static final BooleanProperty LEFT = BooleanProperty.create("left");
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // drawn for south (downhill toward +z): 4 px stairs under the slope, so a player walks up it
            SHAPES.put(facing, DeckShapes.turned(facing.get2DDataValue(),
                new double[] {0, 12, 0, 16, 16, 8},
                new double[] {0, 4, 8, 16, 12, 12},
                new double[] {0, 0, 12, 16, 8, 16}));
        }
    }

    public TruckSteelDeckStepBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(FACING, Direction.SOUTH).setValue(LEFT, false)
            .setValue(RIGHT, false));
    }

    @Override
    protected MapCodec<? extends TruckSteelDeckStepBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LEFT, RIGHT);
    }

    /** Downhill is the way the player looks: they stand on the raised deck, looking back along the trailer. */
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection());

        return withSides(state, context.getLevel(), context.getClickedPos());
    }

    private static BlockState withSides(BlockState state, LevelAccessor level, BlockPos position) {
        Direction facing = state.getValue(FACING);
        BlockState leftNeighbour = level.getBlockState(position.relative(facing.getCounterClockWise()));
        BlockState rightNeighbour = level.getBlockState(position.relative(facing.getClockWise()));

        return state.setValue(LEFT, joins(state, leftNeighbour)).setValue(RIGHT, joins(state, rightNeighbour));
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
        LevelAccessor level, BlockPos position, BlockPos neighbourPosition) {
        Direction facing = state.getValue(FACING);

        if (direction == facing.getCounterClockWise()) {
            return state.setValue(LEFT, joins(state, neighbourState));
        }

        if (direction == facing.getClockWise()) {
            return state.setValue(RIGHT, joins(state, neighbourState));
        }

        return state;
    }

    // only steps of the same kind (a step and a raised step have other slopes) with the same facing
    private static boolean joins(BlockState state, BlockState neighbourState) {
        return neighbourState.getBlock().getClass() == state.getBlock().getClass()
            && neighbourState.getValue(FACING) == state.getValue(FACING);
    }

    /** The top-half deck uphill of it, the bottom-half deck downhill. */
    @Override
    public boolean meetsDeck(BlockState state, Direction side, Half half) {
        Direction facing = state.getValue(FACING);

        if (side == facing.getOpposite()) {
            return half == Half.TOP;
        }

        return side == facing && half == Half.BOTTOM;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        BlockState turned = state.setValue(FACING, state.getValue(FACING).getClockWise());

        level.setBlock(position, withSides(turned, level, position), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    // a mirror turns looking downhill around: what was on the left is on the right
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)))
            .setValue(LEFT, state.getValue(RIGHT))
            .setValue(RIGHT, state.getValue(LEFT));
    }
}
