package net.forshen.createtrucksandstuff.part;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;

/** Client only: the models of a truck part that a renderer draws by code. */
public final class PartModels {
    private PartModels() {
    }

    /** The model with this name in the model folder of the part, in both looks. */
    public static Looks<PartialModel> of(String partId, String name) {
        return Looks.of(partId, id -> PartialModel.of(
            ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/" + id + "/" + name)));
    }
}
