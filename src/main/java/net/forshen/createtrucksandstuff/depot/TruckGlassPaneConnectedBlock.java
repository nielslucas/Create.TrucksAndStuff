package net.forshen.createtrucksandstuff.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * The Truck Glass Pane after a wrench click: a pane that joins its neighbours like a vanilla glass pane, a post with an
 * arm of half a block to every pane, wall or solid block next to it. A rim of truck casing runs along the top and
 * bottom where the window ends, and the post is casing wherever the window turns or ends. Has no item of its own: it
 * drops the Truck Glass Pane, and the wrench turns it back.
 */
public class TruckGlassPaneConnectedBlock extends IronBarsBlock implements IWrenchable {
    public static final MapCodec<TruckGlassPaneConnectedBlock> CODEC = simpleCodec(TruckGlassPaneConnectedBlock::new);
    static final BooleanProperty RIM_UP = BooleanProperty.create("rim_up");
    static final BooleanProperty RIM_DOWN = BooleanProperty.create("rim_down");

    public TruckGlassPaneConnectedBlock(BlockBehaviour.Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().setValue(RIM_UP, false).setValue(RIM_DOWN, false));
    }

    @Override
    public MapCodec<TruckGlassPaneConnectedBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);
        builder.add(RIM_UP, RIM_DOWN);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return withNeighbours(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    // the state this pane takes at a position: arms and rims worked out from the neighbours there
    BlockState withNeighbours(BlockState state, BlockGetter level, BlockPos position) {
        BlockState result = state;

        for (Direction direction : Direction.values()) {
            BlockPos neighborPosition = position.relative(direction);

            result = withNeighbour(result, direction, level.getBlockState(neighborPosition), level, neighborPosition);
        }

        return result;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighborState, LevelAccessor level,
        BlockPos position, BlockPos neighborPosition) {
        BlockState updated = super.updateShape(state, direction, neighborState, level, position, neighborPosition);

        return withNeighbour(updated, direction, neighborState, level, neighborPosition);
    }

    // an arm goes to whatever a vanilla pane joins, to a flat Truck Glass Pane standing in line with it, and to a half
    // Edge Pane that it meets at its cut end. Above
    // and below, a rim of casing goes on where no truck glass pane goes on
    private BlockState withNeighbour(BlockState state, Direction direction, BlockState neighbor, BlockGetter level,
        BlockPos neighborPosition) {
        if (direction == Direction.UP) {
            return state.setValue(RIM_UP, !goesOnInto(neighbor));
        }

        if (direction == Direction.DOWN) {
            return state.setValue(RIM_DOWN, !goesOnInto(neighbor));
        }

        boolean vanillaArm = attachsTo(neighbor, neighbor.isFaceSturdy(level, neighborPosition, direction.getOpposite()));
        boolean flatArm = neighbor.getBlock() instanceof TruckGlassPaneBlock && TruckGlassPaneBlock.standsAcross(neighbor, direction);
        boolean halfArm = neighbor.getBlock() instanceof TruckGlassHalfEdgePaneBlock
            && neighbor.getValue(TruckGlassHalfEdgePaneBlock.FACING) == direction.getOpposite();

        return state.setValue(PROPERTY_BY_DIRECTION.get(direction), vanillaArm || flatArm || halfArm);
    }

    private boolean goesOnInto(BlockState neighbor) {
        return neighbor.is(this) || neighbor.is(TruckDepots.flatPane(this));
    }

    // the wrench turns the pane back into a flat sheet: along its arms when they make one straight line, else facing
    // the player
    @Override
    public InteractionResult onWrenched(BlockState state, UseOnContext context) {
        Level level = context.getLevel();
        BlockPos position = context.getClickedPos();
        boolean alongX = state.getValue(EAST) || state.getValue(WEST);
        boolean alongZ = state.getValue(NORTH) || state.getValue(SOUTH);
        Direction.Axis axis = context.getHorizontalDirection().getAxis();

        if (alongX != alongZ) {
            axis = alongX ? Direction.Axis.Z : Direction.Axis.X;
        }

        TruckGlassPaneBlock flat = TruckDepots.flatPane(this);

        level.setBlock(position, flat.placedState(level, position, axis, state.getValue(WATERLOGGED)), Block.UPDATE_ALL);
        IWrenchable.playRotateSound(level, position);

        return InteractionResult.SUCCESS;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos position, BlockState state) {
        return new ItemStack(TruckDepots.flatPane(this));
    }
}
