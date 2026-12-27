package net.forshen.createtrucksandstuff.waterjet.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

public final class WaterjetPartials {
    /** The cutting head, drawn in the middle of its rail. */
    public static final PartialModel HEAD = PartialModel.of(
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/waterjet/head"));

    private WaterjetPartials() {
    }

    /** Loads this class, so Flywheel knows the model before Minecraft bakes it. */
    public static void init() {
    }
}
