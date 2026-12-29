package net.forshen.createtrucksandstuff.fitting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** Turns one item into another at the Fitting Table. Its JSON looks like a stonecutting recipe. */
public class FittingRecipe extends SingleItemRecipe {
    public FittingRecipe(String group, Ingredient ingredient, ItemStack result) {
        super(FittingTables.RECIPE_TYPE.get(), FittingTables.RECIPE_SERIALIZER.get(), group, ingredient, result);
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    // keeps it out of the vanilla recipe book, which has no page for it
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public ItemStack getToastSymbol() {
        return FittingTables.FITTING_TABLE_ITEM.toStack();
    }

    static class Serializer extends SingleItemRecipe.Serializer<FittingRecipe> {
        Serializer() {
            super(FittingRecipe::new);
        }
    }
}
