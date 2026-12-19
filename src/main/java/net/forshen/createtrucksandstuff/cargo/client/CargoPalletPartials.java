package net.forshen.createtrucksandstuff.cargo.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import java.util.List;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/**
 * The crates and the strap a group of Cargo Pallets draws its load with (written by art/CargoCrateModels.java). A crate
 * is drawn along x and one block to the west of where it stands, 8 px high.
 */
public final class CargoPalletPartials {
    /** Crates 1, 2 and 3 blocks long, by length - 1. */
    public static final List<PartialModel> CRATES = List.of(partial("crate_1"), partial("crate_2"), partial("crate_3"));
    /** A 1 px cube to stretch into a strap. */
    public static final PartialModel STRAP = partial("strap");

    private CargoPalletPartials() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/cargo_pallet/" + name));
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }
}
