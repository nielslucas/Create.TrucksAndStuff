package net.forshen.createtrucksandstuff.welder.client;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

public final class WelderPartials {
    /** The torch on its pole, pulled in like at rest. */
    public static final PartialModel TORCH = partial("torch");
    /** The bright spot under the tip while it welds. */
    public static final PartialModel ARC = partial("arc");

    private WelderPartials() {
    }

    /** Loads this class, so Flywheel knows the model before Minecraft bakes it. */
    public static void init() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/welder/" + name));
    }
}
