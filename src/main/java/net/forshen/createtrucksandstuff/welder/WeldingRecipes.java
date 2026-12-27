package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import java.util.Comparator;
import java.util.List;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The recipe type of the Welder. */
public final class WeldingRecipes {
    private static final ResourceLocation ID =
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "welding");
    private static final DeferredRegister<RecipeType<?>> TYPES =
        DeferredRegister.create(Registries.RECIPE_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateTrucksAndStuff.MOD_ID);

    private static final DeferredHolder<RecipeType<?>, RecipeType<WeldingRecipe>> TYPE =
        TYPES.register(ID.getPath(), () -> RecipeType.simple(ID));
    private static final DeferredHolder<RecipeSerializer<?>, StandardProcessingRecipe.Serializer<WeldingRecipe>>
        SERIALIZER = SERIALIZERS.register(ID.getPath(),
            () -> new StandardProcessingRecipe.Serializer<>(WeldingRecipe::new));

    /** What Create asks of a recipe type. */
    public static final IRecipeTypeInfo TYPE_INFO = new IRecipeTypeInfo() {
        @Override
        public ResourceLocation getId() {
            return ID;
        }

        @SuppressWarnings("unchecked")
        @Override
        public <T extends RecipeSerializer<?>> T getSerializer() {
            return (T) SERIALIZER.get();
        }

        @SuppressWarnings("unchecked")
        @Override
        public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
            return (RecipeType<R>) (RecipeType<?>) TYPE.get();
        }
    };

    private WeldingRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        SERIALIZERS.register(modEventBus);
    }

    /** Every weld, the ones with the most ingredients first and always in the same order. */
    static List<WeldingRecipe> all(Level level) {
        return level.getRecipeManager().getAllRecipesFor(TYPE.get()).stream()
            .sorted(Comparator
                .comparing((RecipeHolder<WeldingRecipe> holder) -> -holder.value().getIngredients().size())
                .thenComparing(RecipeHolder::id))
            .map(RecipeHolder::value)
            .toList();
    }
}
