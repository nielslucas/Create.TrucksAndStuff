package net.forshen.createtrucksandstuff.ground;

import com.simibubi.create.content.trains.track.TrackBlock;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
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

    public static final DeferredBlock<TruckMudSlabBlock> SOFT_MUD_SLAB = mudSlab("soft_mud_slab", MapColor.DIRT, 8, 8);
    public static final DeferredBlock<TruckMudSlabBlock> DEEP_MUD_SLAB =
        mudSlab("deep_mud_slab", MapColor.TERRACOTTA_BROWN, 12, 0);

    public static final DeferredItem<BlockItem> GRASS_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRASS_SLAB);
    public static final DeferredItem<BlockItem> DIRT_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DIRT_SLAB);
    public static final DeferredItem<BlockItem> GRAVEL_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRAVEL_SLAB);
    public static final DeferredItem<BlockItem> SOFT_MUD_ITEM = ITEMS.registerSimpleBlockItem(SOFT_MUD);
    public static final DeferredItem<BlockItem> DEEP_MUD_ITEM = ITEMS.registerSimpleBlockItem(DEEP_MUD);
    public static final DeferredItem<BlockItem> SOFT_MUD_SLAB_ITEM = ITEMS.registerSimpleBlockItem(SOFT_MUD_SLAB);
    public static final DeferredItem<BlockItem> DEEP_MUD_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DEEP_MUD_SLAB);

    private static final double HALF = 0.5;

    private RoadGround() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    /** Whether trucks sink into it; not Minecraft's own mud. */
    public static boolean isMud(BlockState state) {
        return state.getBlock() instanceof TruckMudGround;
    }

    /** Whether this is one slab of mud, in the given half of its block. */
    public static boolean isMudSlab(BlockState state, SlabType half) {
        return state.getBlock() instanceof TruckMudSlabBlock && state.getValue(SlabBlock.TYPE) == half;
    }

    public static boolean isUnderBottomlessMud(BlockGetter level, BlockPos position) {
        return level.getBlockState(position.above()).getBlock() instanceof TruckMudGround above && above.isBottomless();
    }

    /**
     * How far a truck sinks into the mud whose top is at a height, in blocks; 0 when there is no mud with its top there,
     * or when other ground lies on it.
     *
     * @param halfY the height in half blocks
     */
    public static double sinkDepth(BlockGetter level, int blockX, int halfY, int blockZ) {
        BlockPos position = new BlockPos(blockX, Math.floorDiv(halfY - 1, 2), blockZ);
        BlockState state = level.getBlockState(position);
        boolean isHalfway = Math.floorMod(halfY, 2) == 1;

        if (!(state.getBlock() instanceof TruckMudGround mud) || isMudSlab(state, SlabType.BOTTOM) != isHalfway) {
            return 0;
        }

        if (isHalfway) {
            // no deeper than the slab on firm ground
            return isMud(level.getBlockState(position.below())) ? mud.sinkDepth() : Math.min(mud.sinkDepth(), HALF);
        }

        if (isCovered(level, position.above())) {
            return 0;
        }

        return isMudSlab(state, SlabType.TOP) ? Math.min(mud.sinkDepth(), HALF) : mud.sinkDepth();
    }

    /** Whether the block above mud lies on it as ground; a flat road does not, a steep one brings its own earth. */
    private static boolean isCovered(BlockGetter level, BlockPos above) {
        BlockState state = level.getBlockState(above);

        if (state.getBlock() instanceof TrackBlock) {
            return state.getValue(TrackBlock.SHAPE).getAxes().stream().anyMatch(axis -> axis.y != 0);
        }

        return state.isFaceSturdy(level, above, Direction.DOWN);
    }

    private static DeferredBlock<SlabBlock> slab(String name, MapColor mapColor, SoundType sound) {
        return BLOCKS.register(name, () -> new SlabBlock(BlockBehaviour.Properties.of()
            .mapColor(mapColor)
            .strength(0.5F)
            .sound(sound)));
    }

    private static DeferredBlock<TruckMudSlabBlock> mudSlab(String name, MapColor mapColor, int sinkPixels,
        int collisionPixels) {
        return BLOCKS.register(name, () -> new TruckMudSlabBlock(mudProperties(mapColor)
            .isRedstoneConductor((state, level, position) -> state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE),
            sinkPixels, collisionPixels));
    }

    private static DeferredBlock<TruckMudBlock> mud(String name, MapColor mapColor, int sinkPixels,
        int collisionPixels) {
        return BLOCKS.register(name, () -> new TruckMudBlock(
            mudProperties(mapColor).isRedstoneConductor((state, level, position) -> true), sinkPixels, collisionPixels));
    }

    // dynamic: what you stand on in the mud depends on the block above it; such a block only keeps water out when it is
    // forced to be solid
    private static BlockBehaviour.Properties mudProperties(MapColor mapColor) {
        return BlockBehaviour.Properties.of()
            .mapColor(mapColor)
            .strength(0.5F)
            .dynamicShape()
            .forceSolidOn()
            .sound(SoundType.MUD);
    }
}
