package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.station.AbstractStationScreen;
import com.simibubi.create.content.trains.station.AssemblyScreen;
import com.simibubi.create.content.trains.station.StationScreen;
import net.createmod.catnip.gui.element.ScreenElement;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepotIcons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The wide buttons in a Truck Depot's screens show a truck instead of a train. */
@Mixin(value = {StationScreen.class, AssemblyScreen.class}, remap = false)
public abstract class StationScreenButtonIconsMixin extends AbstractStationScreen {
    private StationScreenButtonIconsMixin() {
        super(null, null);
    }

    @ModifyArg(method = "init", index = 2, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/trains/station/WideIconButton;<init>(IILnet/createmod/catnip/gui/element/ScreenElement;)V"))
    private ScreenElement createTrucksAndStuff$truckButton(ScreenElement icon) {
        return blockEntity instanceof TruckDepotBlockEntity ? TruckDepotIcons.forButton(icon) : icon;
    }
}
