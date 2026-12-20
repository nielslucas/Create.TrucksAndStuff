package net.forshen.createtrucksandstuff.cargo;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** A deck with a Cargo Pallet in it: the twin a Cargo Pallet turns its plain deck into, and back. */
public interface PalletDeck {
    Block deck();

    /** The plain deck this twin was made from, with the same placement properties. */
    BlockState deckState(BlockState twin);

    /** {@code deck} with a pallet on it, not linked yet. */
    BlockState twinState(BlockState deck);
}
