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

/** Laid out like the Welder's page: the water after the item, and the parts below the arrow. */
class WaterjetCuttingCategory extends CreateRecipeCategory<WaterjetCuttingRecipe> {
    private static final int SLOT_SPACING = 19;
    private static final int SLOT_Y = 51;
    private static final int INPUT_X = 27;
    private static final int OUTPUT_X = 131;

    private final AnimatedWaterjet waterjet = new AnimatedWaterjet();

    WaterjetCuttingCategory(Info<WaterjetCuttingRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, WaterjetCuttingRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, INPUT_X, SLOT_Y)
            .setBackground(getRenderedSlot(), -1, -1)
            .addIngredients(recipe.getIngredients().getFirst());
        MachineFluidSlot.add(builder, INPUT_X + SLOT_SPACING, SLOT_Y, recipe.getRequiredFluid());

        int slotX = OUTPUT_X;

        for (ProcessingOutput output : recipe.getRollableResults()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, slotX, SLOT_Y)
                .setBackground(getRenderedSlot(output), -1, -1)
                .addItemStack(output.getStack())
                .addRichTooltipCallback(addStochasticTooltip(output));

            slotX += SLOT_SPACING;
        }
    }

    @Override
    protected void draw(WaterjetCuttingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                        double mouseY) {
        // above the middle of the parts
        int arrowShift = (recipe.getRollableResults().size() - 1) * SLOT_SPACING / 2;

        AllGuiTextures.JEI_DOWN_ARROW.render(graphics, OUTPUT_X - 6 + arrowShift, 32);
        AllGuiTextures.JEI_SHADOW.render(graphics, 71, 69);
        waterjet.draw(graphics, getBackground().getWidth() / 2 - 2, 39);
    }
}
