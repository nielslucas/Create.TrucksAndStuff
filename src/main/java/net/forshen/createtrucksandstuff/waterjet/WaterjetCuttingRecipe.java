package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import java.util.List;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** One cut of the Waterjet: an item and water in; the part it leaves first, the by-products after it. */
public class WaterjetCuttingRecipe extends StandardProcessingRecipe<SingleRecipeInput> {
    private static final int MAX_RESULTS = 4;

    public WaterjetCuttingRecipe(ProcessingRecipeParams params) {
        super(WaterjetRecipes.TYPE_INFO, params);
    }

    public SizedFluidIngredient getRequiredFluid() {
        return fluidIngredients.getFirst();
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredients.getFirst().test(input.item());
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();

        if (ingredients.isEmpty()) {
            errors.add("Recipe has no item to cut.");
        }

        if (fluidIngredients.isEmpty()) {
            errors.add("Recipe has no water.");
        }

        if (results.isEmpty()) {
            errors.add("Recipe has no result.");
        }

        return errors;
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return MAX_RESULTS;
    }

    @Override
    protected int getMaxFluidInputCount() {
        return 1;
    }

    @Override
    protected boolean canSpecifyDuration() {
        return true;
    }
}
