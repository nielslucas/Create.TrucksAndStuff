package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Truck Casing slab with the casing border. The wrench turns a half slab into a quarter: half as high and half as
 * wide, against one side of the block. Each wrench turns it to the next side, clockwise seen from above, and after the
 * west side back into a slab. A double slab stays as it is.
 */
public class ConnectedTruckCasingSlabBlock extends SlabBlock implements IWrenchable {
    public static final EnumProperty<Quarter> QUARTER = EnumProperty.create("quarter", Quarter.class);

    private static final VoxelShape BOTTOM_NORTH = Block.box(0, 0, 0, 16, 8, 8);
    private static final VoxelShape BOTTOM_EAST = Block.box(8, 0, 0, 16, 8, 16);
    private static final VoxelShape BOTTOM_SOUTH = Block.box(0, 0, 8, 16, 8, 16);
    private static final VoxelShape BOTTOM_WEST = Block.box(0, 0, 0, 8, 8, 16);
    private static final VoxelShape TOP_NORTH = Block.box(0, 8, 0, 16, 16, 8);
    private static final VoxelShape TOP_EAST = Block.box(8, 8, 0, 16, 16, 16);
    private static final VoxelShape TOP_SOUTH = Block.box(0, 8, 8, 16, 16, 16);
    private static final VoxelShape TOP_WEST = Block.box(0, 8, 0, 8, 16, 16);

    public ConnectedTruckCasingSlabBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(QUARTER, Quarter.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(QUARTER);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        Quarter quarter = state.getValue(QUARTER);

        if (quarter == Quarter.NONE || state.getValue(TYPE) == SlabType.DOUBLE) {
            return super.getShape(state, level, position, context);
        }

        boolean top = state.getValue(TYPE) == SlabType.TOP;

        return switch (quarter) {
            case NORTH -> top ? TOP_NORTH : BOTTOM_NORTH;
            case EAST -> top ? TOP_EAST : BOTTOM_EAST;
            case SOUTH -> top ? TOP_SOUTH : BOTTOM_SOUTH;
            default -> top ? TOP_WEST : BOTTOM_WEST;
        };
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

        level.setBlock(position, state.setValue(QUARTER, state.getValue(QUARTER).next()), Block.UPDATE_ALL);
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

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Quarter quarter = state.getValue(QUARTER);

        if (quarter == Quarter.NONE) {
            return state;
        }

        return state.setValue(QUARTER, Quarter.of(mirror.mirror(quarter.side)));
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
