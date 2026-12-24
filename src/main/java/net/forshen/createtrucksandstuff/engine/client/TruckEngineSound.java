package net.forshen.createtrucksandstuff.engine.client;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.engine.EngineTone;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** The engine of one truck, starting, running or going off. It follows the truck's front carriage. */
public final class TruckEngineSound extends AbstractTickableSoundInstance {
    private static final float INSIDE_VOLUME = 0.7F;
    // the start and stop files are 2.3 dB softer than the loop: this makes them as loud as the idling loop
    private static final float ONCE_VOLUME = 0.78F;

    private final CarriageContraptionEntity frontCarriage;
    private final EngineTone tone;

    private TruckEngineSound(SoundEvent sound, boolean looping, CarriageContraptionEntity frontCarriage,
        EngineTone tone) {
        super(sound, SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.frontCarriage = frontCarriage;
        this.tone = tone;
        this.looping = looping;
        delay = 0;
        followTruck();
    }

    /** Plays once: the starter motor, the engine catching and settling down. */
    public static TruckEngineSound starter(CarriageContraptionEntity frontCarriage, EngineTone tone) {
        return new TruckEngineSound(TruckEngines.TRUCK_ENGINE_START.get(), false, frontCarriage, tone);
    }

    /** Plays once: the engine shuddering to a stop. */
    public static TruckEngineSound shutdown(CarriageContraptionEntity frontCarriage, EngineTone tone) {
        return new TruckEngineSound(TruckEngines.TRUCK_ENGINE_STOP.get(), false, frontCarriage, tone);
    }

    /** Keeps playing and sounds like the truck's engine tone. */
    public static TruckEngineSound loop(CarriageContraptionEntity frontCarriage, EngineTone tone) {
        return new TruckEngineSound(TruckEngines.TRUCK_ENGINE_IDLE.get(), true, frontCarriage, tone);
    }

    @Override
    public void tick() {
        if (frontCarriage.isRemoved() || looping && tone.volume() == 0) {
            stop();

            return;
        }

        followTruck();
    }

    /** The loop fades in from almost nothing, which Minecraft would otherwise not start at all. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    private void followTruck() {
        Entity camera = Minecraft.getInstance().cameraEntity;
        boolean inside = camera != null && camera.getVehicle() instanceof CarriageContraptionEntity;
        float outsideVolume = looping ? tone.volume() : ONCE_VOLUME;

        x = frontCarriage.getX();
        y = frontCarriage.getY();
        z = frontCarriage.getZ();
        pitch = looping ? tone.pitch() : 1;
        volume = outsideVolume * (inside ? INSIDE_VOLUME : 1);
    }
}
