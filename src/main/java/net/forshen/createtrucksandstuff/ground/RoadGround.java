package net.forshen.createtrucksandstuff.ground;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Ground slabs to build up the terrain under roads. */
public final class RoadGround {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<SlabBlock> GRASS_SLAB = slab("grass_slab", MapColor.GRASS, SoundType.GRASS);
    public static final DeferredBlock<SlabBlock> DIRT_SLAB = slab("dirt_slab", MapColor.DIRT, SoundType.GRAVEL);
    public static final DeferredBlock<SlabBlock> GRAVEL_SLAB = slab("gravel_slab", MapColor.STONE, SoundType.GRAVEL);

    public static final DeferredItem<BlockItem> GRASS_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRASS_SLAB);
    public static final DeferredItem<BlockItem> DIRT_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DIRT_SLAB);
    public static final DeferredItem<BlockItem> GRAVEL_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRAVEL_SLAB);

    private RoadGround() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    private static DeferredBlock<SlabBlock> slab(String name, MapColor mapColor, SoundType sound) {
        return BLOCKS.register(name, () -> new SlabBlock(BlockBehaviour.Properties.of()
            .mapColor(mapColor)
            .strength(0.5F)
            .sound(sound)));
    }
}
