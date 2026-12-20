package net.forshen.createtrucksandstuff.cargo;

import net.minecraft.world.level.block.state.BlockState;

/**
 * A block with a Cargo Pallet in it: the Cargo Pallet itself, or a deck the pallet went into. Holders at the same height
 * link into one group; see {@link CargoPalletLogic}.
 */
public interface CargoPalletHolder {
    /** Where the pallet's top is, in pixels above the block's bottom: the crates stand on it. */
    int palletTop(BlockState state);

    /** Whether the group draws crates over this holder; a Corner's cut pallet has none, so nothing overhangs the cut. */
    default boolean holdsCrates(BlockState state) {
        return true;
    }
}
