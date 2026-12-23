package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.entity.Train;
import com.simibubi.create.content.trains.station.GlobalStation;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.engine.DepotEngineMode;
import net.forshen.createtrucksandstuff.engine.EngineStartPayload;
import net.forshen.createtrucksandstuff.engine.EngineSwitch;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A truck on a schedule whose engine is off starts it first, and only then leaves its depot. */
@Mixin(value = Navigation.class, remap = false)
public abstract class NavigationWaitForEngineMixin {
    @Shadow
    public Train train;

    @Unique
    private final EngineSwitch createTrucksAndStuff$engine = new EngineSwitch();

    // also while the truck goes nowhere: that is when its engine goes off
    @Inject(method = "tick", at = @At("HEAD"))
    private void createTrucksAndStuff$runEngine(Level level, CallbackInfo callback) {
        if (!TruckEngines.isTruck(train)) {
            return;
        }

        createTrucksAndStuff$engine.tick(train.speed, TruckEngines.isSteered(train),
            createTrucksAndStuff$depotMode(level));
    }

    /** Create gets here once the signals let the truck go. */
    @Inject(method = "tick", cancellable = true, at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/trains/entity/Train;leaveStation()V"))
    private void createTrucksAndStuff$waitForEngine(Level level, CallbackInfo callback) {
        if (!TruckEngines.isTruck(train) || createTrucksAndStuff$engine.mayLeave()) {
            return;
        }

        CarriageContraptionEntity truck = train.carriages.getFirst().anyAvailableEntity();

        // nobody is near to hear it
        if (truck == null) {
            return;
        }

        callback.cancel();

        if (createTrucksAndStuff$engine.isRunning()) {
            return;
        }

        createTrucksAndStuff$engine.start();
        PacketDistributor.sendToPlayersTrackingEntity(truck, new EngineStartPayload(train.id));
    }

    /** The same as the sound uses: a depot only keeps the engine of a truck on a schedule running. */
    @Unique
    @Nullable
    private DepotEngineMode createTrucksAndStuff$depotMode(Level level) {
        GlobalStation station = train.getCurrentStation();

        if (station == null || station.getBlockEntityPos() == null || level.getServer() == null) {
            return null;
        }

        ServerLevel stationLevel = level.getServer().getLevel(station.getBlockEntityDimension());

        if (stationLevel == null || !stationLevel.isLoaded(station.getBlockEntityPos())
            || !(stationLevel.getBlockEntity(station.getBlockEntityPos()) instanceof TruckDepotBlockEntity depot)) {
            return null;
        }

        DepotEngineMode mode = depot.engineMode();

        return mode == DepotEngineMode.KEEP_RUNNING && train.runtime.getSchedule() == null ? null : mode;
    }
}
