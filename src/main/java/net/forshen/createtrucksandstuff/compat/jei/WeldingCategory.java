package net.forshen.createtrucksandstuff.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.item.ItemHelper;
import java.util.List;
import java.util.stream.Stream;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.createmod.catnip.data.Pair;
import net.forshen.createtrucksandstuff.welder.WeldingRecipe;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.apache.commons.lang3.mutable.MutableInt;

/** Laid out like Create's own mixing page: equal ingredients in one slot, with the lava after them. */
class WeldingCategory extends CreateRecipeCategory<WeldingRecipe> {
    private static final int SLOT_SPACING = 19;
    private static final int SLOTS_PER_ROW = 3;
    private static final int INPUT_X = 17;
    private static final int SLOT_Y = 51;
    private static final int OUTPUT_X = 142;

    private final AnimatedWelder welder = new AnimatedWelder();

    WeldingCategory(Info<WeldingRecipe> info) {
        super(info);
    }

    @Override
    protected void setRecipe(IRecipeLayoutBuilder builder, WeldingRecipe recipe, IFocusGroup focuses) {
        List<Pair<Ingredient, MutableInt>> ingredients = ItemHelper.condenseIngredients(recipe.getIngredients());
        // one more slot for the lava
        int emptySlots = Math.max(SLOTS_PER_ROW - ingredients.size() - 1, 0);
        int firstX = INPUT_X + emptySlots * SLOT_SPACING / 2;

        for (int slot = 0; slot < ingredients.size(); slot++) {
            Pair<Ingredient, MutableInt> ingredient = ingredients.get(slot);
            int count = ingredient.getSecond().intValue();
            List<ItemStack> stacks = Stream.of(ingredient.getFirst().getItems())
                .map(stack -> stack.copyWithCount(count))
                .toList();

            builder.addSlot(RecipeIngredientRole.INPUT, slotX(firstX, slot), slotY(slot))
                .setBackground(getRenderedSlot(), -1, -1)
                .addItemStacks(stacks);
        }

        SizedFluidIngredient lava = recipe.getRequiredFluid();

        // not an input: a Stock Keeper would look for it among its items and refuse the order
        builder.addSlot(RecipeIngredientRole.CATALYST, slotX(firstX, ingredients.size()), slotY(ingredients.size()))
            .setBackground(getRenderedSlot(), -1, -1)
            .addIngredients(NeoForgeTypes.FLUID_STACK, List.of(lava.getFluids()))
            .setFluidRenderer(lava.amount(), false, 16, 16);

        builder.addSlot(RecipeIngredientRole.OUTPUT, OUTPUT_X, SLOT_Y)
            .setBackground(getRenderedSlot(), -1, -1)
            .addItemStack(recipe.part());
    }

    @Override
    protected void draw(WeldingRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
                        double mouseY) {
        AllGuiTextures.JEI_DOWN_ARROW.render(graphics, 136, 32);
        AllGuiTextures.JEI_SHADOW.render(graphics, 81, 69);
        welder.draw(graphics, getBackground().getWidth() / 2 + 8, 39);
    }

    private static int slotX(int firstX, int slot) {
        return firstX + slot % SLOTS_PER_ROW * SLOT_SPACING;
    }

    private static int slotY(int slot) {
        return SLOT_Y - slot / SLOTS_PER_ROW * SLOT_SPACING;
    }
}
