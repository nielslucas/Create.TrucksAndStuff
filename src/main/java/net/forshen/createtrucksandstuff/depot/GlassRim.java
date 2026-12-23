package net.forshen.createtrucksandstuff.depot;

import java.util.EnumMap;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;

/** The rim of truck casing around a glass pane: for each of the six sides, whether the window ends there. */
final class GlassRim {
    private static final Map<Direction, BooleanProperty> SIDES = Util.make(new EnumMap<>(Direction.class), sides -> {
        for (Direction side : Direction.values()) {
            sides.put(side, BooleanProperty.create("rim_" + side.getSerializedName()));
        }
    });

    private GlassRim() {
    }

    static BooleanProperty side(Direction side) {
        return SIDES.get(side);
    }

    static void addTo(StateDefinition.Builder<Block, BlockState> builder) {
        SIDES.values().forEach(builder::add);
    }

    /** The state without a rim on any side. */
    static BlockState without(BlockState state) {
        BlockState result = state;

        for (BooleanProperty side : SIDES.values()) {
            result = result.setValue(side, false);
        }

        return result;
    }
}
