package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import java.util.Comparator;
import java.util.List;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The recipe type of the Waterjet. */
public final class WaterjetRecipes {
    private static final ResourceLocation ID =
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "waterjet_cutting");
    private static final DeferredRegister<RecipeType<?>> TYPES =
        DeferredRegister.create(Registries.RECIPE_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateTrucksAndStuff.MOD_ID);

    private static final DeferredHolder<RecipeType<?>, RecipeType<WaterjetCuttingRecipe>> TYPE =
        TYPES.register(ID.getPath(), () -> RecipeType.simple(ID));
    private static final DeferredHolder<RecipeSerializer<?>, StandardProcessingRecipe.Serializer<WaterjetCuttingRecipe>>
        SERIALIZER = SERIALIZERS.register(ID.getPath(),
            () -> new StandardProcessingRecipe.Serializer<>(WaterjetCuttingRecipe::new));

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

    private WaterjetRecipes() {
    }

    public static void register(IEventBus modEventBus) {
        TYPES.register(modEventBus);
        SERIALIZERS.register(modEventBus);
    }

    /** Every cut the Waterjet can do on this item, always in the same order. */
    public static List<Cut<Item, WaterjetCuttingRecipe>> cutsOf(Level level, Item item) {
        SingleRecipeInput input = new SingleRecipeInput(new ItemStack(item));

        return level.getRecipeManager().getAllRecipesFor(TYPE.get()).stream()
            .filter(holder -> holder.value().matches(input, level))
            .sorted(Comparator.comparing(RecipeHolder::id))
            .map(holder -> cut(holder.value()))
            .toList();
    }

    private static Cut<Item, WaterjetCuttingRecipe> cut(WaterjetCuttingRecipe recipe) {
        ItemStack part = recipe.getRollableResults().getFirst().getStack();

        return new Cut<>(part.getItem(), part.getCount(), recipe.getRequiredFluid().amount(), recipe.getProcessingDuration(), recipe);
    }
}
