package net.forshen.createtrucksandstuff.steering;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/**
 * The moving parts of the truck steering wheel, each modelled in its rest pose where it sits in the full model, so
 * drawn unrotated they match it. The model faces north: the driver sits at z = 0, the dashboard box is at the south
 * side. Pivots are in block pixels (0..16); the wheel rises above the block, to about 20.
 *
 * <p>The partial JSONs are copies of the matching elements in block.json: keep them in sync. WHEEL_TILT_DEGREES must
 * match the 22.5 degree x rotation of the wheel and column elements in those JSONs: the renderer derives the column
 * tilt from it.
 */
public final class TruckSteeringWheelPartials {
    /** The wheel standing straight: rim, three spokes (left, right, down) and the brass hub. */
    public static final PartialModel WHEEL = partial("wheel");

    /**
     * The speedometer needle at rest (zero speed) on the untilted dial: pointing down-left as seen by the driver
     * (towards +x, 45 degrees from straight down), at half past seven on the dial. It sweeps clockwise as seen by the
     * driver.
     */
    public static final PartialModel NEEDLE = partial("needle");

    /** The centre of the hub. The wheel turns around the column axis through this point. */
    public static final Vector3fc WHEEL_PIVOT = new Vector3f(8, 15, 4);

    /**
     * The plane of the wheel from horizontal; its top leans away from the driver. The column axis is perpendicular to
     * it: it rises 90 - 67.5 = 22.5 degrees towards the driver. Block models allow 22.5 degree steps only, so not 60.
     */
    public static final float WHEEL_TILT_DEGREES = 67.5f;

    /** The centre of the speedometer dial. The needle turns around the z axis through this point, before the panel tilt. */
    public static final Vector3fc NEEDLE_PIVOT = new Vector3f(11.5f, 10.5f, 6.5f);

    /**
     * The dashboard panel slopes down towards the driver: the dials and the needle are tilted this far around the x
     * axis through PANEL_TILT_ORIGIN, the front edge of the slope. Must match the 45 degree x rotation of the panel and
     * dial elements in the JSONs; needle.json itself is untilted, as one element can turn around one axis only.
     */
    public static final float PANEL_TILT_DEGREES = 45f;

    /** The front edge of the sloped panel, where it meets the box front 5 px above the floor. */
    public static final Vector3fc PANEL_TILT_ORIGIN = new Vector3f(8, 5, 7);

    private TruckSteeringWheelPartials() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/truck_steering_wheel/" + name));
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }
}
