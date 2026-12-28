package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.logistics.BigItemStack;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraft.world.level.Level;

/**
 * A weld as something Create can order. Create only sends crafting recipes along in a package, so the Stock Keeper and
 * the Factory Gauge get the weld in the shape of one. It is never registered: nobody can craft it.
 */
public final class WeldingOrder extends ShapelessRecipe {
    private final WeldingRecipe weld;

    public WeldingOrder(WeldingRecipe weld) {
        super("", CraftingBookCategory.MISC, weld.part(), weld.getIngredients());

        this.weld = weld;
    }

    /** The weld that makes this part out of all these items, for a Factory Gauge. */
    public static Optional<WeldingOrder> find(Level level, ItemStack part, List<ItemStack> items) {
        return WeldingRecipes.all(level).stream()
            .map(RecipeHolder::value)
            .filter(weld -> weld.part().is(part.getItem()) && usesAll(weld, items))
            .findFirst()
            .map(WeldingOrder::new);
    }

    /** The ingredients as they go into the package's recipe, taken from the items that are ordered. */
    public List<BigItemStack> pattern(Level level, List<BigItemStack> ordered, boolean respectAmounts) {
        List<BigItemStack> left = BigItemStack.duplicateWrappers(ordered);
        List<ItemStack> ingredients = new ArrayList<>();

        for (Ingredient ingredient : weld.getIngredients()) {
            Optional<BigItemStack> source = left.stream()
                .filter(stack -> stack.count > 0 && ingredient.test(stack.stack))
                .findFirst();

            if (source.isEmpty()) {
                continue;
            }

            ingredients.add(source.get().stack.copyWithCount(1));

            if (respectAmounts) {
                source.get().count--;
            }
        }

        List<WeldingRecipe> sameIngredients = weldsOf(level, ingredients).stream().map(RecipeHolder::value).toList();
        int variant = Math.max(sameIngredients.indexOf(weld), 0);

        return new WeldPattern<>(ingredients, variant).slots(ItemStack.EMPTY).stream().map(BigItemStack::new).toList();
    }

    /** The weld in a package's recipe, if it is one. */
    static Optional<RecipeHolder<WeldingRecipe>> read(Level level, List<BigItemStack> pattern) {
        List<ItemStack> slots = pattern.stream().map(slot -> slot.stack).toList();

        return WeldPattern.read(slots, ItemStack::isEmpty)
            .flatMap(found -> weldsOf(level, found.ingredients()).stream().skip(found.variant()).findFirst());
    }

    // the welds that take exactly these items, always in the same order
    private static List<RecipeHolder<WeldingRecipe>> weldsOf(Level level, List<ItemStack> items) {
        return WeldingRecipes.all(level).stream()
            .filter(holder -> holder.value().getIngredients().size() == items.size())
            .filter(holder -> IngredientPicker.pick(holder.value().getIngredients(), items, slot -> 1).isPresent())
            .toList();
    }

    private static boolean usesAll(WeldingRecipe weld, List<ItemStack> items) {
        Set<Item> used = new HashSet<>();

        for (Ingredient ingredient : weld.getIngredients()) {
            Optional<ItemStack> source = items.stream().filter(ingredient).findFirst();

            if (source.isEmpty()) {
                return false;
            }

            used.add(source.get().getItem());
        }

        return items.stream().filter(stack -> !stack.isEmpty()).allMatch(stack -> used.contains(stack.getItem()));
    }
}
