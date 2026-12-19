package net.forshen.createtrucksandstuff;

import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.exhaust.TruckExhausts;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.material.TruckMaterials;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheels;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TrucksAndStuffTab {
    private static final DeferredRegister<CreativeModeTab> TABS =
        DeferredRegister.create(Registries.CREATIVE_MODE_TAB, CreateTrucksAndStuff.MOD_ID);

    static {
        TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup." + CreateTrucksAndStuff.MOD_ID))
            .icon(() -> RoadTracks.DIRT_WHEEL_RUTS_ITEM.get().getDefaultInstance())
            .displayItems((parameters, output) -> {
                output.accept(RoadTracks.DIRT_WHEEL_RUTS_ITEM.get());
                output.accept(RoadGround.GRASS_LAYERS_ITEM.get());
                output.accept(RoadGround.DIRT_LAYERS_ITEM.get());
                output.accept(RoadGround.GRAVEL_LAYERS_ITEM.get());
                output.accept(TruckMaterials.STEEL_INGOT.get());
                output.accept(TruckMaterials.STEEL_SHEET.get());
                output.accept(TruckFrames.TRUCK_FRAME_ITEM.get());
                output.accept(TruckFrames.TRUCK_FENDER_ITEM.get());
                output.accept(TruckFrames.TRUCK_FENDER_HALF_BLOCK_ITEM.get());
                output.accept(TruckFrames.TRUCK_FENDER_FULL_BLOCK_ITEM.get());
                output.accept(TruckFrames.TRUCK_FUEL_TANK_ITEM.get());
                output.accept(TruckFrames.TRUCK_SADDLE_ITEM.get());
                output.accept(TruckFrames.TRUCK_KINGPIN_ITEM.get());
                output.accept(TruckFrames.TRUCK_GRILLE_ITEM.get());
                output.accept(TruckFrames.TRUCK_GRILLE_BLOCK_ITEM.get());
                output.accept(TruckFrames.TRUCK_BULL_BAR_ITEM.get());
                output.accept(TruckFrames.TRUCK_FLATBED_ITEM.get());
                output.accept(TruckFrames.TRUCK_STEEL_DECK_ITEM.get());
                output.accept(TruckFrames.TRUCK_STEEL_DECK_CORNER_ITEM.get());
                output.accept(TruckFrames.TRUCK_STEEL_DECK_STEP_ITEM.get());
                output.accept(TruckFrames.TRUCK_STEEL_DECK_RAISED_STEP_ITEM.get());
                output.accept(CargoPallets.CARGO_PALLET_ITEM.get());
                output.accept(TruckExhausts.TRUCK_EXHAUST_PIPE_ITEM.get());
                output.accept(TruckDepots.TRUCK_CASING_ITEM.get());
                output.accept(TruckDepots.TRUCK_CASING_STAIRS_ITEM.get());
                output.accept(TruckDepots.TRUCK_CASING_STAIRS_CONNECTED_ITEM.get());
                output.accept(TruckDepots.TRUCK_CASING_SLAB_ITEM.get());
                output.accept(TruckDepots.TRUCK_CASING_SLAB_CONNECTED_ITEM.get());
                output.accept(TruckDepots.TRUCK_BODY_PANEL_ITEM.get());
                output.accept(TruckDepots.SMOOTH_TRUCK_BODY_PANEL_ITEM.get());
                output.accept(TruckDepots.TRUCK_GLASS_PANE_ITEM.get());
                output.accept(TruckDepots.TRUCK_GLASS_EDGE_PANE_ITEM.get());
                output.accept(TruckDepots.TRUCK_CAB_DOOR_ITEM.get());
                output.accept(TruckDepots.TRUCK_DEPOT_ITEM.get());
                output.accept(TruckSteeringWheels.TRUCK_STEERING_WHEEL_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_CASING_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_CASING_STAIRS_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_CASING_STAIRS_CONNECTED_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_CASING_SLAB_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_CASING_SLAB_CONNECTED_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_BODY_PANEL_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_SMOOTH_TRUCK_BODY_PANEL_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_GLASS_PANE_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_GLASS_EDGE_PANE_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_CAB_DOOR_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_FRAME_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_FENDER_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_FENDER_HALF_BLOCK_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_FENDER_FULL_BLOCK_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_FUEL_TANK_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_SADDLE_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_KINGPIN_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_GRILLE_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_GRILLE_BLOCK_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_BULL_BAR_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_FLATBED_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_CORNER_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_STEP_ITEM.get());
                output.accept(TruckFrames.INDUSTRIAL_TRUCK_STEEL_DECK_RAISED_STEP_ITEM.get());
                output.accept(TruckExhausts.INDUSTRIAL_TRUCK_EXHAUST_PIPE_ITEM.get());
                output.accept(TruckDepots.INDUSTRIAL_TRUCK_DEPOT_ITEM.get());
                output.accept(TruckSteeringWheels.INDUSTRIAL_TRUCK_STEERING_WHEEL_ITEM.get());
            })
            .build());
    }

    private TrucksAndStuffTab() {
    }

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }
}
