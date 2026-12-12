package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.station.AbstractStationScreen;
import com.simibubi.create.content.trains.station.AssemblyScreen;
import com.simibubi.create.content.trains.station.StationScreen;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepotTexts;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A Truck Depot opens Create's station screen and assembly screen. There, the texts about trains and bogeys come
 * from the depot's own lang keys (trucks and axles); every other text stays Create's.
 */
@Mixin(value = {StationScreen.class, AssemblyScreen.class}, remap = false)
public abstract class StationScreenTextsMixin extends AbstractStationScreen {
    private StationScreenTextsMixin() {
        super(null, null);
    }

    @WrapOperation(method = "*", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/foundation/utility/CreateLang;translateDirect(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent createTrucksAndStuff$truckText(String key, Object[] arguments,
        Operation<MutableComponent> original) {
        if (!(blockEntity instanceof TruckDepotBlockEntity) || !TruckDepotTexts.REPLACED_KEYS.contains(key)) {
            return original.call(key, arguments);
        }

        return Component.translatable(TruckDepotTexts.PREFIX + key, arguments);
    }
}
