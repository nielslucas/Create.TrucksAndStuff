package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.logistics.BigItemStack;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.forshen.createtrucksandstuff.machine.MachineOrder;
import net.forshen.createtrucksandstuff.machine.OrderPattern;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/** One weld. The variant of its pattern tells welds with the same ingredients apart. */
public final class WeldingOrder extends MachineOrder {
    private final WeldingRecipe weld;

    public WeldingOrder(WeldingRecipe weld) {
        super("welding", weld.part(), weld.getIngredients());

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

    @Override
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

        return slots(new OrderPattern<>(ingredients, variant));
    }

    /** The weld in a package's recipe, if it is one. */
    static Optional<RecipeHolder<WeldingRecipe>> read(Level level, List<BigItemStack> pattern) {
        List<ItemStack> slots = pattern.stream().map(slot -> slot.stack).toList();

        return OrderPattern.read(slots, ItemStack::isEmpty)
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
