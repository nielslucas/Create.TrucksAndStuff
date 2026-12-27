package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.entity.TrainIconType;
import com.simibubi.create.content.trains.station.AbstractStationScreen;
import com.simibubi.create.content.trains.station.StationScreen;
import net.forshen.createtrucksandstuff.depot.TruckDepotIcons;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A truck standing at a station is drawn as a truck with its trailers; the first method measures it, the second draws it. */
@Mixin(value = {AbstractStationScreen.class, StationScreen.class}, remap = false)
public abstract class StationScreenTruckIconMixin {
    @WrapOperation(method = {"getTrainIconWidth", "renderWindow"}, at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
        target = "Lcom/simibubi/create/content/trains/entity/Train;icon:Lcom/simibubi/create/content/trains/entity/TrainIconType;"))
    private TrainIconType createTrucksAndStuff$truckIcon(Train train, Operation<TrainIconType> original) {
        return TruckDepotIcons.forTrain(train, original.call(train));
    }
}
