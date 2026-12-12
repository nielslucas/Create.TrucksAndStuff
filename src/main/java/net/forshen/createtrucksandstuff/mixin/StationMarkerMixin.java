package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.station.StationMarker;
import com.tterrag.registrate.util.entry.BlockEntityEntry;
import java.util.Optional;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create's map marker only looks for its own station block entity type; a Truck Depot gets a marker too. */
@Mixin(value = StationMarker.class, remap = false)
public abstract class StationMarkerMixin {
    @WrapOperation(method = "fromWorld", at = @At(value = "INVOKE",
        target = "Lcom/tterrag/registrate/util/entry/BlockEntityEntry;get(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;)Ljava/util/Optional;"))
    private static Optional<StationBlockEntity> createTrucksAndStuff$acceptTruckDepot(BlockEntityEntry<StationBlockEntity> entry,
        BlockGetter level, BlockPos position, Operation<Optional<StationBlockEntity>> original) {
        Optional<StationBlockEntity> station = original.call(entry, level, position);

        if (station.isPresent()) {
            return station;
        }

        if (level.getBlockEntity(position) instanceof TruckDepotBlockEntity depot) {
            return Optional.of(depot);
        }

        return station;
    }
}
