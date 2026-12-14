package net.forshen.createtrucksandstuff.frame;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Truck chassis blocks to build a truck on between its bogeys, fenders over its tyres, a flatbed floor, and a grille
 * with a bull bar on its front.
 */
public final class TruckFrames {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);

    public static final DeferredBlock<TruckFrameBlock> TRUCK_FRAME = BLOCKS.register("truck_frame",
        () -> new TruckFrameBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> TRUCK_FRAME_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FRAME);

    public static final DeferredBlock<TruckFenderBlock> TRUCK_FENDER = BLOCKS.register("truck_fender",
        () -> new TruckFenderBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> TRUCK_FENDER_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FENDER);

    public static final DeferredBlock<TruckGrilleBlock> TRUCK_GRILLE = BLOCKS.register("truck_grille",
        () -> new TruckGrilleBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> TRUCK_GRILLE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_GRILLE);

    public static final DeferredBlock<TruckGrilleFullBlock> TRUCK_GRILLE_BLOCK = BLOCKS.register("truck_grille_block",
        () -> new TruckGrilleFullBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> TRUCK_GRILLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_GRILLE_BLOCK);

    public static final DeferredBlock<TruckBullBarBlock> TRUCK_BULL_BAR = BLOCKS.register("truck_bull_bar",
        () -> new TruckBullBarBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops()));

    public static final DeferredItem<BlockItem> TRUCK_BULL_BAR_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_BULL_BAR);

    public static final DeferredBlock<TruckFlatbedBlock> TRUCK_FLATBED = BLOCKS.register("truck_flatbed",
        () -> new TruckFlatbedBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.0F, 3.0F)
            .sound(SoundType.WOOD)));

    public static final DeferredItem<BlockItem> TRUCK_FLATBED_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FLATBED);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TruckFrameBlockEntity>> TRUCK_FRAME_ENTITY =
        BLOCK_ENTITY_TYPES.register("truck_frame",
            () -> BlockEntityType.Builder.of(TruckFrameBlockEntity::new, TRUCK_FRAME.get()).build(null));

    private TruckFrames() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(TruckFrames::onCommonSetup);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> MovementBehaviour.REGISTRY.register(TRUCK_FRAME.get(), new TruckFrameMovement()));
    }
}
