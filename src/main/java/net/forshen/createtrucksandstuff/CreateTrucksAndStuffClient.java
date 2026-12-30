package net.forshen.createtrucksandstuff;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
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
import net.createmod.ponder.foundation.PonderIndex;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyPartials;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyBlockEntityRenderer;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletEdgeIndicator;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletPartials;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletRenderer;
import net.forshen.createtrucksandstuff.depot.TruckCasingCTBehaviour;
import net.forshen.createtrucksandstuff.depot.TruckDepotPartials;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.depot.TruckDepotRenderer;
import net.forshen.createtrucksandstuff.fitting.FittingTables;
import net.forshen.createtrucksandstuff.fitting.client.FittingTableScreen;
import net.forshen.createtrucksandstuff.frame.TruckFramePartials;
import net.forshen.createtrucksandstuff.frame.TruckFrameRenderer;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ponder.TrucksAndStuffPonders;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheelPartials;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.machine.client.MachineTableRenderer;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.waterjet.client.WaterjetPartials;
import net.forshen.createtrucksandstuff.waterjet.client.WaterjetRenderer;
import net.forshen.createtrucksandstuff.welder.Welders;
import net.forshen.createtrucksandstuff.welder.client.WelderPartials;
import net.forshen.createtrucksandstuff.welder.client.WelderRenderer;
import net.minecraft.client.renderer.BiomeColors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.GrassColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = CreateTrucksAndStuff.MOD_ID, dist = Dist.CLIENT)
public final class CreateTrucksAndStuffClient {
    // tint index 0 is grass: the grass of the Grass Slab and of the earth wedge under a steep road slope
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
        // Panel joins on its outward face; connected stairs, slabs and beams join the ones beside them, and the casing on their
        // full faces
        TruckCasingCTBehaviour lightCasings = new TruckCasingCTBehaviour(TRUCK_CASING_CONNECTED,
            TruckDepots.TRUCK_CASING.light(), TruckDepots.TRUCK_BODY_PANEL.light(), TruckFrames.TRUCK_GRILLE_BLOCK.light(),
            TruckDepots.TRUCK_CASING_STAIRS_CONNECTED.light(), TruckDepots.TRUCK_CASING_SLAB_CONNECTED.light(),
            TruckDepots.TRUCK_CASING_BEAM_CONNECTED.light());
        TruckCasingCTBehaviour industrialCasings = new TruckCasingCTBehaviour(INDUSTRIAL_TRUCK_CASING_CONNECTED,
            TruckDepots.TRUCK_CASING.industrial(), TruckDepots.TRUCK_BODY_PANEL.industrial(), TruckFrames.TRUCK_GRILLE_BLOCK.industrial(),
            TruckDepots.TRUCK_CASING_STAIRS_CONNECTED.industrial(), TruckDepots.TRUCK_CASING_SLAB_CONNECTED.industrial(),
            TruckDepots.TRUCK_CASING_BEAM_CONNECTED.industrial());

        for (String casingBlock : List.of("truck_casing", "truck_grille_block", "truck_body_panel",
            "truck_casing_stairs_connected", "truck_casing_slab_connected", "truck_casing_beam_connected")) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(modResource(casingBlock), model -> new CTModel(model, lightCasings));
        }

        for (String casingBlock : List.of("industrial_truck_casing", "industrial_truck_grille_block",
            "industrial_truck_body_panel", "industrial_truck_casing_stairs_connected",
            "industrial_truck_casing_slab_connected", "industrial_truck_casing_beam_connected")) {
            CreateClient.MODEL_SWAPPER.getCustomBlockModels()
                .register(modResource(casingBlock), model -> new CTModel(model, industrialCasings));
        }

        TruckBogeyPartials.init();
        TruckFramePartials.init();
        TruckDepotPartials.init();
        TruckSteeringWheelPartials.init();
        CargoPalletPartials.init();
        WaterjetPartials.init();
        WelderPartials.init();
        modEventBus.addListener(CreateTrucksAndStuffClient::onClientSetup);
        modEventBus.addListener(CreateTrucksAndStuffClient::onRegisterRenderers);
        modEventBus.addListener(CreateTrucksAndStuffClient::onRegisterMenuScreens);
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
        // Flywheel draws only the cogwheel; the renderer always draws the head, the water and the jet
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(Waterjets.WATERJET_ENTITY.get())
            .factory(SingleAxisRotatingVisual.of(AllPartialModels.SHAFTLESS_COGWHEEL))
            .skipVanillaRender(blockEntity -> false)
            .apply());
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(Welders.WELDER_ENTITY.get())
            .factory(SingleAxisRotatingVisual.of(AllPartialModels.SHAFTLESS_COGWHEEL))
            .skipVanillaRender(blockEntity -> false)
            .apply());
        event.enqueueWork(CreateTrucksAndStuffClient::registerTooltips);
        event.enqueueWork(() -> PonderIndex.addPlugin(new TrucksAndStuffPonders()));
    }

    // Create's "Hold [Shift] for Summary" tooltip, filled from the <item>.tooltip.* lang keys; an item without them gets
    // no tooltip
    private static void registerTooltips() {
        BuiltInRegistries.ITEM.stream()
            .filter(item -> BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(CreateTrucksAndStuff.MOD_ID))
            .forEach(item -> TooltipModifier.REGISTRY.register(item,
                new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE)));
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(TruckBogeys.TRUCK_BOGEY_ENTITY.get(), TruckBogeyBlockEntityRenderer::new);
        event.registerBlockEntityRenderer(TruckFrames.TRUCK_FRAME_ENTITY.get(), TruckFrameRenderer::new);
        event.registerBlockEntityRenderer(TruckDepots.TRUCK_DEPOT_ENTITY.get(), TruckDepotRenderer::new);
        event.registerBlockEntityRenderer(CargoPallets.CARGO_PALLET_ENTITY.get(), CargoPalletRenderer::new);
        event.registerBlockEntityRenderer(Waterjets.WATERJET_ENTITY.get(), WaterjetRenderer::new);
        event.registerBlockEntityRenderer(Welders.WELDER_ENTITY.get(), WelderRenderer::new);
        event.registerBlockEntityRenderer(Welders.WELDING_TABLE_ENTITY.get(), MachineTableRenderer::new);
        event.registerBlockEntityRenderer(Waterjets.CUTTING_TABLE_ENTITY.get(), MachineTableRenderer::new);
    }

    private static ResourceLocation modResource(String path) {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, path);
    }

    private static void onRegisterMenuScreens(RegisterMenuScreensEvent event) {
        event.register(FittingTables.MENU.get(), FittingTableScreen::new);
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
        }, RoadTracks.DIRT_WHEEL_RUTS_BLOCK.get(), RoadGround.GRASS_SLAB.get());
    }

    private static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == GRASS_TINT ? GrassColor.getDefaultColor() : -1,
            RoadGround.GRASS_SLAB_ITEM.get());
    }
}
