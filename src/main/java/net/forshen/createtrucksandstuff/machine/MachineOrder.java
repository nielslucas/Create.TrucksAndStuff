package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.content.logistics.BigItemStack;
import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * Work for a machine as something Create can order. Create only sends crafting recipes along in a package, so the Stock
 * Keeper and the Factory Gauge get the work in the shape of one. It is never registered: nobody can craft it.
 */
public abstract class MachineOrder extends ShapelessRecipe {
    /** What the machine does, as in the lang keys and the button texture of the Factory Gauge. */
    public final String work;

    protected MachineOrder(String work, ItemStack part, NonNullList<Ingredient> ingredients) {
        super("", CraftingBookCategory.MISC, part, ingredients);

        this.work = work;
    }

    /** The ingredients as they go into the package's recipe, taken from the items that are ordered. */
    public abstract List<BigItemStack> pattern(Level level, List<BigItemStack> ordered, boolean respectAmounts);

    protected static List<BigItemStack> slots(OrderPattern<ItemStack> pattern) {
        return pattern.slots(ItemStack.EMPTY).stream().map(BigItemStack::new).toList();
    }
}
