package net.forshen.createtrucksandstuff.engine;

import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The engine sounds of trucks, and which of Create's trains are trucks. */
public final class TruckEngines {
    private static final DeferredRegister<SoundEvent> SOUND_EVENTS =
        DeferredRegister.create(Registries.SOUND_EVENT, CreateTrucksAndStuff.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> TRUCK_ENGINE_START =
        SOUND_EVENTS.register("truck_engine_start", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUCK_ENGINE_STOP =
        SOUND_EVENTS.register("truck_engine_stop", SoundEvent::createVariableRangeEvent);
    public static final DeferredHolder<SoundEvent, SoundEvent> TRUCK_ENGINE_IDLE =
        SOUND_EVENTS.register("truck_engine_idle", SoundEvent::createVariableRangeEvent);

    private TruckEngines() {
    }

    public static void register(IEventBus modEventBus) {
        SOUND_EVENTS.register(modEventBus);
    }

    /** Someone is at the wheel, in any of its carriages. */
    public static boolean isSteered(Train train) {
        for (Carriage carriage : train.carriages) {
            CarriageContraptionEntity entity = carriage.anyAvailableEntity();

            if (entity != null && entity.getControllingPlayer().isPresent()) {
                return true;
            }
        }

        return false;
    }

    /** The front axle decides for the whole train, so trailers belong to the truck that pulls them. */
    public static boolean isTruck(Train train) {
        return !train.carriages.isEmpty()
            && train.carriages.getFirst().leadingBogey().getStyle() == TruckBogeyStyles.TRUCK;
    }
}
