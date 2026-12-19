package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Truck Casing slab with the casing border. The wrench turns a half slab into a quarter: half as high and half as
 * wide, against one side of the block. Each wrench turns it to the next side, clockwise seen from above, and after the
 * west side back into a slab. A double slab stays as it is.
 * <p>
 * Where two rows of quarters meet, the quarter in the corner takes a corner shape, the way the top of a stair does:
 * outer is the cube where both rows overlap, inner is both quarters together.
 */
public class ConnectedTruckCasingSlabBlock extends SlabBlock implements IWrenchable {
    public static final EnumProperty<Quarter> QUARTER = EnumProperty.create("quarter", Quarter.class);
    public static final EnumProperty<StairsShape> SHAPE = StairBlock.SHAPE;

    private final Map<BlockState, VoxelShape> quarterShapes = new HashMap<>();

    public ConnectedTruckCasingSlabBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(QUARTER, Quarter.NONE).setValue(SHAPE, StairsShape.STRAIGHT));

        for (BlockState state : getStateDefinition().getPossibleStates()) {
            if (isQuarter(state)) {
                quarterShapes.put(state, buildQuarterShape(state));
            }
        }
    }

    /** The sides a quarter lies against: one for a straight quarter, two for a corner, none for a slab. */
    public static List<Direction> sides(BlockState state) {
        if (!isQuarter(state)) {
            return List.of();
        }

        Direction side = state.getValue(QUARTER).side;

        return switch (state.getValue(SHAPE)) {
            case STRAIGHT -> List.of(side);
            case INNER_LEFT, OUTER_LEFT -> List.of(side, side.getCounterClockWise());
            default -> List.of(side, side.getClockWise());
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(QUARTER, SHAPE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        VoxelShape quarterShape = quarterShapes.get(state);

        return quarterShape != null ? quarterShape : super.getShape(state, level, position, context);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
                                     BlockPos position, BlockPos neighbourPosition) {
        BlockState updated = super.updateShape(state, direction, neighbour, level, position, neighbourPosition);

        if (!direction.getAxis().isHorizontal()) {
            return updated;
        }

        return updated.setValue(SHAPE, cornerShape(updated, level, position));
    }

    // a quarter does not take a second slab: the two would not make one full block
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return state.getValue(QUARTER) == Quarter.NONE && super.canBeReplaced(state, context);
    }

    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        if (state.getValue(TYPE) == SlabType.DOUBLE) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        BlockState turned = state.setValue(QUARTER, state.getValue(QUARTER).next());

        level.setBlock(position, turned.setValue(SHAPE, cornerShape(turned, level, position)), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    // a truck turns its blocks with it, so the quarter turns too
    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Quarter quarter = state.getValue(QUARTER);

        if (quarter == Quarter.NONE) {
            return state;
        }

        return state.setValue(QUARTER, Quarter.of(rotation.rotate(quarter.side)));
    }

    // a mirror turns a left corner into a right one
    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Quarter quarter = state.getValue(QUARTER);

        if (quarter == Quarter.NONE || mirror == Mirror.NONE) {
            return state;
        }

        StairsShape mirrored = switch (state.getValue(SHAPE)) {
            case STRAIGHT -> StairsShape.STRAIGHT;
            case INNER_LEFT -> StairsShape.INNER_RIGHT;
            case INNER_RIGHT -> StairsShape.INNER_LEFT;
            case OUTER_LEFT -> StairsShape.OUTER_RIGHT;
            case OUTER_RIGHT -> StairsShape.OUTER_LEFT;
        };

        return state.setValue(QUARTER, Quarter.of(mirror.mirror(quarter.side))).setValue(SHAPE, mirrored);
    }

    private static boolean isQuarter(BlockState state) {
        return state.getBlock() instanceof ConnectedTruckCasingSlabBlock && state.getValue(QUARTER) != Quarter.NONE
            && state.getValue(TYPE) != SlabType.DOUBLE;
    }

    // StairBlock's rule, with the side a quarter lies against as the stair's facing: a quarter across the row on the
    // closed side makes an outer corner, one on the open side an inner corner
    private static StairsShape cornerShape(BlockState state, BlockGetter level, BlockPos position) {
        if (!isQuarter(state)) {
            return StairsShape.STRAIGHT;
        }

        Direction side = state.getValue(QUARTER).side;
        BlockState behind = level.getBlockState(position.relative(side));

        if (isQuarter(behind) && behind.getValue(TYPE) == state.getValue(TYPE)) {
            Direction behindSide = behind.getValue(QUARTER).side;

            if (behindSide.getAxis() != side.getAxis() && canTakeShape(state, level, position, behindSide.getOpposite())) {
                return behindSide == side.getCounterClockWise() ? StairsShape.OUTER_LEFT : StairsShape.OUTER_RIGHT;
            }
        }

        BlockState inFront = level.getBlockState(position.relative(side.getOpposite()));

        if (!isQuarter(inFront) || inFront.getValue(TYPE) != state.getValue(TYPE)) {
            return StairsShape.STRAIGHT;
        }

        Direction inFrontSide = inFront.getValue(QUARTER).side;

        if (inFrontSide.getAxis() == side.getAxis() || !canTakeShape(state, level, position, inFrontSide)) {
            return StairsShape.STRAIGHT;
        }

        return inFrontSide == side.getCounterClockWise() ? StairsShape.INNER_LEFT : StairsShape.INNER_RIGHT;
    }

    // a quarter of the same row beside it keeps the row straight
    private static boolean canTakeShape(BlockState state, BlockGetter level, BlockPos position, Direction direction) {
        BlockState beside = level.getBlockState(position.relative(direction));

        return !isQuarter(beside) || beside.getValue(QUARTER) != state.getValue(QUARTER)
            || beside.getValue(TYPE) != state.getValue(TYPE);
    }

    private static VoxelShape buildQuarterShape(BlockState state) {
        boolean top = state.getValue(TYPE) == SlabType.TOP;
        List<Direction> sides = sides(state);
        VoxelShape shape = quarterBox(sides.get(0), top);

        if (sides.size() == 1) {
            return shape;
        }

        VoxelShape other = quarterBox(sides.get(1), top);
        boolean outer = state.getValue(SHAPE) == StairsShape.OUTER_LEFT || state.getValue(SHAPE) == StairsShape.OUTER_RIGHT;

        return outer ? Shapes.join(shape, other, BooleanOp.AND) : Shapes.or(shape, other);
    }

    private static VoxelShape quarterBox(Direction side, boolean top) {
        double minY = top ? 8 : 0;

        return switch (side) {
            case NORTH -> Block.box(0, minY, 0, 16, minY + 8, 8);
            case EAST -> Block.box(8, minY, 0, 16, minY + 8, 16);
            case SOUTH -> Block.box(0, minY, 8, 16, minY + 8, 16);
            default -> Block.box(0, minY, 0, 8, minY + 8, 16);
        };
    }

    /** The side of the block a quarter lies against; NONE is a whole slab. */
    public enum Quarter implements StringRepresentable {
        NONE(null),
        NORTH(Direction.NORTH),
        EAST(Direction.EAST),
        SOUTH(Direction.SOUTH),
        WEST(Direction.WEST);

        public final Direction side;

        Quarter(Direction side) {
            this.side = side;
        }

        static Quarter of(Direction side) {
            return switch (side) {
                case NORTH -> NORTH;
                case EAST -> EAST;
                case SOUTH -> SOUTH;
                default -> WEST;
            };
        }

        // the order of the enum: a slab, then the sides clockwise seen from above, then a slab again
        Quarter next() {
            return values()[(ordinal() + 1) % values().length];
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
