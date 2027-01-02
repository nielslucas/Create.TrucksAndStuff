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

/** Ground to build up the terrain under roads: slabs, and ground to sink into. */
public final class RoadGround {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    private static final Material MUD = new Material(RutProfile.MUD, MapColor.DIRT, SoundType.MUD);
    private static final Material DARK_MUD =
        new Material(RutProfile.MUD, MapColor.TERRACOTTA_BROWN, SoundType.MUD);
    private static final Material SAND = new Material(RutProfile.SAND, MapColor.SAND, SoundType.SAND);
    private static final Material SNOW = new Material(RutProfile.SNOW, MapColor.SNOW, SoundType.SNOW);

    private static final Material EARTH = new Material(RutProfile.EARTH, MapColor.DIRT, SoundType.GRAVEL);
    private static final Material GRASS = new Material(RutProfile.EARTH, MapColor.GRASS, SoundType.GRASS);

    public static final DeferredBlock<SlabBlock> GRASS_SLAB = slab("grass_slab", MapColor.GRASS, SoundType.GRASS);
    public static final DeferredBlock<SlabBlock> DIRT_SLAB = slab("dirt_slab", MapColor.DIRT, SoundType.GRAVEL);
    public static final DeferredBlock<SlabBlock> GRAVEL_SLAB = slab("gravel_slab", MapColor.STONE, SoundType.GRAVEL);

    public static final DeferredBlock<SinkingBlock> SOFT_MUD = sinking("soft_mud", MUD, 8, 8);
    public static final DeferredBlock<SinkingBlock> DEEP_MUD = sinking("deep_mud", DARK_MUD, 12, 0);

    public static final DeferredBlock<SinkingSlabBlock> SOFT_MUD_SLAB = sinkingSlab("soft_mud_slab", MUD, 8, 8);
    public static final DeferredBlock<SinkingSlabBlock> DEEP_MUD_SLAB = sinkingSlab("deep_mud_slab", DARK_MUD, 12, 0);

    public static final DeferredBlock<SinkingBlock> SOFT_SAND = sinking("soft_sand", SAND, 8, 8);
    public static final DeferredBlock<SinkingBlock> DEEP_SAND = sinking("deep_sand", SAND, 12, 0);
    public static final DeferredBlock<SinkingSlabBlock> SOFT_SAND_SLAB = sinkingSlab("soft_sand_slab", SAND, 8, 8);
    public static final DeferredBlock<SinkingSlabBlock> DEEP_SAND_SLAB = sinkingSlab("deep_sand_slab", SAND, 12, 0);

    public static final DeferredBlock<SinkingBlock> SOFT_SNOW = sinking("soft_snow", SNOW, 8, 8);
    public static final DeferredBlock<SinkingBlock> DEEP_SNOW = sinking("deep_snow", SNOW, 12, 0);
    public static final DeferredBlock<SinkingSlabBlock> SOFT_SNOW_SLAB = sinkingSlab("soft_snow_slab", SNOW, 8, 8);
    public static final DeferredBlock<SinkingSlabBlock> DEEP_SNOW_SLAB = sinkingSlab("deep_snow_slab", SNOW, 12, 0);

    // firm enough to walk on
    public static final DeferredBlock<SinkingBlock> SOFT_DIRT = sinking("soft_dirt", EARTH, 2, 16);
    public static final DeferredBlock<SinkingBlock> SOFT_GRASS = sinking("soft_grass", GRASS, 2, 16);
    public static final DeferredBlock<SinkingSlabBlock> SOFT_DIRT_SLAB = sinkingSlab("soft_dirt_slab", EARTH, 2, 16);
    public static final DeferredBlock<SinkingSlabBlock> SOFT_GRASS_SLAB = sinkingSlab("soft_grass_slab", GRASS, 2, 16);

    public static final DeferredItem<BlockItem> GRASS_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRASS_SLAB);
    public static final DeferredItem<BlockItem> DIRT_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DIRT_SLAB);
    public static final DeferredItem<BlockItem> GRAVEL_SLAB_ITEM = ITEMS.registerSimpleBlockItem(GRAVEL_SLAB);
    public static final DeferredItem<BlockItem> SOFT_MUD_ITEM = ITEMS.registerSimpleBlockItem(SOFT_MUD);
    public static final DeferredItem<BlockItem> DEEP_MUD_ITEM = ITEMS.registerSimpleBlockItem(DEEP_MUD);
    public static final DeferredItem<BlockItem> SOFT_MUD_SLAB_ITEM = ITEMS.registerSimpleBlockItem(SOFT_MUD_SLAB);
    public static final DeferredItem<BlockItem> DEEP_MUD_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DEEP_MUD_SLAB);
    public static final DeferredItem<BlockItem> SOFT_SAND_ITEM = ITEMS.registerSimpleBlockItem(SOFT_SAND);
    public static final DeferredItem<BlockItem> DEEP_SAND_ITEM = ITEMS.registerSimpleBlockItem(DEEP_SAND);
    public static final DeferredItem<BlockItem> SOFT_SAND_SLAB_ITEM = ITEMS.registerSimpleBlockItem(SOFT_SAND_SLAB);
    public static final DeferredItem<BlockItem> DEEP_SAND_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DEEP_SAND_SLAB);
    public static final DeferredItem<BlockItem> SOFT_SNOW_ITEM = ITEMS.registerSimpleBlockItem(SOFT_SNOW);
    public static final DeferredItem<BlockItem> DEEP_SNOW_ITEM = ITEMS.registerSimpleBlockItem(DEEP_SNOW);
    public static final DeferredItem<BlockItem> SOFT_SNOW_SLAB_ITEM = ITEMS.registerSimpleBlockItem(SOFT_SNOW_SLAB);
    public static final DeferredItem<BlockItem> DEEP_SNOW_SLAB_ITEM = ITEMS.registerSimpleBlockItem(DEEP_SNOW_SLAB);
    public static final DeferredItem<BlockItem> SOFT_DIRT_ITEM = ITEMS.registerSimpleBlockItem(SOFT_DIRT);
    public static final DeferredItem<BlockItem> SOFT_GRASS_ITEM = ITEMS.registerSimpleBlockItem(SOFT_GRASS);
    public static final DeferredItem<BlockItem> SOFT_DIRT_SLAB_ITEM = ITEMS.registerSimpleBlockItem(SOFT_DIRT_SLAB);
    public static final DeferredItem<BlockItem> SOFT_GRASS_SLAB_ITEM = ITEMS.registerSimpleBlockItem(SOFT_GRASS_SLAB);

    private static final double HALF = 0.5;

    /** What a kind of sinking ground is made of. */
    private record Material(RutProfile rutProfile, MapColor mapColor, SoundType sound) {
    }

    private RoadGround() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    /** Whether trucks sink into it; not Minecraft's own mud, sand and snow. */
    public static boolean isSinking(BlockState state) {
        return state.getBlock() instanceof SinkingGround;
    }

    /** Whether this is one slab to sink into, in the given half of its block. */
    public static boolean isSinkingSlab(BlockState state, SlabType half) {
        return state.getBlock() instanceof SinkingSlabBlock && state.getValue(SlabBlock.TYPE) == half;
    }

    public static boolean isUnderBottomless(BlockGetter level, BlockPos position) {
        return level.getBlockState(position.above()).getBlock() instanceof SinkingGround above && above.isBottomless();
    }

    /**
     * How far a truck sinks into the ground whose top is at a height, in blocks; 0 when there is none with its top there,
     * or when other ground lies on it.
     *
     * @param halfY the height in half blocks
     */
    public static double sinkDepth(BlockGetter level, int blockX, int halfY, int blockZ) {
        BlockPos position = blockBelow(blockX, halfY, blockZ);
        BlockState state = level.getBlockState(position);
        boolean isHalfway = Math.floorMod(halfY, 2) == 1;

        if (!(state.getBlock() instanceof SinkingGround mud) || isSinkingSlab(state, SlabType.BOTTOM) != isHalfway) {
            return 0;
        }

        if (isHalfway) {
            // no deeper than the slab on firm ground
            return isSinking(level.getBlockState(position.below())) ? mud.sinkDepth() : Math.min(mud.sinkDepth(), HALF);
        }

        if (isCovered(level, position.above())) {
            return 0;
        }

        return isSinkingSlab(state, SlabType.TOP) ? Math.min(mud.sinkDepth(), HALF) : mud.sinkDepth();
    }

    /** The shape of the tracks in the ground whose top is at a height, in half blocks. */
    public static RutProfile rutProfile(BlockGetter level, int blockX, int halfY, int blockZ) {
        return rutProfile(level.getBlockState(blockBelow(blockX, halfY, blockZ)));
    }

    public static RutProfile rutProfile(BlockState state) {
        return state.getBlock() instanceof SinkingGround ground ? ground.rutProfile() : RutProfile.MUD;
    }

    /** The block that has its top, or the top of its lower half, at a height in half blocks. */
    public static BlockPos blockBelow(int blockX, int halfY, int blockZ) {
        return new BlockPos(blockX, Math.floorDiv(halfY - 1, 2), blockZ);
    }

    /** Whether the block above mud or sand lies on it as ground; a flat road does not, a steep one brings its own earth. */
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

    private static DeferredBlock<SinkingSlabBlock> sinkingSlab(String name, Material material, int sinkPixels,
        int collisionPixels) {
        return BLOCKS.register(name, () -> new SinkingSlabBlock(sinkingProperties(material)
            .isRedstoneConductor((state, level, position) -> state.getValue(SlabBlock.TYPE) == SlabType.DOUBLE),
            material.rutProfile, sinkPixels, collisionPixels));
    }

    private static DeferredBlock<SinkingBlock> sinking(String name, Material material, int sinkPixels,
        int collisionPixels) {
        return BLOCKS.register(name, () -> new SinkingBlock(
            sinkingProperties(material).isRedstoneConductor((state, level, position) -> true), material.rutProfile,
            sinkPixels, collisionPixels));
    }

    // dynamic: what you stand on in it depends on the block above; such a block only keeps water out when it is forced
    // to be solid
    private static BlockBehaviour.Properties sinkingProperties(Material material) {
        return BlockBehaviour.Properties.of()
            .mapColor(material.mapColor)
            .strength(0.5F)
            .dynamicShape()
            .forceSolidOn()
            .sound(material.sound);
    }
}
