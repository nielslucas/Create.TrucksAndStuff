package net.forshen.createtrucksandstuff.bogey;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/**
 * The truck bogey's models, drawn by {@link TruckBogeyRenderer} and {@link TruckBogeyVisual}: per axle a frame
 * piece with the axle housing that stands still, a wheel set that spins, a differential on a driven axle, and a drive
 * shaft between each two axles.
 */
public final class TruckBogeyPartials {
    public static final PartialModel FRONT_FRAME = partial("front_frame");
    public static final PartialModel FRONT_WHEELS = partial("front_wheels");
    public static final PartialModel REAR_FRAME = partial("rear_frame");
    public static final PartialModel REAR_WHEELS = partial("rear_wheels");
    public static final PartialModel DRIVE_SHAFT = partial("drive_shaft");
    public static final PartialModel DIFFERENTIAL = partial("differential");

    /** The frame piece of a single-tyre (front) or twin-tyre (rear) axle. */
    static PartialModel frame(boolean twinTyres) {
        return twinTyres ? REAR_FRAME : FRONT_FRAME;
    }

    /** The wheel set of a single-tyre (front) or twin-tyre (rear) axle. */
    static PartialModel wheels(boolean twinTyres) {
        return twinTyres ? REAR_WHEELS : FRONT_WHEELS;
    }

    private TruckBogeyPartials() {
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/truck_bogey/" + name));
    }
}
