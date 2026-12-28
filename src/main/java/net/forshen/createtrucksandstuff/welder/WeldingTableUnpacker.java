package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.api.packager.unpacking.UnpackingHandler;
import com.simibubi.create.content.logistics.stockTicker.PackageOrderWithCrafts;
import com.simibubi.create.impl.unpacking.BasinUnpackingHandler;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/** Unpacks like into a Basin, and tells the table which weld the package was ordered for. */
enum WeldingTableUnpacker implements UnpackingHandler {
    INSTANCE;

    @Override
    public boolean unpack(Level level, BlockPos position, BlockState state, Direction side, List<ItemStack> items,
                          @Nullable PackageOrderWithCrafts order, boolean simulate) {
        // the next package waits until the last one is welded
        if (!(level.getBlockEntity(position) instanceof WeldingTableBlockEntity table) || table.hasOrder()) {
            return false;
        }

        // unpacking may change the list
        List<ItemStack> unpacked = items.stream().map(ItemStack::copy).toList();

        if (!BasinUnpackingHandler.INSTANCE.unpack(level, position, state, side, items, order, simulate)) {
            return false;
        }

        if (simulate || !PackageOrderWithCrafts.hasCraftingInformation(order)) {
            return true;
        }

        Optional<RecipeHolder<WeldingRecipe>> weld = WeldingOrder.read(level, order.getCraftingInformation());

        weld.ifPresent(found -> table.order(found, IngredientPicker.times(found.value().getIngredients(), unpacked,
            slot -> unpacked.get(slot).getCount())));

        return true;
    }
}
