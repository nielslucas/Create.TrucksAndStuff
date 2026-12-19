package net.forshen.createtrucksandstuff.frame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import org.jetbrains.annotations.Nullable;

/**
 * A Truck Steel Deck Raised Step and the raised deck it climbs to meet only along an edge: the deck is one block up and
 * one block uphill. Create joins blocks through shared faces only, so for glue and assembly the two are linked here.
 */
public final class RaisedStepLink {
    private RaisedStepLink() {
    }

    /** The block across the diagonal from a Raised Step or a raised deck, or null when there is none. */
    @Nullable
    public static BlockPos partner(BlockGetter level, BlockPos position) {
        BlockState state = level.getBlockState(position);

        if (state.getBlock() instanceof TruckSteelDeckRaisedStepBlock) {
            BlockPos deck = position.above().relative(state.getValue(TruckSteelDeckStepBlock.FACING).getOpposite());

            return isBottomHalfDeck(level.getBlockState(deck)) ? deck : null;
        }

        if (!isBottomHalfDeck(state)) {
            return null;
        }

        for (Direction downhill : Direction.Plane.HORIZONTAL) {
            BlockPos step = position.below().relative(downhill);

            if (TruckSteelDeckRaisedStepBlock.meetsRaisedDeck(level.getBlockState(step), downhill)) {
                return step;
            }
        }

        return null;
    }

    private static boolean isBottomHalfDeck(BlockState state) {
        if (state.getBlock() instanceof TruckFlatbedBlock) {
            return state.getValue(TruckFlatbedBlock.HALF) == Half.BOTTOM;
        }

        return state.getBlock() instanceof TruckSteelDeckCornerBlock && state.getValue(TruckSteelDeckCornerBlock.HALF) == Half.BOTTOM;
    }
}
