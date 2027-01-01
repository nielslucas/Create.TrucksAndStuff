package net.forshen.createtrucksandstuff.exhaust;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * An exhaust pipe in a heat shield. The shields of blocks on top of each other, turned the same way, join into one. A
 * shielded piece whose shield ends at one side overrides {@link #shieldReaches}.
 */
public class TruckHeatShieldBlock extends TruckExhaustPipeBlock {
    public static final MapCodec<TruckHeatShieldBlock> CODEC = simpleCodec(TruckHeatShieldBlock::new);
    /** The shield runs on into the block above. */
    public static final BooleanProperty SHIELD_ABOVE = BooleanProperty.create("shield_above");
    /** The shield runs on into the block below. */
    public static final BooleanProperty SHIELD_BELOW = BooleanProperty.create("shield_below");

    public TruckHeatShieldBlock(Properties properties) {
        super(properties);
        registerDefaultState(defaultBlockState().trySetValue(SHIELD_ABOVE, false).trySetValue(SHIELD_BELOW, false));
    }

    @Override
    protected MapCodec<? extends TruckHeatShieldBlock> codec() {
        return CODEC;
    }

    /** Whether the shield can run on through the top or the bottom. Asked while the block is being made: use no fields. */
    protected boolean shieldReaches(Direction side) {
        return side.getAxis().isVertical();
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        super.createBlockStateDefinition(builder);

        if (shieldReaches(Direction.UP)) {
            builder.add(SHIELD_ABOVE);
        }

        if (shieldReaches(Direction.DOWN)) {
            builder.add(SHIELD_BELOW);
        }
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return joined(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction direction, BlockState neighbour, LevelAccessor level,
        BlockPos position, BlockPos neighbourPosition) {
        BlockState updated = super.updateShape(state, direction, neighbour, level, position, neighbourPosition);

        if (!direction.getAxis().isVertical()) {
            return updated;
        }

        return joined(updated, level, position);
    }

    private static BlockState joined(BlockState state, BlockGetter level, BlockPos position) {
        return state.trySetValue(SHIELD_ABOVE, joins(state, level, position, Direction.UP))
            .trySetValue(SHIELD_BELOW, joins(state, level, position, Direction.DOWN));
    }

    private static boolean joins(BlockState state, BlockGetter level, BlockPos position, Direction side) {
        BlockState neighbour = level.getBlockState(position.relative(side));

        return neighbour.getBlock() instanceof TruckHeatShieldBlock shield && shield.shieldReaches(side.getOpposite())
            && neighbour.getValue(FACING) == state.getValue(FACING);
    }
}
