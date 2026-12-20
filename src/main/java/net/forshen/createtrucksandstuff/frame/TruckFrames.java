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

    public static final DeferredBlock<TruckFrameBlock> TRUCK_FRAME = registerFrame("truck_frame");
    public static final DeferredItem<BlockItem> TRUCK_FRAME_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FRAME);
    public static final DeferredBlock<TruckFrameBlock> INDUSTRIAL_TRUCK_FRAME = registerFrame("industrial_truck_frame");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_FRAME_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_FRAME);

    public static final DeferredBlock<TruckFenderBlock> TRUCK_FENDER = registerFender("truck_fender", true);
    public static final DeferredItem<BlockItem> TRUCK_FENDER_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FENDER);
    public static final DeferredBlock<TruckFenderBlock> INDUSTRIAL_TRUCK_FENDER = registerFender("industrial_truck_fender", true);
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_FENDER_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_FENDER);

    public static final DeferredBlock<TruckFenderBlock> TRUCK_FENDER_HALF_BLOCK = registerFender("truck_fender_half_block", false);
    public static final DeferredItem<BlockItem> TRUCK_FENDER_HALF_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FENDER_HALF_BLOCK);
    public static final DeferredBlock<TruckFenderBlock> INDUSTRIAL_TRUCK_FENDER_HALF_BLOCK =
        registerFender("industrial_truck_fender_half_block", false);
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_FENDER_HALF_BLOCK_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_FENDER_HALF_BLOCK);
    public static final DeferredBlock<TruckFenderBlock> TRUCK_FENDER_FULL_BLOCK = registerFender("truck_fender_full_block", false);
    public static final DeferredItem<BlockItem> TRUCK_FENDER_FULL_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FENDER_FULL_BLOCK);
    public static final DeferredBlock<TruckFenderBlock> INDUSTRIAL_TRUCK_FENDER_FULL_BLOCK =
        registerFender("industrial_truck_fender_full_block", false);
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_FENDER_FULL_BLOCK_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_FENDER_FULL_BLOCK);

    public static final DeferredBlock<TruckFuelTankBlock> TRUCK_FUEL_TANK = registerFuelTank("truck_fuel_tank");
    public static final DeferredItem<BlockItem> TRUCK_FUEL_TANK_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FUEL_TANK);
    public static final DeferredBlock<TruckFuelTankBlock> INDUSTRIAL_TRUCK_FUEL_TANK =
        registerFuelTank("industrial_truck_fuel_tank");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_FUEL_TANK_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_FUEL_TANK);

    public static final DeferredBlock<TruckSaddleBlock> TRUCK_SADDLE = registerSaddle("truck_saddle");
    public static final DeferredItem<BlockItem> TRUCK_SADDLE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_SADDLE);
    public static final DeferredBlock<TruckSaddleBlock> INDUSTRIAL_TRUCK_SADDLE = registerSaddle("industrial_truck_saddle");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_SADDLE_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_SADDLE);
    public static final DeferredBlock<TruckKingpinBlock> TRUCK_KINGPIN = registerKingpin("truck_kingpin");
    public static final DeferredItem<BlockItem> TRUCK_KINGPIN_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_KINGPIN);
    public static final DeferredBlock<TruckKingpinBlock> INDUSTRIAL_TRUCK_KINGPIN = registerKingpin("industrial_truck_kingpin");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_KINGPIN_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_KINGPIN);

    public static final DeferredBlock<TruckGrilleBlock> TRUCK_GRILLE = registerGrille("truck_grille");
    public static final DeferredItem<BlockItem> TRUCK_GRILLE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_GRILLE);
    public static final DeferredBlock<TruckGrilleBlock> INDUSTRIAL_TRUCK_GRILLE = registerGrille("industrial_truck_grille");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_GRILLE_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_GRILLE);

    public static final DeferredBlock<TruckGrilleFullBlock> TRUCK_GRILLE_BLOCK = registerGrilleBlock("truck_grille_block");
    public static final DeferredItem<BlockItem> TRUCK_GRILLE_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_GRILLE_BLOCK);
    public static final DeferredBlock<TruckGrilleFullBlock> INDUSTRIAL_TRUCK_GRILLE_BLOCK =
        registerGrilleBlock("industrial_truck_grille_block");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_GRILLE_BLOCK_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_GRILLE_BLOCK);

    public static final DeferredBlock<TruckBullBarBlock> TRUCK_BULL_BAR = registerBullBar("truck_bull_bar");
    public static final DeferredItem<BlockItem> TRUCK_BULL_BAR_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_BULL_BAR);
    public static final DeferredBlock<TruckBullBarBlock> INDUSTRIAL_TRUCK_BULL_BAR = registerBullBar("industrial_truck_bull_bar");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_BULL_BAR_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_BULL_BAR);

    public static final DeferredBlock<TruckFlatbedBlock> TRUCK_FLATBED = registerFlatbed("truck_flatbed");
    public static final DeferredItem<BlockItem> TRUCK_FLATBED_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_FLATBED);
    public static final DeferredBlock<TruckFlatbedBlock> INDUSTRIAL_TRUCK_FLATBED = registerFlatbed("industrial_truck_flatbed");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_FLATBED_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_FLATBED);

    public static final DeferredBlock<TruckFlatbedBlock> TRUCK_STEEL_DECK = registerSteelDeck("truck_steel_deck");
    public static final DeferredItem<BlockItem> TRUCK_STEEL_DECK_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_STEEL_DECK);
    public static final DeferredBlock<TruckFlatbedBlock> INDUSTRIAL_TRUCK_STEEL_DECK =
        registerSteelDeck("industrial_truck_steel_deck");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_STEEL_DECK_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_STEEL_DECK);

    public static final DeferredBlock<TruckSteelDeckCornerBlock> TRUCK_STEEL_DECK_CORNER = BLOCKS.register(
        "truck_steel_deck_corner", () -> new TruckSteelDeckCornerBlock(metalProperties()));
    public static final DeferredItem<BlockItem> TRUCK_STEEL_DECK_CORNER_ITEM =
        ITEMS.registerSimpleBlockItem(TRUCK_STEEL_DECK_CORNER);
    public static final DeferredBlock<TruckSteelDeckCornerBlock> INDUSTRIAL_TRUCK_STEEL_DECK_CORNER = BLOCKS.register(
        "industrial_truck_steel_deck_corner", () -> new TruckSteelDeckCornerBlock(metalProperties()));
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_STEEL_DECK_CORNER_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_STEEL_DECK_CORNER);

    public static final DeferredBlock<TruckSteelDeckStepBlock> TRUCK_STEEL_DECK_STEP = BLOCKS.register(
        "truck_steel_deck_step", () -> new TruckSteelDeckStepBlock(metalProperties()));
    public static final DeferredItem<BlockItem> TRUCK_STEEL_DECK_STEP_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_STEEL_DECK_STEP);
    public static final DeferredBlock<TruckSteelDeckStepBlock> INDUSTRIAL_TRUCK_STEEL_DECK_STEP = BLOCKS.register(
        "industrial_truck_steel_deck_step", () -> new TruckSteelDeckStepBlock(metalProperties()));
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_STEEL_DECK_STEP_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_STEEL_DECK_STEP);
    public static final DeferredBlock<TruckSteelDeckRaisedStepBlock> TRUCK_STEEL_DECK_RAISED_STEP = BLOCKS.register(
        "truck_steel_deck_raised_step", () -> new TruckSteelDeckRaisedStepBlock(metalProperties()));
    public static final DeferredItem<BlockItem> TRUCK_STEEL_DECK_RAISED_STEP_ITEM =
        ITEMS.registerSimpleBlockItem(TRUCK_STEEL_DECK_RAISED_STEP);
    public static final DeferredBlock<TruckSteelDeckRaisedStepBlock> INDUSTRIAL_TRUCK_STEEL_DECK_RAISED_STEP =
        BLOCKS.register("industrial_truck_steel_deck_raised_step", () -> new TruckSteelDeckRaisedStepBlock(metalProperties()));
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_STEEL_DECK_RAISED_STEP_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_STEEL_DECK_RAISED_STEP);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TruckFrameBlockEntity>> TRUCK_FRAME_ENTITY =
        BLOCK_ENTITY_TYPES.register("truck_frame",
            () -> BlockEntityType.Builder.of(TruckFrameBlockEntity::new, TRUCK_FRAME.get(), INDUSTRIAL_TRUCK_FRAME.get())
                .build(null));

    private TruckFrames() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(TruckFrames::onCommonSetup);
    }

private static DeferredBlock<TruckFrameBlock> registerFrame(String id) {
        return BLOCKS.register(id, () -> new TruckFrameBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops()));
    }

    private static DeferredBlock<TruckFenderBlock> registerFender(String id, boolean endPieces) {
        return BLOCKS.register(id, () -> new TruckFenderBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops(), endPieces));
    }

    private static DeferredBlock<TruckFuelTankBlock> registerFuelTank(String id) {
        return BLOCKS.register(id, () -> new TruckFuelTankBlock(metalProperties()));
    }

    private static DeferredBlock<TruckSaddleBlock> registerSaddle(String id) {
        return BLOCKS.register(id, () -> new TruckSaddleBlock(metalProperties()));
    }

    private static DeferredBlock<TruckKingpinBlock> registerKingpin(String id) {
        return BLOCKS.register(id, () -> new TruckKingpinBlock(metalProperties()));
    }

    private static DeferredBlock<TruckGrilleBlock> registerGrille(String id) {
        return BLOCKS.register(id, () -> new TruckGrilleBlock(metalProperties()));
    }

    private static DeferredBlock<TruckGrilleFullBlock> registerGrilleBlock(String id) {
        return BLOCKS.register(id, () -> new TruckGrilleFullBlock(metalProperties()));
    }

    private static DeferredBlock<TruckBullBarBlock> registerBullBar(String id) {
        return BLOCKS.register(id, () -> new TruckBullBarBlock(metalProperties()));
    }

    public static BlockBehaviour.Properties metalProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops();
    }

    private static DeferredBlock<TruckFlatbedBlock> registerFlatbed(String id) {
        return BLOCKS.register(id, () -> new TruckFlatbedBlock(flatbedProperties()));
    }

    public static BlockBehaviour.Properties flatbedProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.0F, 3.0F)
            .sound(SoundType.WOOD);
    }

    // the flatbed with a steel plate on top, so it is metal like the frame
    private static DeferredBlock<TruckFlatbedBlock> registerSteelDeck(String id) {
        return BLOCKS.register(id, () -> new TruckFlatbedBlock(metalProperties()));
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            MovementBehaviour.REGISTRY.register(TRUCK_FRAME.get(), new TruckFrameMovement());
            MovementBehaviour.REGISTRY.register(INDUSTRIAL_TRUCK_FRAME.get(), new TruckFrameMovement());
        });
    }
}
