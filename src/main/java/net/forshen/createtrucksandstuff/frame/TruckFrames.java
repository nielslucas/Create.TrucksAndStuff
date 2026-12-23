package net.forshen.createtrucksandstuff.frame;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.part.PartPlacementHelper;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.part.TruckPartRegister;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Truck chassis blocks to build a truck on between its bogeys, fenders over its tyres, a flatbed floor, and a grille
 * with a bull bar on its front.
 */
public final class TruckFrames {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    public static final TruckPartRegister PARTS = new TruckPartRegister();

    public static final TruckPart<TruckFrameBlock> TRUCK_FRAME = PARTS.register("truck_frame",
        () -> new TruckFrameBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .requiresCorrectToolForDrops()));

    public static final TruckPart<TruckFenderBlock> TRUCK_FENDER =
        PARTS.register("truck_fender", () -> new TruckFenderBlock(fenderProperties(), true));
    public static final TruckPart<TruckFenderBlock> TRUCK_FENDER_HALF_BLOCK =
        PARTS.register("truck_fender_half_block", () -> new TruckFenderBlock(fenderProperties(), false));
    public static final TruckPart<TruckFenderBlock> TRUCK_FENDER_FULL_BLOCK =
        PARTS.register("truck_fender_full_block", () -> new TruckFenderBlock(fenderProperties(), false));

    public static final TruckPart<TruckFuelTankBlock> TRUCK_FUEL_TANK =
        PARTS.register("truck_fuel_tank", () -> new TruckFuelTankBlock(metalProperties()));

    public static final TruckPart<TruckSaddleBlock> TRUCK_SADDLE =
        PARTS.register("truck_saddle", () -> new TruckSaddleBlock(metalProperties()));
    public static final TruckPart<TruckKingpinBlock> TRUCK_KINGPIN =
        PARTS.register("truck_kingpin", () -> new TruckKingpinBlock(metalProperties()));

    public static final TruckPart<TruckGrilleBlock> TRUCK_GRILLE =
        PARTS.register("truck_grille", () -> new TruckGrilleBlock(metalProperties()));
    public static final TruckPart<TruckGrilleFullBlock> TRUCK_GRILLE_BLOCK =
        PARTS.register("truck_grille_block", () -> new TruckGrilleFullBlock(metalProperties()));
    public static final TruckPart<TruckBullBarBlock> TRUCK_BULL_BAR =
        PARTS.register("truck_bull_bar", () -> new TruckBullBarBlock(metalProperties()));

    public static final TruckPart<TruckFlatbedBlock> TRUCK_FLATBED =
        PARTS.register("truck_flatbed", () -> new TruckFlatbedBlock(flatbedProperties()));
    // the flatbed with a steel plate on top, so it is metal like the frame
    public static final TruckPart<TruckFlatbedBlock> TRUCK_STEEL_DECK =
        PARTS.register("truck_steel_deck", () -> new TruckFlatbedBlock(metalProperties()));
    public static final TruckPart<TruckSteelDeckCornerBlock> TRUCK_STEEL_DECK_CORNER =
        PARTS.register("truck_steel_deck_corner", () -> new TruckSteelDeckCornerBlock(metalProperties()));
    public static final TruckPart<TruckSteelDeckStepBlock> TRUCK_STEEL_DECK_STEP =
        PARTS.register("truck_steel_deck_step", () -> new TruckSteelDeckStepBlock(metalProperties()));
    public static final TruckPart<TruckSteelDeckRaisedStepBlock> TRUCK_STEEL_DECK_RAISED_STEP =
        PARTS.register("truck_steel_deck_raised_step", () -> new TruckSteelDeckRaisedStepBlock(metalProperties()));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TruckFrameBlockEntity>> TRUCK_FRAME_ENTITY =
        BLOCK_ENTITY_TYPES.register("truck_frame", () -> BlockEntityType.Builder.of(TruckFrameBlockEntity::new,
            TRUCK_FRAME.light().get(), TRUCK_FRAME.industrial().get()).build(null));

    private TruckFrames() {
    }

    public static void register(IEventBus modEventBus) {
        PARTS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        modEventBus.addListener(TruckFrames::onCommonSetup);
    }

    private static BlockBehaviour.Properties fenderProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops();
    }

    public static BlockBehaviour.Properties metalProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.METAL)
            .strength(2.0F, 6.0F)
            .sound(SoundType.METAL)
            .noOcclusion()
            .requiresCorrectToolForDrops();
    }

    public static BlockBehaviour.Properties flatbedProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.WOOD)
            .strength(2.0F, 3.0F)
            .sound(SoundType.WOOD);
    }

    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredBlock<TruckFrameBlock> frame : TRUCK_FRAME.blocks()) {
                MovementBehaviour.REGISTRY.register(frame.get(), new TruckFrameMovement());
            }

            PartPlacementHelper.register(TRUCK_FRAME);
            PartPlacementHelper.register(TRUCK_FENDER);
            PartPlacementHelper.register(TRUCK_FENDER_HALF_BLOCK);
            PartPlacementHelper.register(TRUCK_FENDER_FULL_BLOCK);
            PartPlacementHelper.register(TRUCK_FUEL_TANK);
            PartPlacementHelper.register(TRUCK_FLATBED);
            PartPlacementHelper.register(TRUCK_STEEL_DECK);
        });
    }
}
