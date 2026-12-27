package net.forshen.createtrucksandstuff.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.waterjet.WaterjetCuttingRecipe;
import net.forshen.createtrucksandstuff.waterjet.WaterjetRecipes;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.minecraft.resources.ResourceLocation;

/** Shows the Waterjet recipes in JEI, and through it in EMI. Only JEI loads this class, so the mod runs without it. */
@JeiPlugin
public class WaterjetJeiPlugin implements IModPlugin {
    private static final int WIDTH = 177;
    private static final int HEIGHT = 72;

    private CreateRecipeCategory<WaterjetCuttingRecipe> cutting;

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        cutting = new CreateRecipeCategory.Builder<>(WaterjetCuttingRecipe.class)
            .addTypedRecipes(WaterjetRecipes.TYPE_INFO)
            .catalyst(Waterjets.WATERJET_ITEM::get)
            .itemIcon(Waterjets.WATERJET_ITEM.get())
            .emptyBackground(WIDTH, HEIGHT)
            .build(WaterjetRecipes.TYPE_INFO.getId(), WaterjetCuttingCategory::new);

        registration.addRecipeCategories(cutting);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        cutting.registerRecipes(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        cutting.registerCatalysts(registration);
    }
}
