package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.List;
import net.createmod.catnip.placement.IPlacementHelper;
import net.forshen.createtrucksandstuff.part.ExtendablePart;
import net.forshen.createtrucksandstuff.part.PartPlacementHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A ribbed fuel tank hanging on the side of the truck chassis, placed beside the truck frame. Decoration only: it holds
 * no fuel. Like the fender it joins its neighbours: tanks in a row along their axis make one long tank, with an end cap
 * on each side that has no tank next to it. The wrench switches a cover plate on top on and off: the Truck Fender's
 * plate, so it closes the gap up to the body and lines up with the fenders beside it.
 */
public class TruckFuelTankBlock extends Block implements IWrenchable, ExtendablePart {
    public static final MapCodec<TruckFuelTankBlock> CODEC = simpleCodec(TruckFuelTankBlock::new);
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** A tank joins on the model's north or south end; see {@link AxisEnds} for where that is in the world. */
    public static final BooleanProperty JOINED_NORTH = BooleanProperty.create("joined_north");
    public static final BooleanProperty JOINED_SOUTH = BooleanProperty.create("joined_south");
    public static final BooleanProperty PANEL = BooleanProperty.create("panel");

    // under the frame rails, the caps reach the block's ends
    private static final VoxelShape TANK_Z = box(2, 2, 0, 14, 14, 16);
    private static final VoxelShape TANK_X = box(0, 2, 2, 16, 14, 14);
    // the cover plate: the Truck Fender's plate
    private static final VoxelShape PANEL_Z = box(1, 14, 0, 15, 16, 16);
    private static final VoxelShape PANEL_X = box(0, 14, 1, 16, 16, 15);

    public TruckFuelTankBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(JOINED_NORTH, false)
            .setValue(JOINED_SOUTH, false).setValue(PANEL, false));
    }

    @Override
    protected MapCodec<TruckFuelTankBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, JOINED_NORTH, JOINED_SOUTH, PANEL);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();

        return withJoins(defaultBlockState().setValue(AXIS, placementAxis(context, position)), context.getLevel(), position);
    }

    private static BlockState withJoins(BlockState state, BlockGetter level, BlockPos position) {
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

    /**
     * Along the truck: the axis of a truck frame, fender or tank next to it. With none, across the player's view, since a
     * player places tanks standing beside the truck and looking at its side.
     */
    private static Direction.Axis placementAxis(BlockPlaceContext context, BlockPos position) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = context.getLevel().getBlockState(position.relative(side));
            Block neighbour = neighbourState.getBlock();

            if (neighbour instanceof TruckFrameBlock || neighbour instanceof TruckFenderBlock
                || neighbour instanceof TruckFuelTankBlock) {
                return neighbourState.getValue(AXIS);
            }
        }

        return context.getHorizontalDirection().getClockWise().getAxis();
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

    /** Tanks join when they run along the same axis. */
    private static boolean joins(BlockState state, BlockState neighbourState) {
        return neighbourState.getBlock() instanceof TruckFuelTankBlock && neighbourState.getValue(AXIS) == state.getValue(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean axisX = state.getValue(AXIS) == Direction.Axis.X;
        VoxelShape tank = axisX ? TANK_X : TANK_Z;

        if (!state.getValue(PANEL)) {
            return tank;
        }

        return Shapes.or(tank, axisX ? PANEL_X : PANEL_Z);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        level.setBlock(position, state.cycle(PANEL), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return AxisEnds.rotate(state, rotation, JOINED_NORTH, JOINED_SOUTH);
    }
}
