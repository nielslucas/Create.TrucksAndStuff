package net.forshen.createtrucksandstuff;

import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.exhaust.TruckExhausts;
import net.forshen.createtrucksandstuff.fitting.FittingTables;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.material.SteelItems;
import net.forshen.createtrucksandstuff.part.TruckPartRegister;
import net.forshen.createtrucksandstuff.pipe.SteelFluidPipes;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheels;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.welder.Welders;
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
            .icon(() -> TruckSteeringWheels.TRUCK_STEERING_WHEEL.lightItem().toStack())
            .displayItems((parameters, output) -> {
                output.accept(RoadTracks.DIRT_WHEEL_RUTS_ITEM.get());
                output.accept(RoadGround.GRASS_SLAB_ITEM.get());
                output.accept(RoadGround.DIRT_SLAB_ITEM.get());
                output.accept(RoadGround.GRAVEL_SLAB_ITEM.get());
                output.accept(RoadGround.SOFT_DIRT_ITEM.get());
                output.accept(RoadGround.SOFT_GRASS_ITEM.get());
                output.accept(RoadGround.SOFT_DIRT_SLAB_ITEM.get());
                output.accept(RoadGround.SOFT_GRASS_SLAB_ITEM.get());
                output.accept(RoadGround.SOFT_MUD_ITEM.get());
                output.accept(RoadGround.DEEP_MUD_ITEM.get());
                output.accept(RoadGround.SOFT_MUD_SLAB_ITEM.get());
                output.accept(RoadGround.DEEP_MUD_SLAB_ITEM.get());
                output.accept(RoadGround.SOFT_SAND_ITEM.get());
                output.accept(RoadGround.DEEP_SAND_ITEM.get());
                output.accept(RoadGround.SOFT_SAND_SLAB_ITEM.get());
                output.accept(RoadGround.DEEP_SAND_SLAB_ITEM.get());
                output.accept(RoadGround.SOFT_SNOW_ITEM.get());
                output.accept(RoadGround.DEEP_SNOW_ITEM.get());
                output.accept(RoadGround.SOFT_SNOW_SLAB_ITEM.get());
                output.accept(RoadGround.DEEP_SNOW_SLAB_ITEM.get());
                output.accept(SteelItems.STEEL_INGOT.get());
                output.accept(SteelItems.STEEL_SHEET.get());
                output.accept(SteelFluidPipes.PIPE_ITEM.get());
                output.accept(Waterjets.WATERJET_ITEM.get());
                output.accept(Waterjets.CUTTING_TABLE_ITEM.get());
                output.accept(Welders.WELDER_ITEM.get());
                output.accept(Welders.WELDING_TABLE_ITEM.get());
                output.accept(FittingTables.FITTING_TABLE_ITEM.get());
                acceptLight(output, TruckFrames.PARTS);
                output.accept(CargoPallets.CARGO_PALLET_ITEM.get());
                acceptLight(output, TruckExhausts.PARTS);
                TruckExhausts.COPPER_ITEMS.getEntries().forEach(item -> output.accept(item.get()));
                acceptLight(output, TruckDepots.BODY_PARTS);
                acceptLight(output, TruckDepots.DEPOT_PARTS);
                acceptLight(output, TruckSteeringWheels.PARTS);
                acceptIndustrial(output, TruckDepots.BODY_PARTS);
                acceptIndustrial(output, TruckFrames.PARTS);
                acceptIndustrial(output, TruckExhausts.PARTS);
                acceptIndustrial(output, TruckDepots.DEPOT_PARTS);
                acceptIndustrial(output, TruckSteeringWheels.PARTS);
            })
            .build());
    }

    private TrucksAndStuffTab() {
    }

    public static void register(IEventBus modEventBus) {
        TABS.register(modEventBus);
    }

    private static void acceptLight(CreativeModeTab.Output output, TruckPartRegister register) {
        register.parts().forEach(part -> output.accept(part.lightItem().get()));
    }

    private static void acceptIndustrial(CreativeModeTab.Output output, TruckPartRegister register) {
        register.parts().forEach(part -> output.accept(part.industrialItem().get()));
    }
}
