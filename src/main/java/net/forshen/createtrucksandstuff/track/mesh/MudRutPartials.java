package net.forshen.createtrucksandstuff.track.mesh;

import com.simibubi.create.content.trains.track.TrackMaterial;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/** The pieces of a road bend in mud, next to the dirt ones Create keeps with the track material. Client only. */
public final class MudRutPartials {
    static final TrackMaterial.TrackModelHolder MODELS =
        new TrackMaterial.TrackModelHolder(partial("tie"), partial("segment_left"), partial("segment_right"));

    private MudRutPartials() {
    }

    /** Loads this class, so Flywheel knows the models before Minecraft bakes them. */
    public static void init() {
    }

    private static PartialModel partial(String name) {
        return PartialModel.of(ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID,
            "block/track/mud_wheel_ruts/" + name));
    }
}
