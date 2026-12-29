package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import java.util.List;
import net.forshen.createtrucksandstuff.machine.TableWork;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** One weld of the Welder: the items on the Welding Table and lava in, one part out. */
public class WeldingRecipe extends StandardProcessingRecipe<RecipeInput> implements TableWork {
    // as many as a Basin recipe
    private static final int MAX_INGREDIENTS = 64;

    public WeldingRecipe(ProcessingRecipeParams params) {
        super(WeldingRecipes.TYPE_INFO, params);
    }

    public SizedFluidIngredient getRequiredFluid() {
        return fluidIngredients.getFirst();
    }

    @Override
    public int fluid() {
        return getRequiredFluid().amount();
    }

    @Override
    public int duration() {
        return getProcessingDuration();
    }

    public ItemStack part() {
        return results.getFirst().getStack();
    }

    // the Welder looks on its table itself
    @Override
    public boolean matches(RecipeInput input, Level level) {
        return false;
    }

    @Override
    public List<String> validate() {
        List<String> errors = super.validate();

        if (ingredients.isEmpty()) {
            errors.add("Recipe has nothing to weld.");
        }

        if (fluidIngredients.isEmpty()) {
            errors.add("Recipe has no lava.");
        }

        if (results.isEmpty()) {
            errors.add("Recipe has no result.");
        }

        return errors;
    }

    @Override
    protected int getMaxInputCount() {
        return MAX_INGREDIENTS;
    }

    @Override
    protected int getMaxOutputCount() {
        return 1;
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
