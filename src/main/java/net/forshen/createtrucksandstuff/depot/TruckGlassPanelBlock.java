package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * A pane of glass that stands on a block edge. Panes side by side join into one seamless window; a rim of truck casing
 * runs around where the window ends, and a corner where two panes meet gets one post.
 */
public class TruckGlassPanelBlock extends TruckBodyPanelBlock {
    public static final MapCodec<TruckGlassPanelBlock> CODEC = simpleCodec(TruckGlassPanelBlock::new);
    private static final BooleanProperty RIM_NORTH = BooleanProperty.create("rim_north");
    private static final BooleanProperty RIM_EAST = BooleanProperty.create("rim_east");
    private static final BooleanProperty RIM_SOUTH = BooleanProperty.create("rim_south");
    private static final BooleanProperty RIM_WEST = BooleanProperty.create("rim_west");
    private static final BooleanProperty RIM_UP = BooleanProperty.create("rim_up");
    private static final BooleanProperty RIM_DOWN = BooleanProperty.create("rim_down");

    public TruckGlassPanelBlock(BlockBehaviour.Properties properties) {
        super(properties);
        BlockState state = defaultBlockState();

        for (Direction direction : DIRECTIONS) {
            state = state.setValue(rim(direction), false);
        }

        registerDefaultState(state);
    }

    @Override
    protected MapCodec<TruckBodyPanelBlock> codec() {
        return (MapCodec<TruckBodyPanelBlock>) (MapCodec<?>) CODEC;
    }

    private static BooleanProperty rim(Direction direction) {
        return switch (direction) {
            case NORTH -> RIM_NORTH;
            case EAST -> RIM_EAST;
            case SOUTH -> RIM_SOUTH;
            case WEST -> RIM_WEST;
            case UP -> RIM_UP;
            case DOWN -> RIM_DOWN;
        };
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RIM_NORTH, RIM_EAST, RIM_SOUTH, RIM_WEST, RIM_UP, RIM_DOWN);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);

        if (state == null || !state.is(this)) {
            return state;
        }

        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();

        for (Direction direction : DIRECTIONS) {
            state = state.setValue(rim(direction), isRim(state, direction, level.getBlockState(position.relative(direction))));
        }

        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        BlockState updated = super.updateShape(state, direction, neighborState, level, position, neighborPosition);

        return updated.setValue(rim(direction), isRim(updated, direction, neighborState));
    }

    // a pane gets a rim of casing on the side where the glass ends. It goes on without a rim into a pane on the same face
    // of the next block, and into a pane there that stands across it: that pane draws the rim of the corner
    private boolean isRim(BlockState state, Direction side, BlockState neighbor) {
        for (Direction face : DIRECTIONS) {
            if (face.getAxis() == side.getAxis() || !hasFace(state, face)) {
                continue;
            }

            boolean goesOn = neighbor.is(this) && (hasFace(neighbor, face) || hasFace(neighbor, side.getOpposite()));

            if (!goesOn) {
                return true;
            }
        }

        return false;
    }
}
