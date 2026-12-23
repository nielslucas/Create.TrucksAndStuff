package net.forshen.createtrucksandstuff.bogey;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/**
 * The truck bogey's models, drawn by {@link TruckBogeyRenderer} and {@link TruckBogeyVisual}: per axle a frame
 * piece with the axle housing that stands still, a left and a right wheel that spin, a differential on a driven
 * axle, and a drive shaft between each two axles.
 */
public final class TruckBogeyPartials {
    public static final PartialModel FRONT_FRAME = partial("front_frame");
    public static final PartialModel REAR_FRAME = partial("rear_frame");
    public static final PartialModel DRIVE_SHAFT = partial("drive_shaft");
    public static final PartialModel DIFFERENTIAL = partial("differential");
    private static final Wheels CHUNKY_WHEELS = wheels("chunky");
    private static final Wheels ROUND_WHEELS = wheels("round");

    /** The frame piece of a single-tyre (front) or twin-tyre (rear) axle. */
    static PartialModel frame(boolean twinTyres) {
        return twinTyres ? REAR_FRAME : FRONT_FRAME;
    }

    /** The left or right wheel of an axle, in its tyre shape: with one tyre (front) or two (rear). */
    static PartialModel wheel(AxleAttributes attributes, boolean left) {
        Wheels wheels = attributes.roundTyres() ? ROUND_WHEELS : CHUNKY_WHEELS;

        if (attributes.twinTyres()) {
            return left ? wheels.rearLeft : wheels.rearRight;
        }

        return left ? wheels.frontLeft : wheels.frontRight;
    }

    private TruckBogeyPartials() {
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }

    private static Wheels wheels(String shape) {
        return new Wheels(partial(shape + "_front_wheel_left"), partial(shape + "_front_wheel_right"),
            partial(shape + "_rear_wheel_left"), partial(shape + "_rear_wheel_right"));
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/truck_bogey/" + name));
    }

    /** The four wheel models of one tyre shape. */
    private record Wheels(PartialModel frontLeft, PartialModel frontRight, PartialModel rearLeft, PartialModel rearRight) {
    }
}
