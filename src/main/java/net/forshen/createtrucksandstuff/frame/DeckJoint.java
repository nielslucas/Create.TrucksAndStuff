package net.forshen.createtrucksandstuff.frame;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;

/**
 * A deck piece that a Truck Flatbed or Truck Steel Deck next to it runs on into, so the flatbed draws no side beam on
 * that side: the straight sides of the Truck Steel Deck Corner, the ends of the Truck Steel Deck Step, and the Truck
 * Saddle (the Truck Kingpin's plate above it is level with a deck in the top half).
 */
public interface DeckJoint {
    /** Whether a deck in the given half meets this piece at the given side of this piece. */
    boolean meetsDeck(BlockState state, Direction side, Half half);
}
