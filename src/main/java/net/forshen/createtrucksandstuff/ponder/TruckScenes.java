package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.trains.station.StationBlock;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.ParrotPose.FacePointOfInterestPose;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.depot.TruckDepotBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.steering.TruckSteeringWheels;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Both scenes use the same structure: a finished truck on a road, its front to the east, with a depot beside it. */
final class TruckScenes {
    private static final BlockPos DEPOT = new BlockPos(12, 1, 3);
    /** The road the depot aims at: the first axle goes right behind it. */
    private static final BlockPos DEPOT_ROAD = new BlockPos(12, 1, 6);
    private static final BlockPos FRONT_AXLE = new BlockPos(11, 2, 6);
    private static final BlockPos REAR_AXLE = new BlockPos(6, 2, 6);
    private static final BlockPos STEERING_WHEEL = new BlockPos(10, 3, 6);
    private static final BlockPos SEAT = new BlockPos(9, 3, 6);
    private static final int DRIVE_DISTANCE = 18;
    private static final int DRIVE_TICKS = 70;

    private TruckScenes() {
    }

    static void axles(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        ItemStack casing = TruckDepots.TRUCK_CASING.lightItem().toStack();
        Vec3 depotTop = util.vector().topOf(DEPOT);
        Vec3 depotRoad = util.vector().topOf(DEPOT_ROAD.below());
        AABB depotRoadSpot = new AABB(depotRoad, depotRoad).move(0, 0.125, 0);

        scene.title("truck/axles", "Placing the Axles of a Truck");
        setUp(scene, util);
        scene.world().setBlock(FRONT_AXLE, Blocks.AIR.defaultBlockState(), false);
        scene.world().setBlock(REAR_AXLE, Blocks.AIR.defaultBlockState(), false);

        scene.overlay().showText(90)
            .text("To build a truck, click a straight piece of road and place a Truck Depot next to it")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotRoad);
        scene.idle(20);
        scene.overlay().showControls(depotRoad, Pointing.DOWN, 40).rightClick()
            .withItem(TruckDepots.TRUCK_DEPOT.lightItem().toStack());
        scene.idle(10);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, DEPOT, depotRoadSpot, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, DEPOT,
            depotRoadSpot.inflate(0.45, 0.0625, 0.45), 60);
        scene.idle(35);
        scene.world().showSection(util.select().position(DEPOT), Direction.DOWN);
        scene.idle(45);

        scene.overlay().showText(70)
            .text("Open the Depot and choose Create new Truck")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(20);
        scene.overlay().showControls(depotTop, Pointing.DOWN, 30).rightClick();
        scene.idle(30);
        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        scene.effects().indicateSuccess(DEPOT);
        scene.idle(30);

        scene.overlay().showText(70)
            .text("Use Truck Casing on the highlighted road to make an axle")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(FRONT_AXLE.below(2)));
        scene.idle(20);
        placeAxle(scene, util, FRONT_AXLE, casing);
        scene.idle(55);

        scene.overlay().showText(70)
            .text("Leave at least two blocks of road between two axles")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(REAR_AXLE.below(2)));
        scene.idle(20);
        placeAxle(scene, util, REAR_AXLE, casing);
        scene.idle(55);

        scene.overlay().showText(80)
            .text("Each part of a truck stands on one or two axles")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    static void building(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 depotTop = util.vector().topOf(DEPOT);
        Vec3 wheelTop = util.vector().topOf(STEERING_WHEEL);
        Vec3 truckSide = util.vector().of(8, 3.5, 5);
        Selection axles = util.select().position(FRONT_AXLE).add(util.select().position(REAR_AXLE));

        scene.title("truck/building", "Building and Driving a Truck");
        setUp(scene, util);
        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        scene.world().showSection(util.select().position(DEPOT), Direction.DOWN);
        scene.idle(5);

        ElementLink<WorldSectionElement> truck = scene.world().showIndependentSection(axles, Direction.DOWN);

        scene.idle(20);
        scene.overlay().showText(70)
            .text("Place Truck Frames between the axles, in the direction the truck will drive")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(8, 2, 6));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(8, 2, 6), Pointing.DOWN, 40).rightClick()
            .withItem(TruckFrames.TRUCK_FRAME.lightItem().toStack());

        for (int column = 10; column >= 7; column--) {
            scene.idle(5);
            scene.world().showSectionAndMerge(util.select().position(column, 2, 6), Direction.DOWN, truck);
        }

        scene.idle(5);
        scene.world().showSectionAndMerge(util.select().position(5, 2, 6), Direction.DOWN, truck);
        scene.idle(45);

        scene.world().showSectionAndMerge(util.select().position(STEERING_WHEEL), Direction.DOWN, truck);
        scene.idle(10);
        scene.overlay().showText(70)
            .text("Every truck needs a Truck Steering Wheel, facing the driver")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(wheelTop);
        scene.idle(10);
        scene.overlay().showControls(wheelTop, Pointing.DOWN, 40)
            .withItem(TruckSteeringWheels.TRUCK_STEERING_WHEEL.lightItem().toStack());
        scene.idle(20);
        scene.world().showSectionAndMerge(util.select().position(SEAT), Direction.DOWN, truck);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("Build the rest of the truck around it, with any blocks you like")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(truckSide);
        scene.idle(10);
        showBody(scene, util, truck);
        scene.idle(50);

        AABB glueStart = new AABB(FRONT_AXLE);

        scene.overlay().showText(70)
            .text("Hold all blocks together with Super Glue")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(truckSide);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, truck, glueStart, 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, truck, new AABB(5, 2, 5, 13, 5.5, 8), 65);
        scene.idle(15);
        scene.overlay().showControls(util.vector().topOf(9, 5, 6), Pointing.DOWN, 45)
            .withItem(AllItems.SUPER_GLUE.asStack());
        scene.idle(65);

        scene.overlay().showText(60)
            .text("Open the Depot again and choose Assemble Truck")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(15);
        scene.overlay().showControls(depotTop, Pointing.DOWN, 30).rightClick();
        scene.idle(30);
        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        scene.world().animateTrainStation(DEPOT, true);
        scene.effects().indicateSuccess(DEPOT);
        scene.idle(25);

        ElementLink<ParrotElement> driver =
            scene.special().createBirb(util.vector().centerOf(SEAT), FacePointOfInterestPose::new);

        scene.special().movePointOfInterest(util.grid().at(DRIVE_DISTANCE, 3, 6));
        scene.overlay().showText(60)
            .text("Right-click the steering wheel to start driving")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().blockSurface(STEERING_WHEEL.above(), Direction.NORTH));
        scene.idle(70);
        driveOff(scene, util, truck, driver);

        scene.overlay().showText(70)
            .text("Back at a Truck Depot you can take the truck apart again")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(80);
        scene.markAsFinished();
    }

    private static void setUp(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.configureBasePlate(1, 0, 13);
        scene.scaleSceneView(0.65F);
        scene.setSceneOffsetY(-1);
        aimDepot(scene, util, DEPOT, DEPOT_ROAD);
        scene.showBasePlate();
        scene.idle(5);

        for (int column = 14; column >= 0; column--) {
            scene.world().showSection(util.select().position(column, 1, 6), Direction.DOWN);
            scene.idle(1);
        }

        scene.idle(10);
    }

    /**
     * A structure holds no block entity data, so this tells the depot which road it aims at. The truck stands to the
     * west of it.
     */
    static void aimDepot(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos depot, BlockPos road) {
        scene.world().modifyBlockEntityNBT(util.select().position(depot), TruckDepotBlockEntity.class, tag -> {
            tag.put("TargetTrack", NbtUtils.writeBlockPos(road.subtract(depot)));
            tag.putBoolean("TargetDirection", false);
            tag.putBoolean("Ortho", true);
        });
    }

    static void placeAxle(CreateSceneBuilder scene, SceneBuildingUtil util, BlockPos axle, ItemStack casing) {
        scene.overlay().showControls(util.vector().topOf(axle.below(2)), Pointing.DOWN, 25).rightClick()
            .withItem(casing);
        scene.idle(10);
        scene.world().restoreBlocks(util.select().position(axle));
        scene.world().showSection(util.select().position(axle), Direction.DOWN);
    }

    private static void showBody(CreateSceneBuilder scene, SceneBuildingUtil util,
                                 ElementLink<WorldSectionElement> truck) {
        Selection cabWalls = util.select().fromTo(8, 3, 5, 10, 4, 7)
            .substract(util.select().position(STEERING_WHEEL))
            .substract(util.select().position(SEAT));

        scene.world().showSectionAndMerge(util.select().fromTo(5, 2, 5, 12, 2, 5), Direction.SOUTH, truck);
        scene.world().showSectionAndMerge(util.select().fromTo(5, 2, 7, 12, 2, 7), Direction.NORTH, truck);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().position(12, 2, 6), Direction.WEST, truck);
        scene.world().showSectionAndMerge(util.select().fromTo(11, 3, 5, 12, 3, 7), Direction.DOWN, truck);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().fromTo(5, 3, 5, 7, 3, 7), Direction.DOWN, truck);
        scene.idle(8);
        scene.world().showSectionAndMerge(cabWalls, Direction.DOWN, truck);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().fromTo(8, 5, 5, 11, 5, 7), Direction.DOWN, truck);
    }

    private static void driveOff(CreateSceneBuilder scene, SceneBuildingUtil util,
                                 ElementLink<WorldSectionElement> truck, ElementLink<ParrotElement> driver) {
        Vec3 distance = util.vector().of(DRIVE_DISTANCE, 0, 0);

        scene.world().animateTrainStation(DEPOT, false);
        scene.world().moveSection(truck, distance, DRIVE_TICKS);
        scene.world().animateBogey(FRONT_AXLE, -DRIVE_DISTANCE, DRIVE_TICKS);
        scene.world().animateBogey(REAR_AXLE, -DRIVE_DISTANCE, DRIVE_TICKS);
        scene.special().moveParrot(driver, distance, DRIVE_TICKS);
        scene.idle(25);
        scene.world().hideIndependentSection(truck, null);
        scene.special().hideElement(driver, null);
        scene.idle(35);
    }
}
