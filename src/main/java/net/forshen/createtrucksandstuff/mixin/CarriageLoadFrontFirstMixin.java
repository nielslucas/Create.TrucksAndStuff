package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.graph.DimensionPalette;
import com.simibubi.create.content.trains.graph.TrackGraph;
import net.createmod.catnip.nbt.NBTHelper;
import net.forshen.createtrucksandstuff.cargo.FrontFirstStorage;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A carriage read from the save sorts its storage front first again, so a train assembled before the storage was
 * sorted at assembly, or saved in another order, still has its Postbox fill it from the front.
 */
@Mixin(value = Carriage.class, remap = false)
public abstract class CarriageLoadFrontFirstMixin {
    @Inject(method = "read", at = @At("RETURN"))
    private static void createTrucksAndStuff$sortLoadedFrontFirst(CompoundTag tag, HolderLookup.Provider registries,
        TrackGraph graph, DimensionPalette dimensions, CallbackInfoReturnable<Carriage> callbackInfo) {
        Carriage carriage = callbackInfo.getReturnValue();
        CompoundTag contraption = tag.getCompound("Entity").getCompound("Contraption");

        if (carriage.storage == null || !contraption.contains("AssemblyDirection")) {
            return;
        }

        Direction assemblyDirection = NBTHelper.readEnum(contraption, "AssemblyDirection", Direction.class);
        CompoundTag storage = new CompoundTag();

        // read again with the direction known: reading ends in initialize, which sorts the storages
        carriage.storage.write(storage, registries, false);
        ((FrontFirstStorage) carriage.storage).createTrucksAndStuff$setAssemblyDirection(assemblyDirection);
        carriage.storage.read(storage, registries, false, null);
    }
}
