package net.forshen.createtrucksandstuff.fitting;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The Fitting Table, where a player turns one truck part into another by hand, with its menu and recipes. */
public final class FittingTables {
    public static final ResourceLocation RECIPE_ID =
        ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "fitting");

    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
        DeferredRegister.create(Registries.MENU, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
        DeferredRegister.create(Registries.RECIPE_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
        DeferredRegister.create(Registries.RECIPE_SERIALIZER, CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<FittingTableBlock> FITTING_TABLE =
        BLOCKS.registerBlock("fitting_table", FittingTableBlock::new, BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(1.5F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion());
    public static final DeferredItem<BlockItem> FITTING_TABLE_ITEM = ITEMS.registerSimpleBlockItem(FITTING_TABLE);

    public static final DeferredHolder<MenuType<?>, MenuType<FittingTableMenu>> MENU =
        MENUS.register("fitting_table", () -> new MenuType<>(FittingTableMenu::new, FeatureFlags.DEFAULT_FLAGS));
    public static final DeferredHolder<RecipeType<?>, RecipeType<FittingRecipe>> RECIPE_TYPE =
        RECIPE_TYPES.register(RECIPE_ID.getPath(), () -> RecipeType.simple(RECIPE_ID));
    public static final DeferredHolder<RecipeSerializer<?>, FittingRecipe.Serializer> RECIPE_SERIALIZER =
        RECIPE_SERIALIZERS.register(RECIPE_ID.getPath(), FittingRecipe.Serializer::new);

    private FittingTables() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        MENUS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
    }
}
