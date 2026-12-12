package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.trains.station.StationBlock;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;

/**
 * A station for trucks. It is Create's station in every way (assembly, schedules, names, Display Links); only its
 * block entity type is its own, so it can look like a garage instead of showing a flag.
 */
public final class TruckDepotBlock extends StationBlock {
    public TruckDepotBlock(Properties properties) {
        super(properties);
    }

    @Override
    public BlockEntityType<? extends StationBlockEntity> getBlockEntityType() {
        return TruckDepots.TRUCK_DEPOT_ENTITY.get();
    }
}
