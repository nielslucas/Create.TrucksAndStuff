package net.forshen.createtrucksandstuff.cargo;

import net.minecraft.world.level.block.Block;

/** A deck with a Cargo Pallet in it: the twin a Cargo Pallet turns its plain deck into, and back. */
public interface PalletDeck {
    /** The plain deck, without a pallet. */
    Block deck();
}
