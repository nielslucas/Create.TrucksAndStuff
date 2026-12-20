package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.content.contraptions.MountedStorageManager;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.forshen.createtrucksandstuff.cargo.FrontFirstStorage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create collects a contraption's item storages in a HashMap, so a train's Postbox fills them in an arbitrary order.
 * Here they keep the order they were added in, and a carriage sorts them front first once, when it is assembled; that
 * order is what gets saved, so it stays when the carriage is saved and read again.
 */
@Mixin(value = MountedStorageManager.class, remap = false)
public abstract class MountedStorageFrontFirstMixin implements FrontFirstStorage {
    @Shadow
    private Map<BlockPos, MountedItemStorage> itemsBuilder;

    @Unique
    @Nullable
    private Direction createTrucksAndStuff$assemblyDirection;

    @Override
    public void createTrucksAndStuff$setAssemblyDirection(Direction assemblyDirection) {
        createTrucksAndStuff$assemblyDirection = assemblyDirection;
    }

    @Inject(method = "reset", at = @At("TAIL"))
    private void createTrucksAndStuff$keepAddedOrder(CallbackInfo callbackInfo) {
        itemsBuilder = new LinkedHashMap<>();
    }

    @Inject(method = "initialize", at = @At("HEAD"))
    private void createTrucksAndStuff$sortFrontFirst(CallbackInfo callbackInfo) {
        if (createTrucksAndStuff$assemblyDirection == null || itemsBuilder == null) {
            return;
        }

        List<Map.Entry<BlockPos, MountedItemStorage>> entries = new ArrayList<>(itemsBuilder.entrySet());
        Map<BlockPos, MountedItemStorage> sorted = new LinkedHashMap<>();

        entries.sort(Map.Entry.comparingByKey(FrontFirstStorage.frontFirst(createTrucksAndStuff$assemblyDirection)));
        entries.forEach(entry -> sorted.put(entry.getKey(), entry.getValue()));
        itemsBuilder = sorted;
        createTrucksAndStuff$assemblyDirection = null;
    }
}
