package net.forshen.createtrucksandstuff;

import net.forshen.createtrucksandstuff.bogey.AxleAttributesNetwork;
import net.forshen.createtrucksandstuff.bogey.RailBogeyWrench;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyStyles;
import net.forshen.createtrucksandstuff.bogey.TruckBogeys;
import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.depot.DepotEngineNetwork;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.engine.EngineStartNetwork;
import net.forshen.createtrucksandstuff.engine.TruckEngines;
import net.forshen.createtrucksandstuff.exhaust.TruckExhausts;
import net.forshen.createtrucksandstuff.fitting.FittingTables;
import net.forshen.createtrucksandstuff.fixedaxle.NetworkSizesSync;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.material.SteelItems;
import net.forshen.createtrucksandstuff.part.FormerIds;
import net.forshen.createtrucksandstuff.pipe.SteelFluidPipes;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheels;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.welder.Welders;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(CreateTrucksAndStuff.MOD_ID)
public final class CreateTrucksAndStuff {
    public static final String MOD_ID = "create_trucksandstuff";

    public CreateTrucksAndStuff(IEventBus modEventBus) {
        FormerIds.register(modEventBus);
        SteelItems.register(modEventBus);
        SteelFluidPipes.register(modEventBus);
        RoadTracks.register(modEventBus);
        TruckBogeys.register(modEventBus);
        TruckFrames.register(modEventBus);
        TruckDepots.register(modEventBus);
        CargoPallets.register(modEventBus);
        TruckSteeringWheels.register(modEventBus);
        TruckExhausts.register(modEventBus);
        TruckEngines.register(modEventBus);
        TruckBogeyStyles.init();
        modEventBus.addListener(AxleAttributesNetwork::register);
        modEventBus.addListener(DepotEngineNetwork::register);
        modEventBus.addListener(EngineStartNetwork::register);
        modEventBus.addListener(NetworkSizesSync::registerPayload);
        NetworkSizesSync.register();
        RailBogeyWrench.register();
        RoadGround.register(modEventBus);
        Waterjets.register(modEventBus);
        Welders.register(modEventBus);
        FittingTables.register(modEventBus);
        TrucksAndStuffTab.register(modEventBus);
    }
}
