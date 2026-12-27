package net.forshen.createtrucksandstuff.waterjet.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

public final class WaterjetPartials {
    /** Slides under the machine and holds the nozzle. */
    public static final PartialModel CARRIAGE = partial("carriage");
    /** The nozzle with its diamond tip, pulled in like at rest. */
    public static final PartialModel NOZZLE = partial("nozzle");

    private WaterjetPartials() {
    }

    /** Loads this class, so Flywheel knows the model before Minecraft bakes it. */
    public static void init() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/waterjet/" + name));
    }
}
