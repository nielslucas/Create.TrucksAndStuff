package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.CarriageBogey;
import net.forshen.createtrucksandstuff.fixedaxle.FixedAxleRoad;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** Keeps with every bogey where it stands beside the road. */
@Mixin(value = CarriageBogey.class, remap = false)
public abstract class CarriageBogeyFixedAxleMixin implements FixedAxleRoad.Holder {
    @Unique
    private FixedAxleRoad createTrucksAndStuff$fixedAxleRoad;

    @Override
    public FixedAxleRoad createTrucksAndStuff$fixedAxleRoad() {
        if (createTrucksAndStuff$fixedAxleRoad == null) {
            createTrucksAndStuff$fixedAxleRoad = new FixedAxleRoad();
        }

        return createTrucksAndStuff$fixedAxleRoad;
    }
}
