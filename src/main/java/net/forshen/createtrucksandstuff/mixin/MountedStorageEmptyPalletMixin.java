package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.MountedStorageManager;
import com.simibubi.create.content.contraptions.MountedStorageSyncPacket;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import net.forshen.createtrucksandstuff.cargo.EmptyPallets;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Once the client has the counts of all pallets on a truck or train, the empty ones are hidden and the loaded ones shown:
 * when it first gets the truck and after every change to its load.
 */
@Mixin(value = MountedStorageManager.class, remap = false)
public abstract class MountedStorageEmptyPalletMixin {
    @Inject(method = "read", at = @At("TAIL"))
    private void createTrucksAndStuff$hideEmptyPallets(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket,
        @Nullable Contraption contraption, CallbackInfo callback) {
        if (!clientPacket || !(contraption instanceof CarriageContraption)) {
            return;
        }

        EmptyPallets.update(contraption);
    }

    @Inject(method = "handleSync", at = @At("TAIL"))
    private void createTrucksAndStuff$updateEmptyPallets(MountedStorageSyncPacket packet, AbstractContraptionEntity entity,
        CallbackInfo callback) {
        if (!(entity.getContraption() instanceof CarriageContraption contraption)) {
            return;
        }

        EmptyPallets.update(contraption);
    }
}
