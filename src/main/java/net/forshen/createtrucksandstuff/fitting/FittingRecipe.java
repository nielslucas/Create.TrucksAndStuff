package net.forshen.createtrucksandstuff.fitting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SingleItemRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Turns one kind of item into another at the Fitting Table. Its JSON looks like a stonecutting recipe, with an optional
 * "ingredient_count" for how many of the item it uses up.
 */
public class FittingRecipe extends SingleItemRecipe {
    public final int ingredientCount;

    public FittingRecipe(String group, Ingredient ingredient, int ingredientCount, ItemStack result) {
        super(FittingTables.RECIPE_TYPE.get(), FittingTables.RECIPE_SERIALIZER.get(), group, ingredient, result);

        this.ingredientCount = ingredientCount;
    }

    // looks only at the kind of item, so the table can also show what the player has too few items for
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

    static class Serializer implements RecipeSerializer<FittingRecipe> {
        private static final MapCodec<FittingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.STRING.optionalFieldOf("group", "").forGetter(recipe -> recipe.group),
            Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(recipe -> recipe.ingredient),
            ExtraCodecs.POSITIVE_INT.optionalFieldOf("ingredient_count", 1).forGetter(recipe -> recipe.ingredientCount),
            ItemStack.STRICT_CODEC.fieldOf("result").forGetter(recipe -> recipe.result)
        ).apply(instance, FittingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, FittingRecipe> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, recipe -> recipe.group,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.ingredient,
            ByteBufCodecs.VAR_INT, recipe -> recipe.ingredientCount,
            ItemStack.STREAM_CODEC, recipe -> recipe.result,
            FittingRecipe::new);

        @Override
        public MapCodec<FittingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FittingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
