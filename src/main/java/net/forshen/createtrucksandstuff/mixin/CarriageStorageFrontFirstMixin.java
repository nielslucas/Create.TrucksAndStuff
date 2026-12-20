package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.trains.entity.CarriageContraption;
import net.forshen.createtrucksandstuff.cargo.FrontFirstStorage;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A carriage being assembled tells its storage which way the front is, so its Postbox fills it front first. */
@Mixin(value = CarriageContraption.class, remap = false)
public abstract class CarriageStorageFrontFirstMixin {
    @Inject(method = "<init>(Lnet/minecraft/core/Direction;)V", at = @At("TAIL"))
    private void createTrucksAndStuff$fillFrontFirst(Direction assemblyDirection, CallbackInfo callbackInfo) {
        ((FrontFirstStorage) ((Contraption) (Object) this).getStorage()).createTrucksAndStuff$setAssemblyDirection(assemblyDirection);
    }
}
