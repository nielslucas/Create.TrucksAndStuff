package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.trains.station.StationRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Create's station renderer: schedule on the depot, track overlay and the assembly overlay. The flag is left out
 * because {@link TruckDepotBlockEntity} never resolves a flag angle.
 */
public final class TruckDepotRenderer extends StationRenderer {
    public TruckDepotRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }
}
