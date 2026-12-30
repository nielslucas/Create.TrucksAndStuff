package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.contraptions.AssemblyException;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepotTexts;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * The messages a station gives while a train is built are made on the server, not in its screen. At a Truck Depot they
 * name the parts of a truck: axles, Truck Casing and the Truck Steering Wheel.
 */
@Mixin(value = StationBlockEntity.class, remap = false)
public abstract class StationAssemblyMessagesMixin {
    @ModifyVariable(method = "exception", at = @At("HEAD"), argsOnly = true)
    @Nullable
    private AssemblyException createTrucksAndStuff$truckProblem(@Nullable AssemblyException problem) {
        if (problem == null) {
            return null;
        }

        Component message = createTrucksAndStuff$truckMessage(problem.component);

        // a message that stays Create's keeps its exception, which can also hold the block that is in the way
        return message == problem.component ? problem : new AssemblyException(message);
    }

    @ModifyArg(method = "trackClicked", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/player/Player;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private Component createTrucksAndStuff$truckMessage(Component message) {
        boolean isTruckDepot = (Object) this instanceof TruckDepotBlockEntity;

        if (!isTruckDepot || !(message.getContents() instanceof TranslatableContents contents)) {
            return message;
        }

        String ownKey = TruckDepotTexts.ownKey(contents.getKey());

        return ownKey.equals(contents.getKey()) ? message : Component.translatable(ownKey, contents.getArgs());
    }
}
