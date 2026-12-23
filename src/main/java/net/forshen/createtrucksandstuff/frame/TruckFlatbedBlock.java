package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import java.util.List;
import java.util.Map;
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
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The load floor of a flatbed truck: a plate of planks half a slab thick, in the bottom or the top of its block like a
 * slab. The planks run along the truck. Flatbeds side by side at the same height make one floor; only the open sides get
 * the steel side beam with its reflector stripe.
 */
public class TruckFlatbedBlock extends Block implements ExtendablePart {
    public static final MapCodec<TruckFlatbedBlock> CODEC = simpleCodec(TruckFlatbedBlock::new);
    public static final EnumProperty<Half> HALF = BlockStateProperties.HALF;
    public static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    /** Per world side: whether the floor runs on into a flatbed there. */
    public static final BooleanProperty NORTH = BlockStateProperties.NORTH;
    public static final BooleanProperty EAST = BlockStateProperties.EAST;
    public static final BooleanProperty SOUTH = BlockStateProperties.SOUTH;
    public static final BooleanProperty WEST = BlockStateProperties.WEST;
    private static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;

    private static final VoxelShape BOTTOM_PLATE = box(0, 0, 0, 16, 4, 16);
    private static final VoxelShape TOP_PLATE = box(0, 12, 0, 16, 16, 16);

    public TruckFlatbedBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState()
            .setValue(HALF, Half.BOTTOM)
            .setValue(AXIS, Direction.Axis.Z)
            .setValue(NORTH, false)
            .setValue(EAST, false)
            .setValue(SOUTH, false)
            .setValue(WEST, false));
    }

    @Override
    protected MapCodec<TruckFlatbedBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(HALF, AXIS, NORTH, EAST, SOUTH, WEST);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(HALF, placementHalf(context, position));

        return withJoins(state.setValue(AXIS, placementAxis(context, position, state.getValue(HALF))), context.getLevel(),
            position);
    }

    private static BlockState withJoins(BlockState state, BlockGetter level, BlockPos position) {
        BlockState joined = state;

        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = level.getBlockState(position.relative(side));

            joined = joined.setValue(JOINED.get(side), joins(state, neighbourState, side, level, position));
        }

        return joined;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos position,
        Player player, InteractionHand hand, BlockHitResult hit) {
        return PartPlacementHelper.extend(stack, state, level, position, player, hand, hit);
    }

    // only the edge the player points at: a floor that is shut in there must not grow somewhere else
    @Override
    public List<Direction> growSides(BlockState state, BlockPos position, Vec3 hit) {
        return IPlacementHelper.orderedByDistanceExceptAxis(position, hit, Direction.Axis.Y).subList(0, 1);
    }

    @Override
    public boolean inRow(BlockState clicked, BlockState other) {
        return other.getBlock() instanceof TruckFlatbedBlock && other.getValue(HALF) == clicked.getValue(HALF);
    }

    @Override
    public BlockState grownState(BlockState placed, BlockState clicked, BlockGetter level, BlockPos position) {
        return withJoins(placed.setValue(HALF, clicked.getValue(HALF)).setValue(AXIS, clicked.getValue(AXIS)), level, position);
    }

    /** Like a slab: on a block's top in the bottom half, under a block in the top half, else the half that was hit. */
    static Half placementHalf(BlockPlaceContext context, BlockPos position) {
        Direction clickedFace = context.getClickedFace();

        if (clickedFace == Direction.UP) {
            return Half.BOTTOM;
        }

        if (clickedFace == Direction.DOWN) {
            return Half.TOP;
        }

        return context.getClickLocation().y - position.getY() > 0.5 ? Half.TOP : Half.BOTTOM;
    }

    /**
     * Along the truck: the axis of the truck frame under a flatbed in the bottom half, else of a flatbed next to it at the
     * same height. With neither, the way the player looks, since a player lays the floor walking along the truck.
     */
    private static Direction.Axis placementAxis(BlockPlaceContext context, BlockPos position, Half half) {
        BlockState belowState = context.getLevel().getBlockState(position.below());

        if (half == Half.BOTTOM && belowState.getBlock() instanceof TruckFrameBlock) {
            return belowState.getValue(TruckFrameBlock.AXIS);
        }

        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = context.getLevel().getBlockState(position.relative(side));

            if (neighbourState.getBlock() instanceof TruckFlatbedBlock && neighbourState.getValue(HALF) == half) {
                return neighbourState.getValue(AXIS);
            }
        }

        return context.getHorizontalDirection().getAxis();
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbourState,
        LevelAccessor level, BlockPos position, BlockPos neighbourPosition) {
        if (direction.getAxis().isVertical()) {
            return state;
        }

        return state.setValue(JOINED.get(direction), joins(state, neighbourState, direction, level, position));
    }

    /**
     * The floor runs on into a flatbed at the same height, whichever way its planks run, and into a deck piece (corner,
     * step) that meets a deck at this height on that side. A deck in the bottom half also runs on into a Truck Steel Deck
     * Raised Step under that side's neighbour, sloping down away from it.
     */
    private static boolean joins(BlockState state, BlockState neighbourState, Direction side, BlockGetter level,
        BlockPos position) {
        BlockState underNeighbour = level.getBlockState(position.relative(side).below());

        if (state.getValue(HALF) == Half.BOTTOM && TruckSteelDeckRaisedStepBlock.meetsRaisedDeck(underNeighbour, side)) {
            return true;
        }

        if (neighbourState.getBlock() instanceof DeckJoint joint) {
            return joint.meetsDeck(neighbourState, side.getOpposite(), state.getValue(HALF));
        }

        return neighbourState.getBlock() instanceof TruckFlatbedBlock && neighbourState.getValue(HALF) == state.getValue(HALF);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return state.getValue(HALF) == Half.TOP ? TOP_PLATE : BOTTOM_PLATE;
    }

    @Override
    protected boolean useShapeForLightOcclusion(BlockState state) {
        return true;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state.setValue(AXIS, rotation.rotate(Direction.get(Direction.AxisDirection.POSITIVE,
            state.getValue(AXIS))).getAxis());

        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = turned.setValue(JOINED.get(rotation.rotate(side)), state.getValue(JOINED.get(side)));
        }

        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;

        for (Direction side : Direction.Plane.HORIZONTAL) {
            mirrored = mirrored.setValue(JOINED.get(mirror.mirror(side)), state.getValue(JOINED.get(side)));
        }

        return mirrored;
    }
}
