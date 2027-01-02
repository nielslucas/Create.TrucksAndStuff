package net.forshen.createtrucksandstuff;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.CreateClient;
import com.simibubi.create.content.decoration.encasing.EncasedCTBehaviour;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassPipeVisual;
import com.simibubi.create.content.fluids.pipes.TransparentStraightPipeRenderer;
import com.simibubi.create.content.kinetics.base.SingleAxisRotatingVisual;
import com.simibubi.create.content.trains.bogey.BogeyBlockEntityVisual;
import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTModel;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.ConnectedTextureBehaviour;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import dev.engine_room.flywheel.lib.visualization.SimpleBlockEntityVisualizer;
import java.util.List;
import net.createmod.catnip.lang.FontHelper;
import net.createmod.ponder.foundation.PonderIndex;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyBlockEntityRenderer;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyPartials;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletEdgeIndicator;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletPartials;
import net.forshen.createtrucksandstuff.cargo.client.CargoPalletRenderer;
import net.forshen.createtrucksandstuff.depot.SteelBlockCTBehaviour;
import net.forshen.createtrucksandstuff.depot.TruckDepotPartials;
import net.forshen.createtrucksandstuff.depot.TruckDepotRenderer;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.fitting.FittingTables;
import net.forshen.createtrucksandstuff.fitting.client.FittingTableScreen;
import net.forshen.createtrucksandstuff.fixedaxle.NetworkSizesSync;
import net.forshen.createtrucksandstuff.frame.TruckFramePartials;
import net.forshen.createtrucksandstuff.frame.TruckFrameRenderer;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.client.MudModel;
import net.forshen.createtrucksandstuff.machine.client.MachineTableRenderer;
import net.forshen.createtrucksandstuff.part.Looks;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.pipe.SteelFluidPipes;
import net.forshen.createtrucksandstuff.pipe.client.SteelPipeModel;
import net.forshen.createtrucksandstuff.ponder.TrucksAndStuffPonders;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheelPartials;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.track.WheelRutsModel;
import net.forshen.createtrucksandstuff.track.client.BendUpdates;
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
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;

@Mod(value = CreateTrucksAndStuff.MOD_ID, dist = Dist.CLIENT)
public final class CreateTrucksAndStuffClient {
    // tint index 0 is grass: the grass of the Grass Slab, of Soft Grass and of the earth wedge under a steep road slope
    private static final int GRASS_TINT = 0;
    // truck casings next to each other join into one steel panel, like Create's Train Casing, and so do steel blocks; the
    // Industrial ones join each other the same way, and not the light ones. The sheets are made by art/CasingConnected.java
    private static final Looks<CTSpriteShiftEntry> TRUCK_CASING_CONNECTED =
        Looks.of("truck_casing", CreateTrucksAndStuffClient::connectedSprite);
    private static final Looks<CTSpriteShiftEntry> STEEL_BLOCK_CONNECTED =
        Looks.of("steel_block", CreateTrucksAndStuffClient::connectedSprite);

    public CreateTrucksAndStuffClient(IEventBus modEventBus) {
        // Create's own track wraps its model the same way: it tilts the slope ends of curved slopes. This one also leaves
        // out the ruts on mud, which has a groove there
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(modResource("dirt_wheel_ruts"), WheelRutsModel::new);

        registerMudModel(RoadGround.SOFT_DIRT, RoadGround.SOFT_DIRT);
        registerMudModel(RoadGround.SOFT_DIRT_SLAB, RoadGround.SOFT_DIRT);
        registerMudModel(RoadGround.SOFT_GRASS, RoadGround.SOFT_DIRT);
        registerMudModel(RoadGround.SOFT_GRASS_SLAB, RoadGround.SOFT_DIRT);
        registerMudModel(RoadGround.SOFT_MUD, RoadGround.SOFT_MUD);
        registerMudModel(RoadGround.SOFT_MUD_SLAB, RoadGround.SOFT_MUD);
        registerMudModel(RoadGround.DEEP_MUD, RoadGround.DEEP_MUD);
        registerMudModel(RoadGround.DEEP_MUD_SLAB, RoadGround.DEEP_MUD);
        registerMudModel(RoadGround.SOFT_SAND, RoadGround.SOFT_SAND);
        registerMudModel(RoadGround.SOFT_SAND_SLAB, RoadGround.SOFT_SAND);
        registerMudModel(RoadGround.DEEP_SAND, RoadGround.DEEP_SAND);
        registerMudModel(RoadGround.DEEP_SAND_SLAB, RoadGround.DEEP_SAND);
        registerMudModel(RoadGround.SOFT_SNOW, RoadGround.SOFT_SNOW);
        registerMudModel(RoadGround.SOFT_SNOW_SLAB, RoadGround.SOFT_SNOW);
        registerMudModel(RoadGround.DEEP_SNOW, RoadGround.DEEP_SNOW);
        registerMudModel(RoadGround.DEEP_SNOW_SLAB, RoadGround.DEEP_SNOW);

        for (boolean industrial : List.of(false, true)) {
            registerConnectedModels(industrial);
        }

        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(SteelFluidPipes.PIPE.getId(), SteelPipeModel::new);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(SteelFluidPipes.GLASS_PIPE.getId(), SteelPipeModel::new);

        SteelPipeModel.init();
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
        NeoForge.EVENT_BUS.addListener(BendUpdates::tick);
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> NetworkSizesSync.clearClient());
    }

    private static void registerMudModel(DeferredBlock<?> block, DeferredBlock<?> mud) {
        ResourceLocation bottomTexture = mud.getId().withPath(name -> "block/" + name + "_rut");

        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(block.getId(), model -> new MudModel(model, bottomTexture));
    }

    // the Truck Grille Block looks like a Steel Block on every side but its front, and joins it there; a Steel Panel joins
    // on its outward face; connected stairs, slabs and beams join the ones beside them, and the Steel Block on their full
    // faces. The Truck Casing joins only itself and the closed sides of the pipes inside one
    private static void registerConnectedModels(boolean industrial) {
        SteelBlockCTBehaviour steelBlocks = new SteelBlockCTBehaviour(STEEL_BLOCK_CONNECTED.pick(industrial),
            TruckDepots.STEEL_BLOCK.look(industrial), TruckDepots.STEEL_PANEL.look(industrial),
            TruckFrames.TRUCK_GRILLE_BLOCK.look(industrial), TruckDepots.STEEL_STAIRS_CONNECTED.look(industrial),
            TruckDepots.STEEL_SLAB_CONNECTED.look(industrial), TruckDepots.STEEL_BEAM_CONNECTED.look(industrial));
        EncasedCTBehaviour truckCasings = new EncasedCTBehaviour(TRUCK_CASING_CONNECTED.pick(industrial));

        registerConnectedModel(TruckDepots.TRUCK_CASING.look(industrial), truckCasings);
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(SteelFluidPipes.ENCASED_PIPE.pick(industrial).getId(),
                model -> new SteelPipeModel(new CTModel(model, truckCasings)));

        for (TruckPart<?> part : List.of(TruckDepots.STEEL_BLOCK, TruckFrames.TRUCK_GRILLE_BLOCK, TruckDepots.STEEL_PANEL,
            TruckDepots.STEEL_STAIRS_CONNECTED, TruckDepots.STEEL_SLAB_CONNECTED, TruckDepots.STEEL_BEAM_CONNECTED)) {
            registerConnectedModel(part.look(industrial), steelBlocks);
        }
    }

    // which sides of a block are Truck Casing, for the border that runs on over them
    private static void registerCasingSides(boolean industrial) {
        CTSpriteShiftEntry casing = TRUCK_CASING_CONNECTED.pick(industrial);

        CreateClient.CASING_CONNECTIVITY.makeCasing(TruckDepots.TRUCK_CASING.look(industrial).get(), casing);
        CreateClient.CASING_CONNECTIVITY.make(SteelFluidPipes.ENCASED_PIPE.pick(industrial).get(), casing,
            (state, side) -> !state.getValue(EncasedPipeBlock.FACING_TO_PROPERTY_MAP.get(side)));
    }

    private static void registerConnectedModel(DeferredBlock<?> block, ConnectedTextureBehaviour behaviour) {
        CreateClient.MODEL_SWAPPER.getCustomBlockModels()
            .register(block.getId(), model -> new CTModel(model, behaviour));
    }

    private static CTSpriteShiftEntry connectedSprite(String texture) {
        return CTSpriteShifter.getCT(AllCTTypes.OMNIDIRECTIONAL, modResource("block/" + texture),
            modResource("block/" + texture + "_connected"));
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
        // the fluid behind the glass
        event.enqueueWork(() -> SimpleBlockEntityVisualizer.builder(SteelFluidPipes.GLASS_PIPE_ENTITY.get())
            .factory(GlassPipeVisual::new)
            .skipVanillaRender(blockEntity -> true)
            .apply());
        event.enqueueWork(() -> {
            registerCasingSides(false);
            registerCasingSides(true);
        });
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
        event.registerBlockEntityRenderer(SteelFluidPipes.GLASS_PIPE_ENTITY.get(), TransparentStraightPipeRenderer::new);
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
        }, RoadTracks.DIRT_WHEEL_RUTS_BLOCK.get(), RoadGround.GRASS_SLAB.get(), RoadGround.SOFT_GRASS.get(),
            RoadGround.SOFT_GRASS_SLAB.get());
    }

    private static void onRegisterItemColors(RegisterColorHandlersEvent.Item event) {
        event.register((stack, tintIndex) -> tintIndex == GRASS_TINT ? GrassColor.getDefaultColor() : -1,
            RoadGround.GRASS_SLAB_ITEM.get(), RoadGround.SOFT_GRASS_ITEM.get(), RoadGround.SOFT_GRASS_SLAB_ITEM.get());
    }
}
