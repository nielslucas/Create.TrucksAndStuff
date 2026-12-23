package net.forshen.createtrucksandstuff.frame;

import java.util.List;
import net.createmod.catnip.placement.IPlacementHelper;
import net.forshen.createtrucksandstuff.part.ExtendablePart;
import net.forshen.createtrucksandstuff.part.PartPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A part beside the truck frame that joins its neighbours like a fence: parts of the same kind in a row along their axis
 * make one long part. The model changes at its two ends, see {@link AxisEnds}.
 */
public abstract class JoinedRowBlock extends Block implements ExtendablePart, AlongTruck {
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** A part joins on the model's north or south end; see {@link AxisEnds} for where that is in the world. */
    public static final BooleanProperty JOINED_NORTH = BooleanProperty.create("joined_north");
    public static final BooleanProperty JOINED_SOUTH = BooleanProperty.create("joined_south");

    protected JoinedRowBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(JOINED_NORTH, false)
            .setValue(JOINED_SOUTH, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, JOINED_NORTH, JOINED_SOUTH);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();

        return withJoins(defaultBlockState().setValue(AXIS, AlongTruck.placementAxis(context)), context.getLevel(), position);
    }

    private BlockState withJoins(BlockState state, BlockGetter level, BlockPos position) {
        Direction modelNorth = AxisEnds.modelNorth(state.getValue(AXIS));
        BlockState northNeighbour = level.getBlockState(position.relative(modelNorth));
        BlockState southNeighbour = level.getBlockState(position.relative(modelNorth.getOpposite()));

        return state
            .setValue(JOINED_NORTH, joins(state, northNeighbour))
            .setValue(JOINED_SOUTH, joins(state, southNeighbour));
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        return PartPlacementHelper.extend(stack, state, level, position, player, hand, hit);
    }

    @Override
    public List<Direction> growSides(BlockState state, BlockPos position, Vec3 hit) {
        return IPlacementHelper.orderedByDistanceOnlyAxis(position, hit, state.getValue(AXIS));
    }

    @Override
    public boolean inRow(BlockState clicked, BlockState other) {
        return joins(clicked, other);
    }

    @Override
    public BlockState grownState(BlockState placed, BlockState clicked, BlockGetter level, BlockPos position) {
        return withJoins(placed.setValue(AXIS, clicked.getValue(AXIS)), level, position);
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

    /** Parts join when they are the same kind, in any look or length, and run along the same axis. */
    private boolean joins(BlockState state, BlockState neighbourState) {
        return neighbourState.getBlock().getClass() == getClass() && neighbourState.getValue(AXIS) == state.getValue(AXIS);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return AxisEnds.rotate(state, rotation, JOINED_NORTH, JOINED_SOUTH);
    }
}
