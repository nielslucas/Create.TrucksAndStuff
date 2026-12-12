package net.forshen.createtrucksandstuff.frame;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/** The truck frame's drive shaft, drawn apart from the block so that it can spin. */
public final class TruckFramePartials {
    public static final PartialModel DRIVE_SHAFT =
        PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/truck_frame/drive_shaft"));

    private TruckFramePartials() {
    }

    /** Loads this class, so Flywheel knows the model before Minecraft bakes it. */
    public static void init() {
    }
}
