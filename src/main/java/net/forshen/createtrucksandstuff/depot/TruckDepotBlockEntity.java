package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.trains.station.StationBlockEntity;
import java.util.UUID;
import net.createmod.catnip.nbt.NBTHelper;
import net.forshen.createtrucksandstuff.engine.DepotEngineMode;
import net.forshen.createtrucksandstuff.engine.DepotStops;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import org.jetbrains.annotations.Nullable;

/** Create's station block entity under the depot's own type. */
public final class TruckDepotBlockEntity extends StationBlockEntity {
    private static final String ENGINE_MODE_KEY = "TruckEngine";

    private DepotEngineMode engineMode = DepotEngineMode.KEEP_RUNNING;
    // only known on the client; Create keeps the same in fields we cannot reach
    @Nullable
    private UUID truckAtDepot;

    public TruckDepotBlockEntity(BlockPos position, BlockState state) {
        super(TruckDepots.TRUCK_DEPOT_ENTITY.get(), position, state);
    }

    /** What trucks on a schedule do with their engine while they stand here. */
    public DepotEngineMode engineMode() {
        return engineMode;
    }

    public void setEngineMode(DepotEngineMode mode) {
        if (engineMode == mode) {
            return;
        }

        engineMode = mode;
        notifyUpdate();
    }

    // the engine only sounds on the client, and there only the depot knows which truck stands at it
    @Override
    public void tick() {
        super.tick();

        if (level.isClientSide && truckAtDepot != null) {
            DepotStops.CLIENT.report(truckAtDepot, engineMode, level.getGameTime());
        }
    }

    @Override
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        NBTHelper.writeEnum(tag, ENGINE_MODE_KEY, engineMode);
    }

    // a depot from before this setting has none saved: readEnum then gives the first mode, keep running
    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        engineMode = NBTHelper.readEnum(tag, ENGINE_MODE_KEY, DepotEngineMode.class);

        if (clientPacket) {
            boolean truckPresent = tag.contains("TrainPresent") && tag.hasUUID("ImminentTrain");

            truckAtDepot = truckPresent ? tag.getUUID("ImminentTrain") : null;
        }
    }

    // Create's station has no flag to draw here (the depot has a garage door and a barrier), and its screen shows no flag either
    @Override
    public boolean resolveFlagAngle() {
        return false;
    }

    // Create names a new train "Unnamed Train", unless this station last took apart a train: then it gets that name back
    // (a truck built before the depot had its own name comes back as "Unnamed Truck" too)
    @Override
    public void assemble(UUID playerUUID) {
        boolean unnamedTrain = lastDisassembledTrainName != null
            && lastDisassembledTrainName.getContents() instanceof TranslatableContents contents
            && contents.getKey().equals("create.train.unnamed");

        if (lastDisassembledTrainName == null || unnamedTrain) {
            lastDisassembledTrainName = Component.translatable(TruckDepotTexts.UNNAMED_TRUCK);
        }

        super.assemble(playerUUID);
    }

    // the schedule slot, for hoppers and Mechanical Arms; Create registers this only for its own station type
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TruckDepots.TRUCK_DEPOT_ENTITY.get(),
            (blockEntity, context) -> blockEntity.depotBehaviour.itemHandler);
    }
}
