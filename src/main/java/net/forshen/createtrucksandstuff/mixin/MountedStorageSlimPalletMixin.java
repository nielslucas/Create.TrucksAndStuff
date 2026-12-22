package net.forshen.createtrucksandstuff.mixin;

import com.google.common.collect.ImmutableMap;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.content.contraptions.MountedStorageManager;
import java.util.HashMap;
import java.util.Map;
import net.forshen.createtrucksandstuff.cargo.CargoPalletMountedStorage;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * The client only draws how many packages a Cargo Pallet on a truck holds, so it gets the pallets without what is in the
 * packages. Create sends a whole truck in one packet of at most about 1 MB and sends nothing when it is larger: a truck
 * full of packages with their contents would then be invisible.
 */
@Mixin(value = MountedStorageManager.class, remap = false)
public abstract class MountedStorageSlimPalletMixin {
    // the truck as it is first sent to a client
    @ModifyExpressionValue(method = "write", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/contraptions/MountedStorageManager;getAllItemStorages()Lcom/google/common/collect/ImmutableMap;"))
    private ImmutableMap<BlockPos, MountedItemStorage> createTrucksAndStuff$slimForClient(
        ImmutableMap<BlockPos, MountedItemStorage> storages, @Local(argsOnly = true) boolean clientPacket) {
        if (!clientPacket) {
            return storages;
        }

        ImmutableMap.Builder<BlockPos, MountedItemStorage> slim = ImmutableMap.builder();

        storages.forEach((position, storage) -> slim.put(position, createTrucksAndStuff$slim(storage)));

        return slim.build();
    }

    // every later change, sent while it rides
    @ModifyArg(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/contraptions/MountedStorageSyncPacket;<init>(ILjava/util/Map;Ljava/util/Map;)V"), index = 1)
    private Map<BlockPos, MountedItemStorage> createTrucksAndStuff$slimSync(Map<BlockPos, MountedItemStorage> storages) {
        Map<BlockPos, MountedItemStorage> slim = new HashMap<>();

        storages.forEach((position, storage) -> slim.put(position, createTrucksAndStuff$slim(storage)));

        return slim;
    }

    private static MountedItemStorage createTrucksAndStuff$slim(MountedItemStorage storage) {
        return storage instanceof CargoPalletMountedStorage pallet ? pallet.forClient() : storage;
    }
}
