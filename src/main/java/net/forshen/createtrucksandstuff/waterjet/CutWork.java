package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.foundation.item.ItemHelper;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.forshen.createtrucksandstuff.machine.TableWork;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The cuts that the Waterjet does on one item from its table. */
record CutWork(Item item, CutPlan<Item, WaterjetCuttingRecipe> plan) implements TableWork {
    @Override
    public int fluid() {
        return plan.water();
    }

    @Override
    public int duration() {
        return plan.duration();
    }

    /** Everything the cuts leave, given what each recipe leaves. The parts that are cut on are gone. */
    List<ItemStack> results(Function<WaterjetCuttingRecipe, List<ItemStack>> resultsOf) {
        List<ItemStack> results = new ArrayList<>();

        for (Cut<Item, WaterjetCuttingRecipe> cut : plan.cuts()) {
            boolean isLast = cut == plan.cuts().getLast();

            for (ItemStack result : resultsOf.apply(cut.recipe())) {
                if (isLast || !result.is(cut.part())) {
                    ItemHelper.addToList(result.copy(), results);
                }
            }
        }

        return results;
    }
}
