package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.GlobalStation;
import java.util.HashMap;
import java.util.Map;
import net.forshen.createtrucksandstuff.cargo.CargoPalletMountedStorage;
import net.forshen.createtrucksandstuff.cargo.ContraptionBlocks;
import net.forshen.createtrucksandstuff.cargo.PalletTower;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A Postbox takes packages out from the front of a train, and only those for its address, which leaves gaps in the load.
 * After every exchange the packages on Cargo Pallets move up, so a truck unloads from the back and the top.
 */
@Mixin(value = GlobalStation.class, remap = false)
public abstract class GlobalStationSettleLoadMixin {
    @Shadow
    public abstract Train getPresentTrain();

    // the last return: the earlier one is for no train or no Postbox
    @Inject(method = "runMailTransfer", at = @At("TAIL"))
    private void createTrucksAndStuff$settleLoads(CallbackInfo callbackInfo) {
        for (Carriage carriage : getPresentTrain().carriages) {
            CarriageContraptionEntity entity = carriage.anyAvailableEntity();

            // out of sight there are no blocks to go by; it settles at the next exchange in sight
            if (entity == null || !(entity.getContraption() instanceof CarriageContraption contraption)) {
                continue;
            }

            Map<BlockPos, CargoPalletMountedStorage> pallets = new HashMap<>();

            carriage.storage.getAllItemStorages().forEach((position, storage) -> {
                if (storage instanceof CargoPalletMountedStorage pallet) {
                    pallets.put(position, pallet);
                }
            });

            if (pallets.isEmpty()) {
                continue;
            }

            PalletTower.settle(new ContraptionBlocks(contraption.getBlocks()), pallets, contraption.getAssemblyDirection().getOpposite());
        }
    }
}
