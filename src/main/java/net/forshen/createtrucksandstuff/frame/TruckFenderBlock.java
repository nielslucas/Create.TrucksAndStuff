package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A truck fender over the tyres, placed beside the truck frame. Like a fence it joins its neighbours: fenders in a row
 * along their axis make one long fender. The Truck Fender stays inside its block: one with a fender on one side only is
 * the end of the row and curves down from that fender past the tyre, the others are a flat plate. The Half Block and
 * Full Block shape their open ends inside the block itself.
 */
public class TruckFenderBlock extends Block implements ExtendablePart {
    public static final MapCodec<TruckFenderBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
        Codec.BOOL.fieldOf("end_pieces").forGetter(block -> block.endPieces), propertiesCodec())
        .apply(instance, (endPieces, properties) -> new TruckFenderBlock(properties, endPieces)));
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** A fender joins on the model's north or south end; see {@link AxisEnds} for where that is in the world. */
    public static final BooleanProperty JOINED_NORTH = BooleanProperty.create("joined_north");
    public static final BooleanProperty JOINED_SOUTH = BooleanProperty.create("joined_south");

    private static final VoxelShape PLATE_Z = box(1, 14, 0, 15, 16, 16);
    private static final VoxelShape PLATE_X = box(0, 14, 1, 16, 16, 15);
    // an end piece: the slope and leg in the half next to the fender it joins
    private static final VoxelShape END_JOINED_NORTH = box(1, 0, 0, 15, 16, 9);
    private static final VoxelShape END_JOINED_SOUTH = box(1, 0, 7, 15, 16, 16);
    private static final VoxelShape END_JOINED_EAST = box(7, 0, 1, 16, 16, 15);
    private static final VoxelShape END_JOINED_WEST = box(0, 0, 1, 9, 16, 15);

    /** Whether a fender joined on one side only is a sloped end piece (the Truck Fender) instead of a plate. */
    private final boolean endPieces;

    public TruckFenderBlock(Properties properties, boolean endPieces) {
        super(properties);
        this.endPieces = endPieces;
        registerDefaultState(defaultBlockState().setValue(AXIS, Direction.Axis.Z).setValue(JOINED_NORTH, false)
            .setValue(JOINED_SOUTH, false));
    }

    @Override
    protected MapCodec<TruckFenderBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, JOINED_NORTH, JOINED_SOUTH);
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
     * Along the truck: the axis of a truck frame or fender next to it. With neither, across the player's view, since a
     * player places fenders standing beside the truck and looking at its side.
     */
    private static Direction.Axis placementAxis(BlockPlaceContext context, BlockPos position) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = context.getLevel().getBlockState(position.relative(side));

            if (neighbourState.getBlock() instanceof TruckFrameBlock || neighbourState.getBlock() instanceof TruckFenderBlock) {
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

    /** Fenders join when they run along the same axis. */
    private static boolean joins(BlockState state, BlockState neighbourState) {
        return neighbourState.getBlock() instanceof TruckFenderBlock && neighbourState.getValue(AXIS) == state.getValue(AXIS);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        boolean axisX = state.getValue(AXIS) == Direction.Axis.X;
        boolean joinedNorth = state.getValue(JOINED_NORTH);

        if (!endPieces || joinedNorth == state.getValue(JOINED_SOUTH)) {
            return axisX ? PLATE_X : PLATE_Z;
        }

        if (axisX) {
            return joinedNorth ? END_JOINED_EAST : END_JOINED_WEST;
        }

        return joinedNorth ? END_JOINED_NORTH : END_JOINED_SOUTH;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return AxisEnds.rotate(state, rotation, JOINED_NORTH, JOINED_SOUTH);
    }
}
