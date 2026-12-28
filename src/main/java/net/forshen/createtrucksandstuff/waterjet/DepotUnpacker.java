package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Unpacks onto a Depot like Create does, and tells a Waterjet above it which part the package was ordered for. */
enum DepotUnpacker implements UnpackingHandler {
    INSTANCE;

    @Override
    public boolean unpack(Level level, BlockPos position, BlockState state, Direction side, List<ItemStack> items,
                          @Nullable PackageOrderWithCrafts order, boolean simulate) {
        if (!(level.getBlockEntity(position.above(2)) instanceof WaterjetBlockEntity waterjet)) {
            return DEFAULT.unpack(level, position, state, side, items, order, simulate);
        }

        // unpacking may change the list
        int count = items.stream().mapToInt(ItemStack::getCount).sum();

        // the next package waits until the last one is cut
        if (waterjet.hasOrder() || !DEFAULT.unpack(level, position, state, side, items, order, simulate)) {
            return false;
        }

        if (simulate || !PackageOrderWithCrafts.hasCraftingInformation(order)) {
            return true;
        }

        CuttingOrder.read(level, order.getCraftingInformation()).ifPresent(part -> waterjet.order(part, count));

        return true;
    }
}
