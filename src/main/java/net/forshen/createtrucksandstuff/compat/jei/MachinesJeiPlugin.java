package net.forshen.createtrucksandstuff.compat.jei;

import com.simibubi.create.compat.jei.category.CreateRecipeCategory;
import java.util.List;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.fitting.FittingRecipe;
import net.forshen.createtrucksandstuff.fitting.FittingTables;
import net.forshen.createtrucksandstuff.waterjet.WaterjetCuttingRecipe;
import net.forshen.createtrucksandstuff.waterjet.WaterjetRecipes;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.welder.Welders;
import net.forshen.createtrucksandstuff.welder.WeldingRecipe;
import net.forshen.createtrucksandstuff.welder.WeldingRecipes;
import net.minecraft.resources.ResourceLocation;

/** Shows the machines' recipes in JEI, and through it in EMI. Only JEI loads this class, so the mod runs without it. */
@JeiPlugin
public class MachinesJeiPlugin implements IModPlugin {
    private static final int WIDTH = 177;
    private static final int HEIGHT = 85;

    private List<CreateRecipeCategory<?>> categories = List.of();

    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        categories = List.of(
            new CreateRecipeCategory.Builder<>(WaterjetCuttingRecipe.class)
                .addTypedRecipes(WaterjetRecipes.TYPE_INFO)
                .catalyst(Waterjets.WATERJET_ITEM::get)
                .catalyst(Waterjets.CUTTING_TABLE_ITEM::get)
                .itemIcon(Waterjets.WATERJET_ITEM.get())
                .emptyBackground(WIDTH, HEIGHT)
                .build(WaterjetRecipes.TYPE_INFO.getId(), WaterjetCuttingCategory::new),
            new CreateRecipeCategory.Builder<>(WeldingRecipe.class)
                .addTypedRecipes(WeldingRecipes.TYPE_INFO)
                .catalyst(Welders.WELDER_ITEM::get)
                .catalyst(Welders.WELDING_TABLE_ITEM::get)
                .itemIcon(Welders.WELDER_ITEM.get())
                .emptyBackground(WIDTH, HEIGHT)
                .build(WeldingRecipes.TYPE_INFO.getId(), WeldingCategory::new),
            new CreateRecipeCategory.Builder<>(FittingRecipe.class)
                .addTypedRecipes(FittingTables.RECIPE_TYPE::get)
                .catalyst(FittingTables.FITTING_TABLE_ITEM::get)
                .itemIcon(FittingTables.FITTING_TABLE_ITEM.get())
                .emptyBackground(FittingCategory.WIDTH, FittingCategory.HEIGHT)
                .build(FittingTables.RECIPE_ID, FittingCategory::new));

        categories.forEach(registration::addRecipeCategories);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        categories.forEach(category -> category.registerRecipes(registration));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        categories.forEach(category -> category.registerCatalysts(registration));
    }
}
