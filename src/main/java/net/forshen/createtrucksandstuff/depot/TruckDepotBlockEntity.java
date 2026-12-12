package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.trains.station.StationBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Create's station block entity under the depot's own type. */
public final class TruckDepotBlockEntity extends StationBlockEntity {
    public TruckDepotBlockEntity(BlockPos position, BlockState state) {
        super(TruckDepots.TRUCK_DEPOT_ENTITY.get(), position, state);
    }

    // Create's station has no flag to draw here (the depot has a garage door and a barrier), and its screen shows no flag either
    @Override
    public boolean resolveFlagAngle() {
        return false;
    }

    // the schedule slot, for hoppers and Mechanical Arms; Create registers this only for its own station type
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TruckDepots.TRUCK_DEPOT_ENTITY.get(),
            (blockEntity, context) -> blockEntity.depotBehaviour.itemHandler);
    }
}
