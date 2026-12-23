package net.forshen.createtrucksandstuff.depot;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.part.Looks;
import net.forshen.createtrucksandstuff.part.PartModels;
import net.minecraft.world.level.block.state.BlockState;

/** The track side of the truck depot, each part drawn facing south and turned to the depot's track side. */
public final class TruckDepotPartials {
    /** The closed garage door and the barrier post. */
    private static final Looks<PartialModel> DOOR = PartModels.of("truck_depot", "door");
    private static final Looks<PartialModel> BOOM = PartModels.of("truck_depot", "boom");
    private static final Looks<PartialModel> LAMP = PartModels.of("truck_depot", "lamp");

    private TruckDepotPartials() {
    }

    public static PartialModel door(BlockState state) {
        return DOOR.pick(TruckDepots.TRUCK_DEPOT.isIndustrial(state));
    }

    public static PartialModel boom(BlockState state) {
        return BOOM.pick(TruckDepots.TRUCK_DEPOT.isIndustrial(state));
    }

    public static PartialModel lamp(BlockState state) {
        return LAMP.pick(TruckDepots.TRUCK_DEPOT.isIndustrial(state));
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }
}
