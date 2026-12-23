package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.simibubi.create.AllSoundEvents;
import com.simibubi.create.AllSoundEvents.SoundEntry;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.Carriage.DimensionalCarriageEntity;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.CarriageSounds;
import net.forshen.createtrucksandstuff.TruckTopSpeed;
import net.forshen.createtrucksandstuff.engine.DepotEngineMode;
import net.forshen.createtrucksandstuff.engine.DepotStops;
import net.forshen.createtrucksandstuff.engine.EngineTone;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.forshen.createtrucksandstuff.engine.client.TruckEngineSound;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A truck gets a diesel engine instead of Create's steam and rail sounds. Create's own tick keeps running, because the
 * whistle lives in it as well.
 */
@Mixin(value = CarriageSounds.class, remap = false)
public abstract class CarriageSoundsMixin {
    @Shadow
    CarriageContraptionEntity entity;

    @Unique
    private EngineTone createTrucksAndStuff$tone;
    @Unique
    private TruckEngineSound createTrucksAndStuff$startOrStop;
    @Unique
    private TruckEngineSound createTrucksAndStuff$engine;

    @Inject(method = "tick", at = @At("HEAD"))
    private void createTrucksAndStuff$runEngine(DimensionalCarriageEntity dimensionalCarriage, CallbackInfo callback) {
        if (entity.carriageIndex != 0 || !createTrucksAndStuff$isTruck()) {
            return;
        }

        if (createTrucksAndStuff$tone == null) {
            createTrucksAndStuff$tone = new EngineTone();
        }

        double speed = entity.position().distanceTo(entity.getPrevPositionVec());

        createTrucksAndStuff$tone.tick(speed, TruckTopSpeed.blocksPerTick(), createTrucksAndStuff$isSteered(),
            createTrucksAndStuff$depotMode());

        Minecraft minecraft = Minecraft.getInstance();
        SoundManager soundManager = minecraft.getSoundManager();

        // Minecraft drops a muted sound but may keep calling it active: let go of it, so a new one starts after unmuting
        if (minecraft.options.getSoundSourceVolume(SoundSource.NEUTRAL) <= 0) {
            createTrucksAndStuff$stopEngine();
            return;
        }

        if (createTrucksAndStuff$tone.startsNow()) {
            createTrucksAndStuff$playOnce(TruckEngineSound.starter(entity, createTrucksAndStuff$tone));
        }

        if (createTrucksAndStuff$tone.stopsNow()) {
            createTrucksAndStuff$playOnce(TruckEngineSound.shutdown(entity, createTrucksAndStuff$tone));
        }

        if (createTrucksAndStuff$tone.volume() == 0) {
            return;
        }

        // also starts it again after the sounds were reloaded
        if (createTrucksAndStuff$engine != null && soundManager.isActive(createTrucksAndStuff$engine)) {
            return;
        }

        createTrucksAndStuff$engine = TruckEngineSound.loop(entity, createTrucksAndStuff$tone);
        soundManager.play(createTrucksAndStuff$engine);
    }

    /** Create's rail loops start almost silent and only get their real volume here. */
    @Inject(method = "finalizeSharedVolume", at = @At("HEAD"), cancellable = true)
    private void createTrucksAndStuff$noRailLoops(float volume, CallbackInfo callback) {
        if (createTrucksAndStuff$isTruck()) {
            callback.cancel();
        }
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/AllSoundEvents$SoundEntry;playAt(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/phys/Vec3;FFZ)V"))
    private boolean createTrucksAndStuff$noSteam(SoundEntry sound, Level level, Vec3 position, float volume, float pitch,
        boolean fade) {
        return sound != AllSoundEvents.STEAM || !createTrucksAndStuff$isTruck();
    }

    @WrapWithCondition(method = "tick", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;playLocalSound(DDDLnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FFZ)V"))
    private boolean createTrucksAndStuff$noHissOnArrival(Level level, double x, double y, double z, SoundEvent sound,
        SoundSource source, float volume, float pitch, boolean fade) {
        return !createTrucksAndStuff$isTruck();
    }

    @Inject(method = "stop", at = @At("HEAD"))
    private void createTrucksAndStuff$stopWithTrain(CallbackInfo callback) {
        createTrucksAndStuff$stopEngine();
    }

    /** Starting again while the engine still shudders to a stop cuts that off. */
    @Unique
    private void createTrucksAndStuff$playOnce(TruckEngineSound sound) {
        SoundManager soundManager = Minecraft.getInstance().getSoundManager();

        if (createTrucksAndStuff$startOrStop != null) {
            soundManager.stop(createTrucksAndStuff$startOrStop);
        }

        createTrucksAndStuff$startOrStop = sound;
        soundManager.play(sound);
    }

    @Unique
    private void createTrucksAndStuff$stopEngine() {
        SoundManager soundManager = Minecraft.getInstance().getSoundManager();

        if (createTrucksAndStuff$startOrStop != null) {
            soundManager.stop(createTrucksAndStuff$startOrStop);
            createTrucksAndStuff$startOrStop = null;
        }

        if (createTrucksAndStuff$engine != null) {
            soundManager.stop(createTrucksAndStuff$engine);
            createTrucksAndStuff$engine = null;
        }
    }

    @Unique
    private boolean createTrucksAndStuff$isTruck() {
        return TruckEngines.isTruck(entity.getCarriage().train);
    }

    /** A depot only keeps the engine of a truck on a schedule running: any other truck may stand there forever. */
    @Unique
    @Nullable
    private DepotEngineMode createTrucksAndStuff$depotMode() {
        DepotEngineMode mode = DepotStops.CLIENT.modeFor(entity.getCarriage().train.id, entity.level().getGameTime());

        return mode == DepotEngineMode.KEEP_RUNNING && !entity.hasSchedule() ? null : mode;
    }

    @Unique
    private boolean createTrucksAndStuff$isSteered() {
        for (Carriage carriage : entity.getCarriage().train.carriages) {
            DimensionalCarriageEntity dimensionalCarriage = carriage.getDimensionalIfPresent(entity.level().dimension());

            if (dimensionalCarriage == null) {
                continue;
            }

            CarriageContraptionEntity carriageEntity = dimensionalCarriage.entity.get();

            if (carriageEntity != null && carriageEntity.getControllingPlayer().isPresent()) {
                return true;
            }
        }

        return false;
    }
}
