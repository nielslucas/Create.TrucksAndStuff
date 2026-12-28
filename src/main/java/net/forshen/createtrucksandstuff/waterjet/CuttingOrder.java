package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.content.logistics.BigItemStack;
import java.util.List;
import java.util.Optional;
import net.forshen.createtrucksandstuff.machine.MachineOrder;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.forshen.createtrucksandstuff.machine.OrderPattern;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;

/** One item cut into a part, in one or more cuts. The variant of its pattern says which of the item's parts it is. */
public final class CuttingOrder extends MachineOrder {
    private final Ingredient ingredient;
    private final Item part;

    private CuttingOrder(Ingredient ingredient, ItemStack part) {
        super("cutting", part, NonNullList.of(Ingredient.EMPTY, ingredient));

        this.ingredient = ingredient;
        this.part = part.getItem();
    }

    public CuttingOrder(WaterjetCuttingRecipe cut) {
        this(cut.getIngredients().getFirst(), cut.getRollableResults().getFirst().getStack());
    }

    /** The cuts that turn the only one of these items into this part, for a Factory Gauge. */
    public static Optional<CuttingOrder> find(Level level, ItemStack part, List<ItemStack> items) {
        List<ItemStack> filled = items.stream().filter(stack -> !stack.isEmpty()).toList();

        if (filled.size() != 1) {
            return Optional.empty();
        }

        Item item = filled.getFirst().getItem();

        return CutPlanner.towards(item, reached -> WaterjetRecipes.cutsOf(level, reached), part::is,
                MachineTankBlockEntity.capacity())
            .map(plan -> new CuttingOrder(Ingredient.of(item),
                new ItemStack(plan.part(), plan.cuts().getLast().count())));
    }

    @Override
    public List<BigItemStack> pattern(Level level, List<BigItemStack> ordered, boolean respectAmounts) {
        Optional<ItemStack> source = ordered.stream()
            .filter(stack -> stack.count > 0 && ingredient.test(stack.stack))
            .map(stack -> stack.stack.copyWithCount(1))
            .findFirst();

        if (source.isEmpty()) {
            return slots(new OrderPattern<>(List.of(), 0));
        }

        int variant = partsOf(level, source.get()).indexOf(part);

        return slots(new OrderPattern<>(List.of(source.get()), Math.max(variant, 0)));
    }

    /** The part in a package's recipe, if it is a cut. */
    static Optional<Item> read(Level level, List<BigItemStack> pattern) {
        List<ItemStack> slots = pattern.stream().map(slot -> slot.stack).toList();

        return OrderPattern.read(slots, ItemStack::isEmpty)
            .filter(found -> found.ingredients().size() == 1)
            .flatMap(found -> partsOf(level, found.ingredients().getFirst()).stream()
                .skip(found.variant())
                .findFirst());
    }

    private static List<Item> partsOf(Level level, ItemStack item) {
        return CutPlanner.partsOf(item.getItem(), reached -> WaterjetRecipes.cutsOf(level, reached));
    }
}
