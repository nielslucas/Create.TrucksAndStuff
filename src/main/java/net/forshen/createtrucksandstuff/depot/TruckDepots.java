package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.AllDisplaySources;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import com.simibubi.create.content.trains.graph.EdgePointType;
import com.simibubi.create.content.trains.track.TrackTargetingBlockItem;
import java.util.List;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DoubleHighBlockItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The truck casing (puts truck axles on road track at a station) and the truck depot (a station for trucks). */
public final class TruckDepots {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
        DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, CreateTrucksAndStuff.MOD_ID);
    private static final DeferredRegister<ArmInteractionPointType> ARM_POINT_TYPES =
        DeferredRegister.create(CreateRegistries.ARM_INTERACTION_POINT_TYPE, CreateTrucksAndStuff.MOD_ID);

    // like Create's casings: breakable by hand, no tool needed
    public static final DeferredBlock<Block> TRUCK_CASING = BLOCKS.register("truck_casing", () -> new Block(casingProperties()));

    public static final DeferredItem<BlockItem> TRUCK_CASING_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_CASING);

    // the same casing in the dark steel the truck parts had before the light look
    public static final DeferredBlock<Block> INDUSTRIAL_TRUCK_CASING =
        BLOCKS.register("industrial_truck_casing", () -> new Block(casingProperties()));

    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_CASING_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_CASING);

    // stairs and slabs of both casings, with the plain casing texture: they do not join like the full block, but the
    // connected stairs and slabs do
    public static final DeferredBlock<StairBlock> TRUCK_CASING_STAIRS = registerStairs("truck_casing_stairs", TRUCK_CASING);
    public static final DeferredItem<BlockItem> TRUCK_CASING_STAIRS_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_CASING_STAIRS);
    // the same stairs with the casing border of Truck Casing: stairs in a row join it, see TruckCasingCTBehaviour
    public static final DeferredBlock<StairBlock> TRUCK_CASING_STAIRS_CONNECTED =
        registerStairs("truck_casing_stairs_connected", TRUCK_CASING);
    public static final DeferredItem<BlockItem> TRUCK_CASING_STAIRS_CONNECTED_ITEM =
        ITEMS.registerSimpleBlockItem(TRUCK_CASING_STAIRS_CONNECTED);
    public static final DeferredBlock<SlabBlock> TRUCK_CASING_SLAB = registerSlab("truck_casing_slab");
    public static final DeferredItem<BlockItem> TRUCK_CASING_SLAB_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_CASING_SLAB);
    // the same slab with the casing border of Truck Casing: slabs side by side join it, see TruckCasingCTBehaviour; the
    // wrench makes it a quarter
    public static final DeferredBlock<ConnectedTruckCasingSlabBlock> TRUCK_CASING_SLAB_CONNECTED =
        registerConnectedSlab("truck_casing_slab_connected");
    public static final DeferredItem<BlockItem> TRUCK_CASING_SLAB_CONNECTED_ITEM =
        ITEMS.registerSimpleBlockItem(TRUCK_CASING_SLAB_CONNECTED);
    public static final DeferredBlock<StairBlock> INDUSTRIAL_TRUCK_CASING_STAIRS =
        registerStairs("industrial_truck_casing_stairs", INDUSTRIAL_TRUCK_CASING);
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_CASING_STAIRS_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_CASING_STAIRS);
    public static final DeferredBlock<StairBlock> INDUSTRIAL_TRUCK_CASING_STAIRS_CONNECTED =
        registerStairs("industrial_truck_casing_stairs_connected", INDUSTRIAL_TRUCK_CASING);
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_CASING_STAIRS_CONNECTED_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_CASING_STAIRS_CONNECTED);
    public static final DeferredBlock<SlabBlock> INDUSTRIAL_TRUCK_CASING_SLAB = registerSlab("industrial_truck_casing_slab");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_CASING_SLAB_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_CASING_SLAB);
    public static final DeferredBlock<ConnectedTruckCasingSlabBlock> INDUSTRIAL_TRUCK_CASING_SLAB_CONNECTED =
        registerConnectedSlab("industrial_truck_casing_slab_connected");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_CASING_SLAB_CONNECTED_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_CASING_SLAB_CONNECTED);

    // the same steel as the truck casing, but thin: up to six panels in one block. Every kind of panel is its own
    // block, cut from a Truck Casing in the stonecutter; only the textures differ (see the models)
    public static final DeferredBlock<TruckBodyPanelBlock> TRUCK_BODY_PANEL = registerBodyPanel("truck_body_panel");
    public static final DeferredItem<BlockItem> TRUCK_BODY_PANEL_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_BODY_PANEL);
    // plain steel on both sides
    public static final DeferredBlock<TruckBodyPanelBlock> SMOOTH_TRUCK_BODY_PANEL =
        registerBodyPanel("smooth_truck_body_panel");
    public static final DeferredItem<BlockItem> SMOOTH_TRUCK_BODY_PANEL_ITEM =
        ITEMS.registerSimpleBlockItem(SMOOTH_TRUCK_BODY_PANEL);
    public static final DeferredBlock<TruckBodyPanelBlock> INDUSTRIAL_TRUCK_BODY_PANEL =
        registerBodyPanel("industrial_truck_body_panel");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_BODY_PANEL_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_BODY_PANEL);
    public static final DeferredBlock<TruckBodyPanelBlock> INDUSTRIAL_SMOOTH_TRUCK_BODY_PANEL =
        registerBodyPanel("industrial_smooth_truck_body_panel");
    public static final DeferredItem<BlockItem> INDUSTRIAL_SMOOTH_TRUCK_BODY_PANEL_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_SMOOTH_TRUCK_BODY_PANEL);

    // soft metal like Create's station
    public static final DeferredBlock<TruckDepotBlock> TRUCK_DEPOT = registerDepot("truck_depot");
    public static final DeferredBlock<TruckDepotBlock> INDUSTRIAL_TRUCK_DEPOT = registerDepot("industrial_truck_depot");

    // like Create's station item: click the track first, then place the block
    public static final DeferredItem<TrackTargetingBlockItem> TRUCK_DEPOT_ITEM = registerDepotItem("truck_depot", TRUCK_DEPOT);
    public static final DeferredItem<TrackTargetingBlockItem> INDUSTRIAL_TRUCK_DEPOT_ITEM =
        registerDepotItem("industrial_truck_depot", INDUSTRIAL_TRUCK_DEPOT);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TruckDepotBlockEntity>> TRUCK_DEPOT_ENTITY =
        BLOCK_ENTITY_TYPES.register("truck_depot",
            () -> BlockEntityType.Builder.of(TruckDepotBlockEntity::new, TRUCK_DEPOT.get(), INDUSTRIAL_TRUCK_DEPOT.get())
                .build(null));

    public static final DeferredHolder<ArmInteractionPointType, TruckDepotArmPointType> TRUCK_DEPOT_ARM_POINT =
        ARM_POINT_TYPES.register("truck_depot", TruckDepotArmPointType::new);

    private TruckDepots() {
    }

    // a pane of glass that stands on a block edge, for the windshield and windows of a cab
    public static final DeferredBlock<TruckGlassEdgePaneBlock> TRUCK_GLASS_EDGE_PANE = registerGlassEdgePane("truck_glass_edge_pane");
    public static final DeferredItem<BlockItem> TRUCK_GLASS_EDGE_PANE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_GLASS_EDGE_PANE);
    public static final DeferredBlock<TruckGlassEdgePaneBlock> INDUSTRIAL_TRUCK_GLASS_EDGE_PANE =
        registerGlassEdgePane("industrial_truck_glass_edge_pane");
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_GLASS_EDGE_PANE_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_GLASS_EDGE_PANE);

    // a pane of glass that stands in the middle of its block, facing the player, for a windshield
    public static final DeferredBlock<TruckGlassPaneBlock> TRUCK_GLASS_PANE =
        BLOCKS.register("truck_glass_pane", () -> new TruckGlassPaneBlock(glassProperties()));
    public static final DeferredItem<BlockItem> TRUCK_GLASS_PANE_ITEM = ITEMS.registerSimpleBlockItem(TRUCK_GLASS_PANE);
    public static final DeferredBlock<TruckGlassPaneBlock> INDUSTRIAL_TRUCK_GLASS_PANE =
        BLOCKS.register("industrial_truck_glass_pane", () -> new TruckGlassPaneBlock(glassProperties()));
    public static final DeferredItem<BlockItem> INDUSTRIAL_TRUCK_GLASS_PANE_ITEM =
        ITEMS.registerSimpleBlockItem(INDUSTRIAL_TRUCK_GLASS_PANE);
    // the same panes after a wrench click, joining their neighbours like a vanilla glass pane; no item of their own
    public static final DeferredBlock<TruckGlassPaneConnectedBlock> TRUCK_GLASS_PANE_CONNECTED =
        BLOCKS.register("truck_glass_pane_connected", () -> new TruckGlassPaneConnectedBlock(glassProperties()));
    public static final DeferredBlock<TruckGlassPaneConnectedBlock> INDUSTRIAL_TRUCK_GLASS_PANE_CONNECTED =
        BLOCKS.register("industrial_truck_glass_pane_connected", () -> new TruckGlassPaneConnectedBlock(glassProperties()));

    // a hinged door for the cab wall, as thin as a body panel
    public static final DeferredBlock<TruckCabDoorBlock> TRUCK_CAB_DOOR = registerCabDoor("truck_cab_door");
    public static final DeferredItem<DoubleHighBlockItem> TRUCK_CAB_DOOR_ITEM = registerCabDoorItem("truck_cab_door", TRUCK_CAB_DOOR);
    public static final DeferredBlock<TruckCabDoorBlock> INDUSTRIAL_TRUCK_CAB_DOOR = registerCabDoor("industrial_truck_cab_door");
    public static final DeferredItem<DoubleHighBlockItem> INDUSTRIAL_TRUCK_CAB_DOOR_ITEM =
        registerCabDoorItem("industrial_truck_cab_door", INDUSTRIAL_TRUCK_CAB_DOOR);

    // an Edge Pane after a wrench click: half its width, for a corner; no item of its own
    public static final DeferredBlock<TruckGlassHalfEdgePaneBlock> TRUCK_GLASS_HALF_EDGE_PANE =
        BLOCKS.register("truck_glass_half_edge_pane", () -> new TruckGlassHalfEdgePaneBlock(glassProperties()));
    public static final DeferredBlock<TruckGlassHalfEdgePaneBlock> INDUSTRIAL_TRUCK_GLASS_HALF_EDGE_PANE =
        BLOCKS.register("industrial_truck_glass_half_edge_pane", () -> new TruckGlassHalfEdgePaneBlock(glassProperties()));

    // the glass panes of the same kind (light or Industrial) as the given one: the wrench swaps between them, and only
    // panes of one kind join into one window
    static TruckGlassPaneBlock flatPane(Block sameKind) {
        return isIndustrial(sameKind) ? INDUSTRIAL_TRUCK_GLASS_PANE.get() : TRUCK_GLASS_PANE.get();
    }

    static TruckGlassPaneConnectedBlock connectedPane(Block sameKind) {
        return isIndustrial(sameKind) ? INDUSTRIAL_TRUCK_GLASS_PANE_CONNECTED.get() : TRUCK_GLASS_PANE_CONNECTED.get();
    }

    static TruckGlassEdgePaneBlock edgePane(Block sameKind) {
        return isIndustrial(sameKind) ? INDUSTRIAL_TRUCK_GLASS_EDGE_PANE.get() : TRUCK_GLASS_EDGE_PANE.get();
    }

    static TruckGlassHalfEdgePaneBlock halfEdgePane(Block sameKind) {
        return isIndustrial(sameKind) ? INDUSTRIAL_TRUCK_GLASS_HALF_EDGE_PANE.get() : TRUCK_GLASS_HALF_EDGE_PANE.get();
    }

    private static boolean isIndustrial(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).getPath().startsWith("industrial_");
    }

    private static DeferredBlock<TruckGlassEdgePaneBlock> registerGlassEdgePane(String id) {
        return BLOCKS.register(id, () -> new TruckGlassEdgePaneBlock(glassProperties()));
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

    private static DeferredBlock<TruckCabDoorBlock> registerCabDoor(String id) {
        return BLOCKS.register(id, () -> new TruckCabDoorBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)
            .noOcclusion()
            .pushReaction(PushReaction.DESTROY)));
    }

    private static DeferredItem<DoubleHighBlockItem> registerCabDoorItem(String id, DeferredBlock<TruckCabDoorBlock> door) {
        return ITEMS.register(id, () -> new DoubleHighBlockItem(door.get(), new Item.Properties()));
    }

    private static DeferredBlock<TruckDepotBlock> registerDepot(String id) {
        return BLOCKS.register(id, () -> new TruckDepotBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.PODZOL)
            .strength(5.0F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)
            .requiresCorrectToolForDrops()));
    }

    private static DeferredItem<TrackTargetingBlockItem> registerDepotItem(String id, DeferredBlock<TruckDepotBlock> depot) {
        return ITEMS.register(id,
            () -> new TrackTargetingBlockItem(depot.get(), new Item.Properties(), EdgePointType.STATION));
    }

    private static DeferredBlock<StairBlock> registerStairs(String id, DeferredBlock<Block> casing) {
        return BLOCKS.register(id, () -> new StairBlock(casing.get().defaultBlockState(), casingProperties()));
    }

    private static DeferredBlock<SlabBlock> registerSlab(String id) {
        return BLOCKS.register(id, () -> new SlabBlock(casingProperties()));
    }

    private static DeferredBlock<ConnectedTruckCasingSlabBlock> registerConnectedSlab(String id) {
        return BLOCKS.register(id, () -> new ConnectedTruckCasingSlabBlock(casingProperties()));
    }

    private static BlockBehaviour.Properties casingProperties() {
        return BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK);
    }

    private static DeferredBlock<TruckBodyPanelBlock> registerBodyPanel(String id) {
        return BLOCKS.register(id, () -> new TruckBodyPanelBlock(BlockBehaviour.Properties.of()
            .mapColor(MapColor.STONE)
            .strength(1.5F, 6.0F)
            .sound(SoundType.NETHERITE_BLOCK)
            .noOcclusion()));
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITY_TYPES.register(modEventBus);
        ARM_POINT_TYPES.register(modEventBus);
        modEventBus.addListener(TruckDepotBlockEntity::registerCapabilities);
        modEventBus.addListener(TruckDepots::onCommonSetup);
    }

    // Create attaches its Display Link sources to its own station block only, and its door handling on a moving
    // contraption to the wooden_doors tag only (which our steel door stays out of)
    private static void onCommonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            for (DeferredBlock<TruckDepotBlock> depot : List.of(TRUCK_DEPOT, INDUSTRIAL_TRUCK_DEPOT)) {
                DisplaySource.BY_BLOCK.add(depot.get(), AllDisplaySources.STATION_SUMMARY.get());
                DisplaySource.BY_BLOCK.add(depot.get(), AllDisplaySources.TRAIN_STATUS.get());
            }

            for (DeferredBlock<TruckCabDoorBlock> door : List.of(TRUCK_CAB_DOOR, INDUSTRIAL_TRUCK_CAB_DOOR)) {
                MovingInteractionBehaviour.REGISTRY.register(door.get(), new TruckCabDoorMovingInteraction());
            }
        });
    }
}
