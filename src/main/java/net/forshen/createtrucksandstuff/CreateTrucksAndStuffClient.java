package net.forshen.createtrucksandstuff;

import com.simibubi.create.CreateClient;
import com.simibubi.create.content.trains.bogey.BogeyBlockEntityRenderer;
import com.simibubi.create.content.trains.bogey.BogeyBlockEntityVisual;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackModel;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import java.util.List;
import net.createmod.catnip.lang.FontHelper;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyPartials;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletEdgeIndicator;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletPartials;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletRenderer;
import net.forshen.createtrucksandstuff.depot.TruckCasingCTBehaviour;
import net.forshen.createtrucksandstuff.depot.TruckDepotPartials;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.depot.TruckDepotRenderer;
import net.forshen.createtrucksandstuff.frame.TruckFramePartials;
import net.forshen.createtrucksandstuff.frame.TruckFrameRenderer;
import net.forshen.createtrucksandstuff.exhaust.TruckExhausts;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheelPartials;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheels;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CreateTrucksAndStuff.MOD_ID, dist = Dist.CLIENT)
public final class CreateTrucksAndStuffClient {
    // tint index 0 is grass: the grass of Grass Layers and of the earth wedge under a steep road slope
    private static final int GRASS_TINT = 0;
    // truck casings next to each other join into one steel panel, like Create's Train Casing; the sheet is made by
    // art/TruckCasingConnected.java
    private static final CTSpriteShiftEntry TRUCK_CASING_CONNECTED = CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL,
        modResource("block/truck_casing"), modResource("block/truck_casing_connected"));
    // the Industrial casings join each other the same way, and not the light ones
    private static final CTSpriteShiftEntry INDUSTRIAL_TRUCK_CASING_CONNECTED = CTSpriteShifter.getCT(
        AllCTTypes.OMNIDIRECTIONAL, modResource("block/industrial_truck_casing"),
        modResource("block/industrial_truck_casing_connected"));

    public CreateTrucksAndStuffClient(IEventBus modEventBus) {
        // Create's own track wraps its model the same way: it tilts the slope ends of curved slopes
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(modResource("dirt_wheel_ruts"), TrackModel::new);

        // the Truck Grille Block has Truck Casing on every side but its front, and joins the casing there; a Truck Body
        // Panel joins on its outward face; connected stairs and slabs join the ones beside them, and the casing on their
        // full faces
        TruckCasingCTBehaviour lightCasings = new TruckCasingCTBehaviour(TRUCK_CASING_CONNECTED,
            TruckDepots.TRUCK_CASING::get, TruckDepots.TRUCK_BODY_PANEL::get, TruckFrames.TRUCK_GRILLE_BLOCK::get,
            TruckDepots.TRUCK_CASING_STAIRS_CONNECTED::get, TruckDepots.TRUCK_CASING_SLAB_CONNECTED::get);
        TruckCasingCTBehaviour industrialCasings = new TruckCasingCTBehaviour(INDUSTRIAL_TRUCK_CASING_CONNECTED,
            TruckDepots.INDUSTRIAL_TRUCK_CASING::get, TruckDepots.INDUSTRIAL_TRUCK_BODY_PANEL::get, TruckFrames.INDUSTRIAL_TRUCK_GRILLE_BLOCK::get,
            TruckDepots.INDUSTRIAL_TRUCK_CASING_STAIRS_CONNECTED::get, TruckDepots.INDUSTRIAL_TRUCK_CASING_SLAB_CONNECTED::get);

        for (String casingBlock : List.of("truck_casing", "truck_grille_block", "truck_body_panel",
            "truck_casing_stairs_connected", "truck_casing_slab_connected")) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(modResource(casingBlock), model -> new CTModel(model, lightCasings));
        }

        for (String casingBlock : List.of("industrial_truck_casing", "industrial_truck_grille_block",
            "industrial_truck_body_panel", "industrial_truck_casing_stairs_connected",
            "industrial_truck_casing_slab_connected")) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(modResource(casingBlock), model -> new CTModel(model, industrialCasings));
        }

        TruckBogeyPartials.init();
        TruckFramePartials.init();
        TruckDepotPartials.init();
        TruckSteeringWheelPartials.init();
        CargoPalletPartials.init();
        modEventBus.addListener(CreateTrucksAndStuffClient::onClientSetup);
        modEventBus.addListener(CreateTrucksAndStuffClient::onRegisterRenderers);
        modEventBus.addListener(CreateTrucksAndStuffClient::onRegisterClientExtensions);
        modEventBus.addListener(CreateTrucksAndStuffClient::onRegisterBlockColors);
        modEventBus.addListener(CreateTrucksAndStuffClient::onRegisterItemColors);
        NeoForge.EVENT_BUS.addListener(CargoPalletEdgeIndicator::tick);
    }

    // Flywheel draws the truck bogey when it can; Create registers its own bogey the same way
    private static void onClientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(TruckBogeys.TRUCK_BOGEY_ENTITY.get())
            .factory(BogeyBlockEntityVisual::new)
            .skipVanillaRender(blockEntity -> true)
            .apply());
        event.enqueueWork(CreateTrucksAndStuffClient::registerTooltips);
    }

    // Create's "Hold [Shift] for Summary" tooltip, filled from the <item>.tooltip.* lang keys
    private static void registerTooltips() {
        for (Item item : List.of(TruckFrames.TRUCK_FRAME_ITEM.get(), TruckFrames.TRUCK_FENDER_ITEM.get(), TruckFrames.TRUCK_FENDER_HALF_BLOCK_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_FENDER_HALF_BLOCK_ITEM.get(), TruckFrames.TRUCK_FENDER_FULL_BLOCK_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_FENDER_FULL_BLOCK_ITEM.get(), TruckFrames.TRUCK_FUEL_TANK_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_FUEL_TANK_ITEM.get(),
            TruckFrames.TRUCK_SADDLE_ITEM.get(), TruckFrames.INDUSTRIAL_TRUCK_SADDLE_ITEM.get(),
            TruckFrames.TRUCK_KINGPIN_ITEM.get(), TruckFrames.INDUSTRIAL_TRUCK_KINGPIN_ITEM.get(),
            TruckFrames.TRUCK_FLATBED_ITEM.get(), TruckFrames.TRUCK_STEEL_DECK_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_ITEM.get(), TruckFrames.TRUCK_STEEL_DECK_CORNER_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_CORNER_ITEM.get(), TruckFrames.TRUCK_STEEL_DECK_STEP_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_STEP_ITEM.get(), TruckFrames.TRUCK_STEEL_DECK_RAISED_STEP_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_RAISED_STEP_ITEM.get(), TruckDepots.TRUCK_CASING_ITEM.get(), TruckDepots.INDUSTRIAL_TRUCK_CASING_ITEM.get(),
            TruckDepots.TRUCK_CASING_STAIRS_CONNECTED_ITEM.get(), TruckDepots.INDUSTRIAL_TRUCK_CASING_STAIRS_CONNECTED_ITEM.get(),
            TruckDepots.TRUCK_CASING_SLAB_CONNECTED_ITEM.get(), TruckDepots.INDUSTRIAL_TRUCK_CASING_SLAB_CONNECTED_ITEM.get(),
            TruckDepots.TRUCK_BODY_PANEL_ITEM.get(), TruckDepots.SMOOTH_TRUCK_BODY_PANEL_ITEM.get(),
            TruckDepots.TRUCK_GLASS_EDGE_PANE_ITEM.get(), TruckDepots.TRUCK_GLASS_PANE_ITEM.get(),
            TruckDepots.INDUSTRIAL_TRUCK_BODY_PANEL_ITEM.get(),
            TruckDepots.INDUSTRIAL_SMOOTH_TRUCK_BODY_PANEL_ITEM.get(), TruckDepots.INDUSTRIAL_TRUCK_GLASS_EDGE_PANE_ITEM.get(),
            TruckDepots.INDUSTRIAL_TRUCK_GLASS_PANE_ITEM.get(),
            TruckDepots.TRUCK_CAB_DOOR_ITEM.get(), TruckDepots.INDUSTRIAL_TRUCK_CAB_DOOR_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_FRAME_ITEM.get(), TruckFrames.INDUSTRIAL_TRUCK_FENDER_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_FLATBED_ITEM.get(), TruckFrames.INDUSTRIAL_TRUCK_GRILLE_ITEM.get(),
            TruckFrames.INDUSTRIAL_TRUCK_GRILLE_BLOCK_ITEM.get(), TruckFrames.INDUSTRIAL_TRUCK_BULL_BAR_ITEM.get(),
            TruckExhausts.INDUSTRIAL_TRUCK_EXHAUST_PIPE_ITEM.get(), TruckDepots.INDUSTRIAL_TRUCK_DEPOT_ITEM.get(),
            TruckSteeringWheels.INDUSTRIAL_TRUCK_STEERING_WHEEL_ITEM.get(),
            TruckDepots.TRUCK_DEPOT_ITEM.get(),
            TruckSteeringWheels.TRUCK_STEERING_WHEEL_ITEM.get(), TruckExhausts.TRUCK_EXHAUST_PIPE_ITEM.get(),
            TruckFrames.TRUCK_GRILLE_ITEM.get(), TruckFrames.TRUCK_GRILLE_BLOCK_ITEM.get(),
            TruckFrames.TRUCK_BULL_BAR_ITEM.get(), CargoPallets.CARGO_PALLET_ITEM.get())) {
            TooltipModifier.REGISTRY.register(item, new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
        }
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TruckBogeys.TRUCK_BOGEY_ENTITY.get(), BogeyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(TruckFrames.TRUCK_FRAME_ENTITY.get(), TruckFrameRenderer::new);
        event.registerBlockEntityRenderer(TruckDepots.TRUCK_DEPOT_ENTITY.get(), TruckDepotRenderer::new);
        event.registerBlockEntityRenderer(CargoPallets.CARGO_PALLET_ENTITY.get(), CargoPalletRenderer::new);
    }

    private static ResourceLocation modResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, path);
    }

    private static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        event.registerBlock(new TrackBlock.RenderProperties(), RoadTracks.DIRT_WHEEL_RUTS_BLOCK.get());
    }

    private static void onRegisterBlockColors(RegisterColorHandlersEvent.Block event) {
        event.register((state, level, position, tintIndex) -> {
            if (tintIndex != GRASS_TINT) {
                return -1;
            }

            if (level == null || position == null) {
                return GrassColor.getDefaultColor();
            }

            return BiomeColors.getAverageGrassColor(level, position);
        }, RoadTracks.DIRT_WHEEL_RUTS_BLOCK.get(), RoadGround.GRASS_LAYERS.get());
    }

    private static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == GRASS_TINT ? GrassColor.getDefaultColor() : -1,
            RoadGround.GRASS_LAYERS_ITEM.get());
    }
}
