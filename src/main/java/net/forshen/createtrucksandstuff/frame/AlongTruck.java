package net.forshen.createtrucksandstuff.frame;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/**
 * A chassis part whose horizontal axis runs along the truck: the frame, the fenders and the fuel tank. A part placed
 * beside one lines up with it.
 */
public interface AlongTruck {
    /**
     * The axis of a chassis part next to the place. With none, across the player's view, since a player places truck
     * parts standing beside the truck and looking at its side.
     */
    static Direction.Axis placementAxis(BlockPlaceContext context) {
        BlockPos position = context.getClickedPos();

        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockState neighbourState = context.getLevel().getBlockState(position.relative(side));

            if (neighbourState.getBlock() instanceof AlongTruck) {
                return neighbourState.getValue(BlockStateProperties.HORIZONTAL_AXIS);
            }
        }

        return context.getHorizontalDirection().getClockWise().getAxis();
    }
}
