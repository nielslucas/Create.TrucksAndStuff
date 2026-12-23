package net.forshen.createtrucksandstuff.engine.client;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import net.forshen.createtrucksandstuff.engine.EngineTone;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;

/** The running engine of one truck: follows its front carriage and sounds like the truck's engine tone. */
public final class TruckEngineSound extends AbstractTickableSoundInstance {
    private static final float INSIDE_VOLUME = 0.7F;

    private final CarriageContraptionEntity frontCarriage;
    private final EngineTone tone;

    public TruckEngineSound(CarriageContraptionEntity frontCarriage, EngineTone tone) {
        super(TruckEngines.TRUCK_ENGINE_IDLE.get(), SoundSource.NEUTRAL, SoundInstance.createUnseededRandom());
        this.frontCarriage = frontCarriage;
        this.tone = tone;
        looping = true;
        delay = 0;
        followTruck();
    }

    @Override
    public void tick() {
        if (frontCarriage.isRemoved() || tone.volume() == 0) {
            stop();

            return;
        }

        followTruck();
    }

    /** The engine fades in from almost nothing, which Minecraft would otherwise not start at all. */
    @Override
    public boolean canStartSilent() {
        return true;
    }

    private void followTruck() {
        Entity camera = Minecraft.getInstance().cameraEntity;
        boolean inside = camera != null && camera.getVehicle() instanceof CarriageContraptionEntity;

        x = frontCarriage.getX();
        y = frontCarriage.getY();
        z = frontCarriage.getZ();
        pitch = tone.pitch();
        volume = tone.volume() * (inside ? INSIDE_VOLUME : 1);
    }
}
