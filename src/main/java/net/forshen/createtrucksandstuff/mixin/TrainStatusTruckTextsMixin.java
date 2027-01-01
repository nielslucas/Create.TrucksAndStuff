package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TrainStatus;
import net.forshen.createtrucksandstuff.engine.TruckDrivingTexts;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The chat messages about a truck on the way talk about trucks and roads; those about a train stay Create's. */
@Mixin(value = TrainStatus.class, remap = false)
public abstract class TrainStatusTruckTextsMixin {
    @Shadow
    Train train;

    @WrapOperation(method = {"tick", "crash", "displayInformation"}, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/foundation/utility/CreateLang;translateDirect(Ljava/lang/String;[Ljava/lang/Object;)Lnet/minecraft/network/chat/MutableComponent;"))
    private MutableComponent createTrucksAndStuff$truckText(String key, Object[] arguments,
        Operation<MutableComponent> original) {
        if (!TruckDrivingTexts.REPLACED_KEYS.contains(key) || !TruckEngines.isTruck(train)) {
            return original.call(key, arguments);
        }

        return Component.translatable(TruckDrivingTexts.ownKey(key), arguments);
    }
}
