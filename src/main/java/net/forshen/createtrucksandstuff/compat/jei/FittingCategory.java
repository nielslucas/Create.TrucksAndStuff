package net.forshen.createtrucksandstuff.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import java.util.List;
import java.util.stream.Stream;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.forshen.createtrucksandstuff.fitting.FittingRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;

/** What it takes, an arrow and what it becomes. */
class FittingCategory extends CreateRecipeCategory<FittingRecipe> {
    static final int WIDTH = 116;
    static final int HEIGHT = 28;

    private static final int INPUT_X = 11;
    private static final int OUTPUT_X = 89;
    private static final int SLOT_Y = 6;

    FittingCategory(Info<FittingRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, FittingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, SLOT_Y)
            .setBackground(getRenderedSlot(), -1, -1)
            .addItemStacks(ingredientStacks(recipe));

        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, SLOT_Y)
            .setBackground(getRenderedSlot(), -1, -1)
            .addItemStack(getResultItem(recipe));
    }

    private static List<ItemStack> ingredientStacks(FittingRecipe recipe) {
        return Stream.of(recipe.getIngredients().getFirst().getItems())
            .map(stack -> stack.copyWithCount(recipe.ingredientCount))
            .toList();
    }

    @Override
    protected void draw(FittingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                        double mouseY) {
        AllGuiTextures.JEI_ARROW.render(graphics, 37, 9);
    }
}
