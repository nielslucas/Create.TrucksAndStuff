package net.forshen.createtrucksandstuff.depot;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.state.BlockState;

/** The track side of the truck depot, each part drawn facing south and turned to the depot's track side. */
public final class TruckDepotPartials {
    /** The closed garage door and the barrier post. */
    public static final PartialModel DOOR = partial("door");
    public static final PartialModel BOOM = partial("boom");
    public static final PartialModel LAMP = partial("lamp");
    public static final PartialModel INDUSTRIAL_DOOR = partial("industrial_", "door");
    public static final PartialModel INDUSTRIAL_BOOM = partial("industrial_", "boom");
    public static final PartialModel INDUSTRIAL_LAMP = partial("industrial_", "lamp");

    private TruckDepotPartials() {
    }

    public static PartialModel door(BlockState state) {
        return isIndustrial(state) ? INDUSTRIAL_DOOR : DOOR;
    }

    public static PartialModel boom(BlockState state) {
        return isIndustrial(state) ? INDUSTRIAL_BOOM : BOOM;
    }

    public static PartialModel lamp(BlockState state) {
        return isIndustrial(state) ? INDUSTRIAL_LAMP : LAMP;
    }

    private static boolean isIndustrial(BlockState state) {
        return state.is(TruckDepots.INDUSTRIAL_TRUCK_DEPOT.get());
    }

    private static PartialModel partial(String name) {
        return partial("", name);
    }

    private static PartialModel partial(String prefix, String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID,
            "block/" + prefix + "truck_depot/" + name));
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }
}
