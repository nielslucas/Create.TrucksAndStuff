package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A Truck Steel Deck Step for the trailer's raised deck beside the Truck Kingpin: that deck lies in the bottom half of
 * the block above. The raised step stands one block lower and reaches 4 px up into the block above it, from that deck
 * (y 16-20) in one slope down to a deck in its own bottom half. The raised deck, diagonally above it, draws no side beam
 * toward it ({@link TruckFlatbedBlock} looks under its open side for a raised step).
 */
public class TruckSteelDeckRaisedStepBlock extends TruckSteelDeckStepBlock {
    public static final MapCodec<TruckSteelDeckRaisedStepBlock> CODEC = simpleCodec(TruckSteelDeckRaisedStepBlock::new);

    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Direction.class);

    static {
        for (Direction facing : Direction.Plane.HORIZONTAL) {
            // drawn for south (downhill toward +z): 4 px stairs along the slope, so a player walks up it
            SHAPES.put(facing, DeckShapes.turned(facing.get2DDataValue(),
                new double[] {0, 12, 0, 16, 18, 4},
                new double[] {0, 8, 4, 16, 14, 8},
                new double[] {0, 4, 8, 16, 10, 12},
                new double[] {0, 0, 12, 16, 6, 16}));
        }
    }

    public TruckSteelDeckRaisedStepBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TruckSteelDeckRaisedStepBlock> codec() {
        return CODEC;
    }

    /** The bottom-half deck downhill; the raised deck uphill is not beside it but one block up. */
    @Override
    public boolean meetsDeck(BlockState state, Direction side, Half half) {
        return side == state.getValue(FACING) && half == Half.BOTTOM;
    }

    /** Whether a deck in the block above this step's uphill neighbour runs on into it. */
    static boolean meetsRaisedDeck(BlockState state, Direction deckSide) {
        return state.getBlock() instanceof TruckSteelDeckRaisedStepBlock && state.getValue(FACING) == deckSide;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos position, BlockState oldState, boolean movedByPiston) {
        super.onPlace(state, level, position, oldState, movedByPiston);
        refreshRaisedDeck(level, position, state);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos position, BlockState newState, boolean movedByPiston) {
        super.onRemove(state, level, position, newState, movedByPiston);
        refreshRaisedDeck(level, position, state);
    }

    // the raised deck is diagonal to the step, so it hears nothing of it: tell it when the step comes, goes or turns
    private static void refreshRaisedDeck(Level level, BlockPos position, BlockState state) {
        BlockPos deckPosition = position.above().relative(state.getValue(FACING).getOpposite());
        BlockState deckState = level.getBlockState(deckPosition);

        if (!(deckState.getBlock() instanceof TruckFlatbedBlock)) {
            return;
        }

        BlockState refreshed = Block.updateFromNeighbourShapes(deckState, level, deckPosition);

        if (refreshed == deckState) {
            return;
        }

        level.setBlock(deckPosition, refreshed, Block.UPDATE_ALL);
    }
}
