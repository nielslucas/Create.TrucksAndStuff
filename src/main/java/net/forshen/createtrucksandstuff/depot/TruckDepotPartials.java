package net.forshen.createtrucksandstuff.depot;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/** The track side of the truck depot, each part drawn facing south and turned to the depot's track side. */
public final class TruckDepotPartials {
    /** The closed garage door and the barrier post. */
    public static final PartialModel DOOR = partial("door");
    public static final PartialModel BOOM = partial("boom");
    public static final PartialModel LAMP = partial("lamp");

    private TruckDepotPartials() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/truck_depot/" + name));
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }
}
