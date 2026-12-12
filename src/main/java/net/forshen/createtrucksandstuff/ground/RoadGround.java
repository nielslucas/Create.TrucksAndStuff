package net.forshen.createtrucksandstuff.ground;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Ground layers to build up the terrain under roads. */
public final class RoadGround {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<LayersBlock> GRASS_LAYERS = layers("grass_layers", MapColor.GRASS, SoundType.GRASS);
    public static final DeferredBlock<LayersBlock> DIRT_LAYERS = layers("dirt_layers", MapColor.DIRT, SoundType.GRAVEL);
    public static final DeferredBlock<LayersBlock> GRAVEL_LAYERS = layers("gravel_layers", MapColor.STONE, SoundType.GRAVEL);

    public static final DeferredItem<BlockItem> GRASS_LAYERS_ITEM = ITEMS.registerSimpleBlockItem(GRASS_LAYERS);
    public static final DeferredItem<BlockItem> DIRT_LAYERS_ITEM = ITEMS.registerSimpleBlockItem(DIRT_LAYERS);
    public static final DeferredItem<BlockItem> GRAVEL_LAYERS_ITEM = ITEMS.registerSimpleBlockItem(GRAVEL_LAYERS);

    private RoadGround() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    private static DeferredBlock<LayersBlock> layers(String name, MapColor mapColor, SoundType sound) {
        return BLOCKS.register(name, () -> new LayersBlock(BlockBehaviour.Properties.of()
            .mapColor(mapColor)
            .strength(0.5F)
            .sound(sound)));
    }
}
