package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.track.TrackTargetingBlockItem;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.part.TruckPartRegister;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The truck casing (puts truck axles on road track at a station) and the truck depot (a station for trucks). */
public final class TruckDepots {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<ArmInteractionPointType> ARM_POINT_TYPES =
        DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CreateTrucksAndStuff.MOD_ID);
    /** What a cab or trailer body is built of. */
    public static final TruckPartRegister BODY_PARTS = new TruckPartRegister();
    /** The depot, apart from the body parts: the creative tab shows it further on. */
    public static final TruckPartRegister DEPOT_PARTS = new TruckPartRegister();

    // like Create's casings: breakable by hand, no tool needed
    public static final TruckPart<Block> TRUCK_CASING =
        BODY_PARTS.register("truck_casing", () -> new Block(casingProperties()));

    // stairs and slabs of both casings, with the plain casing texture: they do not join like the full block, but the
    // connected stairs and slabs do
    public static final TruckPart<StairBlock> TRUCK_CASING_STAIRS =
        BODY_PARTS.register("truck_casing_stairs", TruckDepots::casingStairs);
    // the same stairs with the casing border of Truck Casing: stairs in a row join it, see TruckCasingCTBehaviour
    public static final TruckPart<StairBlock> TRUCK_CASING_STAIRS_CONNECTED =
        BODY_PARTS.register("truck_casing_stairs_connected", TruckDepots::casingStairs);
    public static final TruckPart<SlabBlock> TRUCK_CASING_SLAB =
        BODY_PARTS.register("truck_casing_slab", () -> new SlabBlock(casingProperties()));
    // the same slab with the casing border of Truck Casing: slabs side by side join it, see TruckCasingCTBehaviour; the
    // wrench makes it a quarter
    public static final TruckPart<ConnectedTruckCasingSlabBlock> TRUCK_CASING_SLAB_CONNECTED =
        BODY_PARTS.register("truck_casing_slab_connected", () -> new ConnectedTruckCasingSlabBlock(casingProperties()));

    // the same steel as the truck casing, but thin: up to six panels in one block. Every kind of panel is its own
    // block, cut from a Truck Casing in the stonecutter; only the textures differ (see the models)
    public static final TruckPart<TruckBodyPanelBlock> TRUCK_BODY_PANEL =
        BODY_PARTS.register("truck_body_panel", () -> new TruckBodyPanelBlock(casingProperties().noOcclusion()));
    // plain steel on both sides
    public static final TruckPart<TruckBodyPanelBlock> SMOOTH_TRUCK_BODY_PANEL =
        BODY_PARTS.register("smooth_truck_body_panel", () -> new TruckBodyPanelBlock(casingProperties().noOcclusion()));

    // a pane of glass that stands in the middle of its block, facing the player, for a windshield
    public static final TruckPart<TruckGlassPaneBlock> TRUCK_GLASS_PANE =
        BODY_PARTS.register("truck_glass_pane", () -> new TruckGlassPaneBlock(glassProperties()));
    // the same panes after a wrench click, joining their neighbours like a vanilla glass pane; no item of their own
    public static final DeferredBlock<TruckGlassPaneConnectedBlock> TRUCK_GLASS_PANE_CONNECTED =
        BLOCKS.register("truck_glass_pane_connected", () -> new TruckGlassPaneConnectedBlock(glassProperties()));
    public static final DeferredBlock<TruckGlassPaneConnectedBlock> INDUSTRIAL_TRUCK_GLASS_PANE_CONNECTED =
        BLOCKS.register("industrial_truck_glass_pane_connected", () -> new TruckGlassPaneConnectedBlock(glassProperties()));

    // a pane of glass that stands on a block edge, for the windshield and windows of a cab
    public static final TruckPart<TruckGlassEdgePaneBlock> TRUCK_GLASS_EDGE_PANE =
        BODY_PARTS.register("truck_glass_edge_pane", () -> new TruckGlassEdgePaneBlock(glassProperties()));
    // an Edge Pane after a wrench click: half its width, for a corner; no item of its own
    public static final DeferredBlock<TruckGlassHalfEdgePaneBlock> TRUCK_GLASS_HALF_EDGE_PANE =
        BLOCKS.register("truck_glass_half_edge_pane", () -> new TruckGlassHalfEdgePaneBlock(glassProperties()));
    public static final DeferredBlock<TruckGlassHalfEdgePaneBlock> INDUSTRIAL_TRUCK_GLASS_HALF_EDGE_PANE =
        BLOCKS.register("industrial_truck_glass_half_edge_pane", () -> new TruckGlassHalfEdgePaneBlock(glassProperties()));

    // a hinged door for the cab wall, as thin as a body panel
    public static final TruckPart<TruckCabDoorBlock> TRUCK_CAB_DOOR = BODY_PARTS.register("truck_cab_door",
        () -> new TruckCabDoorBlock(casingProperties().noOcclusion().pushReaction(PushReaction.DESTROY)),
        door -> new DoubleHighBlockItem(door, new Item.Properties()));

    // soft metal like Create's station; its item works like Create's station item: click the track first, then place
    // the block
    public static final TruckPart<TruckDepotBlock> TRUCK_DEPOT = DEPOT_PARTS.register("truck_depot",
        () -> new TruckDepotBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PODZOL)
            .strength(5.0F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)
            .requiresCorrectToolForDrops()),
        depot -> new TrackTargetingBlockItem(depot, new Item.Properties(), EdgePointType.STATION));

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TruckDepotBlockEntity>> TRUCK_DEPOT_ENTITY =
        BLOCK_ENTITY_TYPES.register("truck_depot", () -> BlockEntityType.Builder.of(TruckDepotBlockEntity::new,
            TRUCK_DEPOT.light().get(), TRUCK_DEPOT.industrial().get()).build(null));

    public static final DeferredHolder<ArmInteractionPointType, TruckDepotArmPointType> TRUCK_DEPOT_ARM_POINT =
        ARM_POINT_TYPES.register("truck_depot", TruckDepotArmPointType::new);

    private TruckDepots() {
    }

    // the glass panes of the same kind (light or Industrial) as the given one: the wrench swaps between them, and only
    // panes of one kind join into one window
    static TruckGlassPaneBlock flatPane(Block sameKind) {
        return isIndustrial(sameKind) ? TRUCK_GLASS_PANE.industrial().get() : TRUCK_GLASS_PANE.light().get();
    }

    static TruckGlassPaneConnectedBlock connectedPane(Block sameKind) {
        return isIndustrial(sameKind) ? INDUSTRIAL_TRUCK_GLASS_PANE_CONNECTED.get() : TRUCK_GLASS_PANE_CONNECTED.get();
    }

    static TruckGlassEdgePaneBlock edgePane(Block sameKind) {
        return isIndustrial(sameKind) ? TRUCK_GLASS_EDGE_PANE.industrial().get() : TRUCK_GLASS_EDGE_PANE.light().get();
    }

    static TruckGlassHalfEdgePaneBlock halfEdgePane(Block sameKind) {
        return isIndustrial(sameKind) ? INDUSTRIAL_TRUCK_GLASS_HALF_EDGE_PANE.get() : TRUCK_GLASS_HALF_EDGE_PANE.get();
    }

    private static boolean isIndustrial(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath().startsWith("industrial_");
    }

    private static BlockBehaviour.Properties glassProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.NONE)
            .strength(0.3F)
            .sound(SoundType.GLASS)
            .noOcclusion()
            .isViewBlocking((state, level, position) -> false)
            .isSuffocating((state, level, position) -> false);
    }

    // stairs take only their blast resistance from the block they are made of, and both casings have the same
    private static StairBlock casingStairs() {
        return new StairBlock(TRUCK_CASING.light().get().defaultBlockState(), casingProperties());
    }

    private static BlockBehaviour.Properties casingProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK);
    }

    public static void register(IEventBus modEventBus) {
        BODY_PARTS.register(modEventBus);
        DEPOT_PARTS.register(modEventBus);
        BLOCKS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        ARM_POINT_TYPES.register(modEventBus);
        modEventBus.addListener(TruckDepotBlockEntity::registerCapabilities);
        modEventBus.addListener(TruckDepots::onCommonSetup);
    }

    // Create attaches its Display Link sources to its own station block only, and its door handling on a moving
    // contraption to the wooden_doors tag only (which our steel door stays out of)
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredBlock<TruckDepotBlock> depot : TRUCK_DEPOT.blocks()) {
                DisplaySource.BY_BLOCK.add(depot.get(), AllDisplaySources.STATION_SUMMARY.get());
                DisplaySource.BY_BLOCK.add(depot.get(), AllDisplaySources.TRAIN_STATUS.get());
            }

            for (DeferredBlock<TruckCabDoorBlock> door : TRUCK_CAB_DOOR.blocks()) {
                MovingInteractionBehaviour.REGISTRY.register(door.get(), new TruckCabDoorMovingInteraction());
            }
        });
    }
}
