package net.forshen.createtrucksandstuff.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/** The slot for the fluid in a machine's tank. */
final class MachineFluidSlot {
    private static final int SIZE = 16;

    private MachineFluidSlot() {
    }

    // not an input: a Stock Keeper would look for it among its items and refuse the order
    static void add(IRecipeLayoutBuilder builder, int x, int y, SizedFluidIngredient fluid) {
        builder.addSlot(RecipeIngredientRole.CATALYST, x, y)
            .setBackground(CreateRecipeCategory.getRenderedSlot(), -1, -1)
            .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(fluid.getFluids()))
            .setFluidRenderer(fluid.amount(), false, SIZE, SIZE);
    }
}
