package net.forshen.createtrucksandstuff.ground;

import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Ground to build up the terrain under roads: slabs, and mud to sink into. */
public final class RoadGround {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<SlabBlock> GRASS_SLAB = slab("grass_slab", MapColor.GRASS, SoundType.GRASS);
    public static final DeferredBlock<SlabBlock> DIRT_SLAB = slab("dirt_slab", MapColor.DIRT, SoundType.GRAVEL);
    public static final DeferredBlock<SlabBlock> GRAVEL_SLAB = slab("gravel_slab", MapColor.STONE, SoundType.GRAVEL);

    public static final DeferredBlock<TruckMudBlock> SOFT_MUD = mud("soft_mud", MapColor.DIRT, 8, 8);
    public static final DeferredBlock<TruckMudBlock> DEEP_MUD = mud("deep_mud", MapColor.TERRACOTTA_BROWN, 12, 0);

    public static final DeferredItem<BlockItem> GRASS_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRASS_SLAB);
    public static final DeferredItem<BlockItem> DIRT_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DIRT_SLAB);
    public static final DeferredItem<BlockItem> GRAVEL_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRAVEL_SLAB);
    public static final DeferredItem<BlockItem> SOFT_MUD_ITEM = ITEMS.registerSimpleBlockItem(SOFT_MUD);
    public static final DeferredItem<BlockItem> DEEP_MUD_ITEM = ITEMS.registerSimpleBlockItem(DEEP_MUD);

    private RoadGround() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    /** Whether trucks sink into it; not Minecraft's own mud. */
    public static boolean isMud(BlockState state) {
        return state.getBlock() instanceof TruckMudBlock;
    }

    /** How far a truck sinks into this block, in blocks; 0 for anything but mud. */
    public static double sinkDepth(BlockState state) {
        return state.getBlock() instanceof TruckMudBlock mud ? mud.sinkDepth : 0;
    }

    private static DeferredBlock<SlabBlock> slab(String name, MapColor mapColor, SoundType sound) {
        return BLOCKS.register(name, () -> new SlabBlock(BlockBehaviour.Properties.of()
            .mapColor(mapColor)
            .strength(0.5F)
            .sound(sound)));
    }

    // dynamic: what you stand on in the mud depends on the block above it; such a block only keeps water out when it is
    // forced to be solid
    private static DeferredBlock<TruckMudBlock> mud(String name, MapColor mapColor, int sinkPixels,
        int collisionPixels) {
        return BLOCKS.register(name, () -> new TruckMudBlock(BlockBehaviour.Properties.of()
            .mapColor(mapColor)
            .strength(0.5F)
            .isRedstoneConductor((state, level, position) -> true)
            .dynamicShape()
            .forceSolidOn()
            .sound(SoundType.MUD), sinkPixels, collisionPixels));
    }
}
