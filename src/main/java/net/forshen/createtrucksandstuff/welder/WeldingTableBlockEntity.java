package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.logistics.BigItemStack;
import java.util.List;
import java.util.Optional;
import net.forshen.createtrucksandstuff.machine.MachineTableBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** The parts for the Welder. An order is for one weld. */
public class WeldingTableBlockEntity extends MachineTableBlockEntity<WeldingRecipe> {
    public WeldingTableBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }

    @Override
    protected List<WeldingRecipe> possibleWork() {
        return WeldingRecipes.all(level).stream().map(RecipeHolder::value).filter(this::isReadyFor).toList();
    }

    @Override
    protected boolean isReadyFor(WeldingRecipe weld) {
        return asksFor(weld) && canContinueProcessing() && ingredientsOf(weld).isPresent()
            && acceptOutputs(List.of(weld.part()), List.of(), true);
    }

    @Override
    protected void doWork(WeldingRecipe weld) {
        int[] taken = ingredientsOf(weld).orElseThrow();

        for (int slot = 0; slot < taken.length; slot++) {
            inputInventory.extractItem(slot, taken[slot], false);
        }

        finishWork(weld.rollResults(level.random));
    }

    @Override
    protected void readOrder(List<BigItemStack> pattern, List<ItemStack> unpacked) {
        WeldingOrder.read(level, pattern).ifPresent(weld -> order(weld.id(),
            IngredientPicker.times(weld.value().getIngredients(), unpacked, slot -> unpacked.get(slot).getCount())));
    }

    @Override
    protected boolean hasItemsForOrder() {
        return orderedWeld().flatMap(this::ingredientsOf).isPresent();
    }

    private Optional<WeldingRecipe> orderedWeld() {
        return level.getRecipeManager().byKey(ordered()).map(RecipeHolder::value)
            .filter(WeldingRecipe.class::isInstance).map(WeldingRecipe.class::cast);
    }

    // without an order and without a filter anything will do
    private boolean asksFor(WeldingRecipe weld) {
        if (hasOrder()) {
            return orderedWeld().filter(ordered -> ordered == weld).isPresent();
        }

        return getFilter().test(weld.part());
    }

    private Optional<int[]> ingredientsOf(WeldingRecipe weld) {
        List<ItemStack> stacks = ingredients();

        return IngredientPicker.pick(weld.getIngredients(), stacks, slot -> stacks.get(slot).getCount());
    }
}
