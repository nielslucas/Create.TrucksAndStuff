package net.forshen.createtrucksandstuff.track;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackBlockItem;
import com.simibubi.create.content.trains.track.TrackMaterial;
import com.simibubi.create.content.trains.track.TrackMaterialFactory;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Road track: Create train track of its own track type, so rail bogeys never drive on it and
 * Trucks and Stuff's road bogeys never drive on rails.
 */
public final class RoadTracks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);

    public static final TrackMaterial.TrackType ROAD = new TrackMaterial.TrackType(id("road"), RoadTrackBlock::new);

    // defaultModels() first: build() asserts a model holder on the client; standardModels() then replaces it
    public static final TrackMaterial DIRT_WHEEL_RUTS = TrackMaterialFactory.make(id("dirt_wheel_ruts"))
        .lang("Wheel Dirt Ruts")
        .block(NonNullSupplier.lazy(() -> RoadTracks.DIRT_WHEEL_RUTS_BLOCK::get))
        .particle(id("block/dirt_wheel_ruts"))
        .trackType(ROAD)
        .noRecipeGen()
        .defaultModels()
        .standardModels()
        .build();

    public static final DeferredBlock<TrackBlock> DIRT_WHEEL_RUTS_BLOCK = BLOCKS.register("dirt_wheel_ruts",
        () -> DIRT_WHEEL_RUTS.createBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIRT)
            .strength(0.8F)
            .sound(SoundType.GRAVEL)
            .noOcclusion()
            .forceSolidOn()));

    public static final DeferredItem<TrackBlockItem> DIRT_WHEEL_RUTS_ITEM = ITEMS.register("dirt_wheel_ruts",
        () -> new TrackBlockItem(DIRT_WHEEL_RUTS_BLOCK.get(), new Item.Properties()));

    public static final TrackMaterial MUD_WHEEL_RUTS = TrackMaterialFactory.make(id("mud_wheel_ruts"))
        .lang("Wheel Mud Ruts")
        .block(NonNullSupplier.lazy(() -> RoadTracks.MUD_WHEEL_RUTS_BLOCK::get))
        .particle(id("block/mud_wheel_ruts"))
        .trackType(ROAD)
        .noRecipeGen()
        .defaultModels()
        .standardModels()
        .build();

    public static final DeferredBlock<TrackBlock> MUD_WHEEL_RUTS_BLOCK = BLOCKS.register("mud_wheel_ruts",
        () -> MUD_WHEEL_RUTS.createBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.DIRT)
            .strength(0.8F)
            .sound(SoundType.MUD)
            .noOcclusion()
            .forceSolidOn()));

    public static final DeferredItem<TrackBlockItem> MUD_WHEEL_RUTS_ITEM = ITEMS.register("mud_wheel_ruts",
        () -> new TrackBlockItem(MUD_WHEEL_RUTS_BLOCK.get(), new Item.Properties()));

    private RoadTracks() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, path);
    }
}
