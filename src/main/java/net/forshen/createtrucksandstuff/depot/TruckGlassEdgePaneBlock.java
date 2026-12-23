package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.forshen.createtrucksandstuff.part.WrenchTurn;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import org.jetbrains.annotations.Nullable;

/**
 * A pane of glass that stands on a block edge. Panes side by side join into one seamless window; a rim of truck casing
 * runs around where the window ends, and a corner where two panes meet gets one post.
 */
public class TruckGlassEdgePaneBlock extends TruckBodyPanelBlock implements IWrenchable {
    public static final MapCodec<TruckGlassEdgePaneBlock> CODEC = simpleCodec(TruckGlassEdgePaneBlock::new);

    public TruckGlassEdgePaneBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(GlassRim.without(defaultBlockState()));
    }

    @Override
    protected MapCodec<TruckBodyPanelBlock> codec() {
        return (MapCodec<TruckBodyPanelBlock>) (MapCodec<?>) CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        GlassRim.addTo(builder);
    }

    @Nullable
    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = super.getStateForPlacement(context);

        if (state == null || !state.is(this)) {
            return state;
        }

        return withRims(state, context.getLevel(), context.getClickedPos());
    }

    // the Edge Pane standing on one side of its block, as the wrench turns a half pane back into it
    BlockState placedState(BlockGetter level, BlockPos position, Direction face, boolean waterlogged) {
        BlockState state = defaultBlockState().setValue(getFaceProperty(face), true)
            .setValue(BlockStateProperties.WATERLOGGED, waterlogged);

        return withRims(state, level, position);
    }

    private BlockState withRims(BlockState state, BlockGetter level, BlockPos position) {
        BlockState result = state;

        for (Direction direction : DIRECTIONS) {
            result = result.setValue(GlassRim.side(direction), isRim(result, direction, level.getBlockState(position.relative(direction))));
        }

        return result;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        BlockState updated = super.updateShape(state, direction, neighborState, level, position, neighborPosition);

        return updated.setValue(GlassRim.side(direction), isRim(updated, direction, neighborState));
    }

    // a pane gets a rim of casing on the side where the glass ends. It goes on without a rim into a pane on the same face
    // of the next block, into a pane there that stands across it (that pane draws the rim of the corner), and into a half
    // pane there on the same face that keeps the half next to this one
    private boolean isRim(BlockState state, Direction side, BlockState neighbor) {
        TruckGlassHalfEdgePaneBlock half = TruckDepots.halfEdgePane(this);

        for (Direction face : DIRECTIONS) {
            if (face.getAxis() == side.getAxis() || !hasFace(state, face)) {
                continue;
            }

            boolean goesOn = neighbor.is(this) && (hasFace(neighbor, face) || hasFace(neighbor, side.getOpposite()));
            boolean goesOnIntoHalf = neighbor.is(half) && neighbor.getValue(TruckGlassHalfEdgePaneBlock.FACING) == face
                && TruckGlassHalfEdgePaneBlock.keptEnd(neighbor) == side.getOpposite();

            if (!goesOn && !goesOnIntoHalf) {
                return true;
            }
        }

        return false;
    }

    // the wrench cuts a pane that stands alone on one side of its block to half its width, for a corner with a Truck
    // Glass Pane in the next block. A block with more panes than one, or one lying flat, stays as it is
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Direction facing = onlyFace(state);

        if (facing == null || !facing.getAxis().isHorizontal()) {
            return InteractionResult.PASS;
        }

        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        TruckGlassHalfEdgePaneBlock half = TruckDepots.halfEdgePane(this);
        boolean waterlogged = state.getValue(BlockStateProperties.WATERLOGGED);

        return WrenchTurn.apply(context, half.placedState(level, position, facing, true, waterlogged));
    }

    @Nullable
    private static Direction onlyFace(BlockState state) {
        Direction found = null;

        for (Direction face : DIRECTIONS) {
            if (!hasFace(state, face)) {
                continue;
            }

            if (found != null) {
                return null;
            }

            found = face;
        }

        return found;
    }
}
