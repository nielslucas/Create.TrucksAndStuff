package net.forshen.createtrucksandstuff.frame;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/**
 * For blocks whose model runs along a horizontal axis and changes at its two ends: the model is drawn along z and turned
 * 90 degrees for an x axis, so its north end points north along z and east along x.
 */
final class AxisEnds {
    private AxisEnds() {
    }

    /** The world direction of the model's north end. */
    static Direction modelNorth(Direction.Axis axis) {
        return axis == Direction.Axis.X ? Direction.EAST : Direction.NORTH;
    }

    /** Turns the axis, and swaps the two end flags when the model's north end ends up as the new south end. */
    static BlockState rotate(BlockState state, Rotation rotation, BooleanProperty north, BooleanProperty south) {
        Direction turnedNorth = rotation.rotate(modelNorth(state.getValue(BlockStateProperties.HORIZONTAL_AXIS)));
        Direction.Axis turnedAxis = turnedNorth.getAxis();
        boolean swapped = turnedNorth != modelNorth(turnedAxis);

        return state
            .setValue(BlockStateProperties.HORIZONTAL_AXIS, turnedAxis)
            .setValue(north, state.getValue(swapped ? south : north))
            .setValue(south, state.getValue(swapped ? north : south));
    }
}
