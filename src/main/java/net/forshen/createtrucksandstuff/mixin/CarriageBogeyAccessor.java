package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.CarriageBogey;
import net.createmod.catnip.animation.LerpedFloat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The bogey's yaw is package-private in Create; the truck steering wheel needs it to follow the front wheels. */
@Mixin(value = CarriageBogey.class, remap = false)
public interface CarriageBogeyAccessor {
    @Accessor("yaw")
    LerpedFloat createTrucksAndStuff$getYaw();
}
