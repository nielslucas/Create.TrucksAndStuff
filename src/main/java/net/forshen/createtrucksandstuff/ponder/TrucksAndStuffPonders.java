package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.infrastructure.ponder.AllCreatePonderTags;
import java.util.List;
import java.util.stream.Stream;
import net.createmod.ponder.api.level.PonderLevel;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.createmod.ponder.api.registration.PonderTagRegistrationHelper;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.cargo.CargoPallets;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.client.BendGrooves;
import net.forshen.createtrucksandstuff.part.TruckPart;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheels;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.waterjet.Waterjets;
import net.forshen.createtrucksandstuff.welder.Welders;
import net.minecraft.resources.ResourceLocation;

/** The mod's ponders. Their structures are made from art/ponder. */
public final class TrucksAndStuffPonders implements PonderPlugin {
    @Override
    public String getModId() {
        return CreateTrucksAndStuff.MOD_ID;
    }

    @Override
    public void onPonderLevelRestore(PonderLevel level) {
        BendGrooves.clearPonder(level);
    }

    @Override
    public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper) {
        helper.forComponents(Waterjets.WATERJET_ITEM.getId(), Waterjets.CUTTING_TABLE_ITEM.getId())
            .addStoryBoard("waterjet/cutting", WaterjetScenes::cutting, AllCreatePonderTags.KINETIC_APPLIANCES)
            .addStoryBoard("waterjet/belts", WaterjetScenes::belts);

        helper.forComponents(Welders.WELDER_ITEM.getId(), Welders.WELDING_TABLE_ITEM.getId())
            .addStoryBoard("welder/welding", WelderScenes::welding, AllCreatePonderTags.KINETIC_APPLIANCES);

        helper.forComponents(RoadTracks.DIRT_WHEEL_RUTS_ITEM.getId())
            .addStoryBoard("road/laying", RoadScenes::laying)
            .addStoryBoard("road/slope", RoadScenes::slope)
            .addStoryBoard("truck/trailer_bend", TrailerScenes::fixedAxles)
            .addStoryBoard("ground/dirt", GroundScenes::dirt)
            .addStoryBoard("ground/dirt_bends", GroundScenes::dirtBends)
            .addStoryBoard("ground/mud", GroundScenes::mud)
            .addStoryBoard("ground/mud_bends", GroundScenes::mudBends)
            .addStoryBoard("ground/sand", GroundScenes::sand)
            .addStoryBoard("ground/sand_bends", GroundScenes::sandBends)
            .addStoryBoard("ground/snow", GroundScenes::snow)
            .addStoryBoard("ground/snow_bends", GroundScenes::snowBends);

        helper.forComponents(RoadGround.SOFT_DIRT_ITEM.getId(), RoadGround.SOFT_GRASS_ITEM.getId(),
                RoadGround.SOFT_DIRT_SLAB_ITEM.getId(), RoadGround.SOFT_GRASS_SLAB_ITEM.getId())
            .addStoryBoard("ground/dirt", GroundScenes::dirt)
            .addStoryBoard("ground/dirt_bends", GroundScenes::dirtBends);

        helper.forComponents(RoadGround.SOFT_SAND_ITEM.getId(), RoadGround.DEEP_SAND_ITEM.getId(),
                RoadGround.SOFT_SAND_SLAB_ITEM.getId(), RoadGround.DEEP_SAND_SLAB_ITEM.getId())
            .addStoryBoard("ground/sand", GroundScenes::sand)
            .addStoryBoard("ground/sand_bends", GroundScenes::sandBends);

        helper.forComponents(RoadGround.SOFT_SNOW_ITEM.getId(), RoadGround.DEEP_SNOW_ITEM.getId(),
                RoadGround.SOFT_SNOW_SLAB_ITEM.getId(), RoadGround.DEEP_SNOW_SLAB_ITEM.getId())
            .addStoryBoard("ground/snow", GroundScenes::snow)
            .addStoryBoard("ground/snow_bends", GroundScenes::snowBends);

        helper.forComponents(RoadGround.SOFT_MUD_ITEM.getId(), RoadGround.DEEP_MUD_ITEM.getId(),
                RoadGround.SOFT_MUD_SLAB_ITEM.getId(), RoadGround.DEEP_MUD_SLAB_ITEM.getId())
            .addStoryBoard("ground/mud", GroundScenes::mud)
            .addStoryBoard("ground/mud_bends", GroundScenes::mudBends);

        helper.forComponents(bothLooks(TruckDepots.TRUCK_CASING))
            .addStoryBoard("truck/building", TruckScenes::axles)
            .addStoryBoard("truck/wheels", TruckWheelScenes::wheels)
            .addStoryBoard("truck/building", TruckScenes::building);

        helper.forComponents(bothLooks(TruckDepots.TRUCK_DEPOT, TruckFrames.TRUCK_FRAME,
                TruckSteeringWheels.TRUCK_STEERING_WHEEL))
            .addStoryBoard("truck/building", TruckScenes::axles)
            .addStoryBoard("truck/building", TruckScenes::building);

        helper.forComponents(bothLooks(TruckDepots.TRUCK_DEPOT, TruckSteeringWheels.TRUCK_STEERING_WHEEL))
            .addStoryBoard("truck/building", DepotScenes::schedule);

        helper.forComponents(bothLooks(TruckDepots.TRUCK_DEPOT))
            .addStoryBoard("truck/building", DepotScenes::engine);

        helper.forComponents(bothLooks(TruckFrames.TRUCK_SADDLE, TruckFrames.TRUCK_KINGPIN))
            .addStoryBoard("truck/trailer", TrailerScenes::building)
            .addStoryBoard("truck/trailer_bend", TrailerScenes::bend);

        helper.forComponents(bothLooks(TruckFrames.TRUCK_FLATBED, TruckFrames.STEEL_DECK,
                TruckFrames.STEEL_DECK_CORNER))
            .addStoryBoard("deck/floor", DeckScenes::floor)
            .addStoryBoard("deck/steps", DeckScenes::steps);

        helper.forComponents(bothLooks(TruckFrames.STEEL_DECK_STEP, TruckFrames.STEEL_DECK_RAISED_STEP))
            .addStoryBoard("deck/steps", DeckScenes::steps)
            .addStoryBoard("deck/floor", DeckScenes::floor);

        helper.forComponents(CargoPallets.CARGO_PALLET_ITEM.getId())
            .addStoryBoard("cargo/loading", CargoScenes::loading)
            .addStoryBoard("cargo/groups", CargoScenes::groups)
            .addStoryBoard("cargo/truck", CargoScenes::truck);
    }

    @Override
    public void registerTags(PonderTagRegistrationHelper<ResourceLocation> helper) {
        helper.addToTag(AllCreatePonderTags.KINETIC_APPLIANCES).add(Waterjets.WATERJET_ITEM.getId())
            .add(Welders.WELDER_ITEM.getId());
    }

    private static List<ResourceLocation> bothLooks(TruckPart<?>... parts) {
        return Stream.of(parts)
            .flatMap(part -> Stream.of(part.lightItem().getId(), part.industrialItem().getId()))
            .toList();
    }
}
