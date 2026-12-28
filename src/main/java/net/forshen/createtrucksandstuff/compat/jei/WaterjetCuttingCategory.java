package net.forshen.createtrucksandstuff.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.forshen.createtrucksandstuff.waterjet.WaterjetCuttingRecipe;
import net.minecraft.client.gui.GuiGraphics;

/** Laid out like Create's own pressing page, with the water above the item. */
class WaterjetCuttingCategory extends CreateRecipeCategory<WaterjetCuttingRecipe> {
    private static final int SLOT_SPACING = 19;

    private final AnimatedWaterjet waterjet = new AnimatedWaterjet();

    WaterjetCuttingCategory(Info<WaterjetCuttingRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, WaterjetCuttingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 27, 51)
            .setBackground(getRenderedSlot(), -1, -1)
            .addIngredients(recipe.getIngredients().getFirst());
        MachineFluidSlot.add(builder, 27, 32, recipe.getRequiredFluid());

        int slotX = 131;

        for (ProcessingOutput output : recipe.getRollableResults()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, slotX, 50)
                .setBackground(getRenderedSlot(output), -1, -1)
                .addItemStack(output.getStack())
                .addRichTooltipCallback(addStochasticTooltip(output));

            slotX += SLOT_SPACING;
        }
    }

    @Override
    protected void draw(WaterjetCuttingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                        double mouseY) {
        AllGuiTextures.JEI_SHADOW.render(graphics, 61, 41);
        AllGuiTextures.JEI_LONG_ARROW.render(graphics, 52, 54);
        waterjet.draw(graphics, getBackground().getWidth() / 2 - 12, 37);
    }
}
