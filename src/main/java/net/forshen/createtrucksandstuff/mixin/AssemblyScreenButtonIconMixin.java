package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.station.AbstractStationScreen;
import com.simibubi.create.content.trains.station.AssemblyScreen;
import net.createmod.catnip.gui.element.ScreenElement;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepotIcons;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** Create sets the icon of the Assemble Train button again every tick; at a Truck Depot it stays a truck. */
@Mixin(value = AssemblyScreen.class, remap = false)
public abstract class AssemblyScreenButtonIconMixin extends AbstractStationScreen {
    private AssemblyScreenButtonIconMixin() {
        super(null, null);
    }

    @ModifyArg(method = "tickTrainDisplay", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/foundation/gui/widget/IconButton;setIcon(Lnet/createmod/catnip/gui/element/ScreenElement;)V"))
    private ScreenElement createTrucksAndStuff$keepTruckButton(ScreenElement icon) {
        return blockEntity instanceof TruckDepotBlockEntity ? TruckDepotIcons.forButton(icon) : icon;
    }
}
