package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.trains.station.StationBlock;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import java.util.List;
import java.util.function.DoubleUnaryOperator;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.bogey.AxleAttributes;
import net.forshen.createtrucksandstuff.bogey.AxlePose;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyBlockEntity;
import net.forshen.createtrucksandstuff.depot.TruckDepots;
import net.forshen.createtrucksandstuff.fixedaxle.TrackSize;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.frame.TruckSaddleBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Both structures hold the same truck and trailer at the same spot, their front to the east. */
final class TrailerScenes {
    private static final int PLATE_SIZE = 17;
    private static final BlockPos DEPOT = new BlockPos(16, 1, 5);
    private static final BlockPos DEPOT_ROAD = new BlockPos(16, 1, 8);
    private static final BlockPos BEND_START = new BlockPos(4, 1, 12);
    private static final BlockPos FRONT_AXLE = new BlockPos(15, 2, 8);
    private static final BlockPos REAR_AXLE = new BlockPos(10, 2, 8);
    private static final BlockPos TRAILER_AXLE = new BlockPos(3, 2, 8);
    private static final BlockPos SADDLE = new BlockPos(9, 3, 8);
    private static final BlockPos KINGPIN = SADDLE.above();
    private static final double TRAILER_LIFT = 2;
    private static final int DRIVE_DISTANCE = 20;
    private static final int DRIVE_TICKS = 80;

    private static final BendDrive BEND = new BendDrive(5, 12.5, 7.5, FRONT_AXLE.getX() - REAR_AXLE.getX(),
        FRONT_AXLE.getX() - SADDLE.getX(), KINGPIN.getX() - TRAILER_AXLE.getX(), 0, 0);
    /** As the mod measures them on this truck and trailer. */
    private static final double TRUCK_SIZE = TrackSize.rounded(FRONT_AXLE.getX() - REAR_AXLE.getX());
    private static final double TRAILER_SIZE = TrackSize.rounded(TrackSize.trailer(FRONT_AXLE.getX() - REAR_AXLE.getX(),
        SADDLE.getX() - REAR_AXLE.getX(), KINGPIN.getX() - TRAILER_AXLE.getX()));
    private static final BendDrive FIXED_BEND = new BendDrive(BEND.bendX(), BEND.roadZ(), BEND.radius(), BEND.wheelbase(),
        BEND.saddleDistance(), BEND.trailerLength(), TRUCK_SIZE, TRAILER_SIZE);
    /** How far the front axle is along the road, counted from the start of the bend. */
    private static final double BEFORE_BEND = -7;
    private static final double IN_BEND = 12;
    /** Further on than IN_BEND: with the trailer's axle halfway the bend. */
    private static final double TRAILER_IN_BEND = 15;
    private static final double AFTER_BEND = 34;
    private static final int BEND_TICKS = 110;

    private TrailerScenes() {
    }

    static void building(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Selection saddle = util.select().position(SADDLE);
        Selection kingpin = util.select().position(KINGPIN);
        Selection trailerAxle = util.select().position(TRAILER_AXLE);
        Vec3 saddleTop = util.vector().of(9.5, 3.5, 8.5);
        Vec3 kingpinTop = util.vector().of(9.5, 4.2, 8.5);
        Vec3 depotTop = util.vector().topOf(DEPOT);

        scene.title("truck/trailer", "Building a Trailer");
        setUp(scene);
        TruckScenes.aimDepot(scene, util, DEPOT, DEPOT_ROAD);
        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        fixRearAxles(scene);
        scene.world().setBlock(TRAILER_AXLE, Blocks.AIR.defaultBlockState(), false);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(10);

        ElementLink<WorldSectionElement> truck =
            scene.world().showIndependentSection(truck(util).substract(saddle), Direction.DOWN);

        scene.idle(20);
        scene.overlay().showText(70)
            .text("To pull a trailer, a truck needs a Truck Saddle on its Truck Frame, behind the cab")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(saddleTop);
        scene.idle(10);
        scene.overlay().showControls(saddleTop, Pointing.DOWN, 40).rightClick()
            .withItem(TruckFrames.TRUCK_SADDLE.lightItem().toStack());
        scene.idle(10);
        scene.world().showSectionAndMerge(saddle, Direction.DOWN, truck);
        scene.idle(60);

        scene.overlay().showText(70)
            .text("Right on top of it goes a Truck Kingpin, the front of the trailer")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(kingpinTop);
        scene.idle(10);
        scene.overlay().showControls(kingpinTop, Pointing.DOWN, 40).rightClick()
            .withItem(TruckFrames.TRUCK_KINGPIN.lightItem().toStack());
        scene.idle(10);

        ElementLink<WorldSectionElement> trailer = scene.world().showIndependentSection(kingpin, Direction.DOWN);

        scene.idle(60);
        scene.overlay().showText(70)
            .text("Give the trailer one axle, at the back")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(TRAILER_AXLE.below(2)));
        scene.idle(10);
        scene.overlay().showControls(util.vector().topOf(TRAILER_AXLE.below(2)), Pointing.DOWN, 40).rightClick()
            .withItem(TruckDepots.TRUCK_CASING.lightItem().toStack());
        scene.idle(10);
        scene.world().restoreBlocks(trailerAxle);
        TruckWheelScenes.set(scene, TRAILER_AXLE, AxleAttributes.DEFAULT.withSteering(false));
        scene.world().showSectionAndMerge(trailerAxle, Direction.DOWN, trailer);
        scene.idle(60);

        scene.overlay().showText(80)
            .text("Build the trailer in between, and leave some space behind the cab so it can turn")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(11, 4.2, 8.5));
        scene.idle(10);
        scene.world().showSectionAndMerge(util.select().fromTo(1, 2, 7, 6, 2, 9).substract(trailerAxle),
            Direction.DOWN, trailer);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().fromTo(1, 3, 7, 7, 3, 9), Direction.DOWN, trailer);
        scene.idle(8);
        scene.world().showSectionAndMerge(util.select().fromTo(8, 4, 7, 10, 4, 9).substract(kingpin),
            Direction.DOWN, trailer);
        scene.idle(65);

        // lifted, so the saddle below it can be seen
        scene.world().moveSection(trailer, util.vector().of(0, TRAILER_LIFT, 0), 15);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("Glue the Truck Saddle to the truck...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(saddleTop);
        scene.idle(10);
        showTruckGlue(scene, util);
        scene.idle(80);
        scene.overlay().showText(80)
            .text("...and the Truck Kingpin to the trailer, not to the Saddle")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(kingpinTop.add(0, TRAILER_LIFT, 0));
        scene.idle(10);
        showTrailerGlue(scene, util);
        scene.idle(80);
        scene.world().moveSection(trailer, util.vector().of(0, -TRAILER_LIFT, 0), 15);
        scene.idle(20);

        scene.overlay().showText(70)
            .text("Assemble them together at the Truck Depot")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(15);
        scene.overlay().showControls(depotTop, Pointing.DOWN, 30).rightClick();
        scene.idle(30);
        scene.world().cycleBlockProperty(DEPOT, StationBlock.ASSEMBLING);
        scene.world().animateTrainStation(DEPOT, true);
        scene.world().cycleBlockProperty(SADDLE, TruckSaddleBlock.CLOSED);
        scene.effects().indicateSuccess(DEPOT);
        scene.effects().indicateSuccess(SADDLE);
        scene.idle(40);
        driveOff(scene, util, truck, trailer);
        scene.markAsFinished();
    }

    static void bend(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);

        scene.title("truck/trailer_bend", "Driving with a Trailer");
        setUp(scene);
        RoadScenes.curve(scene, BEND_START, Direction.EAST, util.grid().at(12, 1, 4), Direction.SOUTH);
        fixRearAxles(scene);
        TruckWheelScenes.set(scene, TRAILER_AXLE, AxleAttributes.DEFAULT.withSteering(false));
        scene.world().cycleBlockProperty(SADDLE, TruckSaddleBlock.CLOSED);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(20);

        ElementLink<WorldSectionElement> truck = scene.world().showIndependentSection(truck(util), Direction.EAST);
        ElementLink<WorldSectionElement> trailer = scene.world().showIndependentSection(trailer(util), Direction.EAST);

        scene.world().configureCenterOfRotation(truck, util.vector().centerOf(FRONT_AXLE));
        scene.world().configureCenterOfRotation(trailer, util.vector().centerOf(KINGPIN));
        scene.world().moveSection(truck, truckOffset(BEND.at(BEFORE_BEND)), 0);
        scene.world().moveSection(trailer, trailerOffset(BEND.at(BEFORE_BEND)), 0);

        // slows down to a stop
        drive(scene, BEND, truck, trailer, BEFORE_BEND, IN_BEND, progress -> progress * (2 - progress));
        scene.idle(5);
        scene.overlay().showText(80)
            .text("In a bend the trailer turns on its Kingpin and follows the truck")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(saddleInBend());
        scene.idle(90);
        // sets off again
        drive(scene, BEND, truck, trailer, IN_BEND, AFTER_BEND, progress -> progress * progress);
        scene.world().hideIndependentSection(truck, null);
        scene.world().hideIndependentSection(trailer, null);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("A trailer has just one axle, but that axle can have up to four rows of wheels")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    static void fixedAxles(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        BendDrive.Pose stop = FIXED_BEND.at(TRAILER_IN_BEND);
        Vec3 truckWheels = util.vector().of(stop.rear().x(), 1.5, stop.rear().z());
        Vec3 trailerWheels = util.vector().of(stop.trailerAxle().x(), 1.5, stop.trailerAxle().z());

        scene.title("road/fixed_axles", "Ruts beside the Road");
        setUp(scene);
        RoadScenes.curve(scene, BEND_START, Direction.EAST, util.grid().at(12, 1, 4), Direction.SOUTH);
        fixRearAxles(scene);
        TruckWheelScenes.set(scene, TRAILER_AXLE, AxleAttributes.DEFAULT.withSteering(false));
        scene.world().cycleBlockProperty(SADDLE, TruckSaddleBlock.CLOSED);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(20);

        ElementLink<WorldSectionElement> truck = scene.world().showIndependentSection(truck(util), Direction.EAST);
        ElementLink<WorldSectionElement> trailer = scene.world().showIndependentSection(trailer(util), Direction.EAST);

        scene.world().configureCenterOfRotation(truck, util.vector().centerOf(FRONT_AXLE));
        scene.world().configureCenterOfRotation(trailer, util.vector().centerOf(KINGPIN));
        scene.world().moveSection(truck, truckOffset(FIXED_BEND.at(BEFORE_BEND)), 0);
        scene.world().moveSection(trailer, trailerOffset(FIXED_BEND.at(BEFORE_BEND)), 0);

        // slows down to a stop
        drive(scene, FIXED_BEND, truck, trailer, BEFORE_BEND, TRAILER_IN_BEND, progress -> progress * (2 - progress));
        scene.idle(5);
        scene.overlay().showText(80)
            .text("In a bend, the fixed axles of a truck cut the corner")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(truckWheels);
        scene.idle(90);

        scene.overlay().showText(80)
            .text("They get ruts of their own beside the main ones")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(trailerWheels);
        scene.idle(20);
        showFixedAxleRuts(scene);
        scene.idle(70);

        // sets off again
        drive(scene, FIXED_BEND, truck, trailer, TRAILER_IN_BEND, AFTER_BEND, progress -> progress * progress);
        scene.world().hideIndependentSection(truck, null);
        scene.world().hideIndependentSection(trailer, null);
        scene.idle(20);

        scene.overlay().showText(80)
            .text("The longer the truck or trailer, the further it cuts")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(trailerWheels.subtract(0, 0.5, 0));
        scene.idle(90);

        scene.overlay().showText(80)
            .text("Trucks of about the same size share their ruts")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(truckWheels.subtract(0, 0.5, 0));
        scene.idle(90);

        scene.overlay().showText(80)
            .text("The ruts appear when you assemble the truck")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    private static void showFixedAxleRuts(CreateSceneBuilder scene) {
        AABB plate = new AABB(0, 0, 0, PLATE_SIZE, 1, PLATE_SIZE);

        scene.world().modifyBlockEntity(BEND_START, TrackBlockEntity.class, track -> track.getConnections().values()
            .forEach(bend -> FixedAxleLines.showInPonder(bend, List.of(TRUCK_SIZE, TRAILER_SIZE), plate)));
    }

    private static void setUp(CreateSceneBuilder scene) {
        scene.configureBasePlate(0, 0, PLATE_SIZE);
        scene.scaleSceneView(0.5F);
        scene.setSceneOffsetY(-1);
    }

    private static Selection truck(SceneBuildingUtil util) {
        return util.select().fromTo(9, 2, 7, 16, 3, 9).add(util.select().fromTo(12, 4, 7, 16, 5, 9));
    }

    private static Selection trailer(SceneBuildingUtil util) {
        return util.select().fromTo(1, 2, 7, 7, 3, 9).add(util.select().fromTo(8, 4, 7, 10, 4, 9));
    }

    private static void fixRearAxles(CreateSceneBuilder scene) {
        TruckWheelScenes.set(scene, REAR_AXLE, AxleAttributes.DEFAULT.withSteering(false).withDriven(true));
    }

    // the saddle gets a box of its own inside that of the truck
    private static void showTruckGlue(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "truck", new AABB(9, 2, 7, 17, 3.5, 10), 70);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, "cab", new AABB(12, 3.5, 7, 16, 5.5, 10), 70);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, "saddle", new AABB(9, 3, 8, 10, 3.5, 9), 70);
        scene.overlay().showControls(util.vector().of(14, 5.5, 8.5), Pointing.DOWN, 60)
            .withItem(AllItems.SUPER_GLUE.asStack());
    }

    private static void showTrailerGlue(CreateSceneBuilder scene, SceneBuildingUtil util) {
        AABB deck = new AABB(1, 2, 7, 8, 4, 10).move(0, TRAILER_LIFT, 0);
        AABB front = new AABB(8, 4, 7, 11, 4.5, 10).move(0, TRAILER_LIFT, 0);
        AABB kingpin = new AABB(9, 4, 8, 10, 4.5, 9).move(0, TRAILER_LIFT, 0);

        scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE, "trailer", deck, 70);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.BLUE, "trailer front", front, 70);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.WHITE, "kingpin", kingpin, 70);
        scene.overlay().showControls(util.vector().of(4, 4 + TRAILER_LIFT, 8.5), Pointing.DOWN, 60)
            .withItem(AllItems.SUPER_GLUE.asStack());
    }

    private static void driveOff(CreateSceneBuilder scene, SceneBuildingUtil util,
                                 ElementLink<WorldSectionElement> truck, ElementLink<WorldSectionElement> trailer) {
        Vec3 distance = util.vector().of(DRIVE_DISTANCE, 0, 0);

        scene.world().animateTrainStation(DEPOT, false);
        scene.world().moveSection(truck, distance, DRIVE_TICKS);
        scene.world().moveSection(trailer, distance, DRIVE_TICKS);

        for (BlockPos axle : List.of(FRONT_AXLE, REAR_AXLE, TRAILER_AXLE)) {
            scene.world().animateBogey(axle, -DRIVE_DISTANCE, DRIVE_TICKS);
        }

        scene.idle(30);
        scene.world().hideIndependentSection(truck, null);
        scene.idle(25);
        scene.world().hideIndependentSection(trailer, null);
        scene.idle(25);
    }

    // each tick moves and turns both parts on from where the last one left them
    private static void drive(CreateSceneBuilder scene, BendDrive bend, ElementLink<WorldSectionElement> truck,
                              ElementLink<WorldSectionElement> trailer, double from, double to,
                              DoubleUnaryOperator progressAtTime) {
        double lastDistance = from;

        for (int tick = 1; tick <= BEND_TICKS; tick++) {
            double distance = from + (to - from) * progressAtTime.applyAsDouble((double) tick / BEND_TICKS);
            BendDrive.Pose last = bend.at(lastDistance);
            BendDrive.Pose next = bend.at(distance);

            scene.world().moveSection(truck, truckOffset(next).subtract(truckOffset(last)), 1);
            scene.world().rotateSection(truck, 0, next.truckAngle() - last.truckAngle(), 0, 1);
            scene.world().moveSection(trailer, trailerOffset(next).subtract(trailerOffset(last)), 1);
            scene.world().rotateSection(trailer, 0, next.trailerAngle() - last.trailerAngle(), 0, 1);
            rollWheels(scene, distance - lastDistance);
            steer(scene, next);
            scene.idle(1);
            lastDistance = distance;
        }

        // standing still: once more without a change, so the wheels come to rest
        rollWheels(scene, 0);
        steer(scene, bend.at(to));
    }

    private static void rollWheels(CreateSceneBuilder scene, double distance) {
        for (BlockPos axle : List.of(FRONT_AXLE, REAR_AXLE, TRAILER_AXLE)) {
            scene.world().modifyBlockEntity(axle, TruckBogeyBlockEntity.class,
                bogey -> bogey.animate((float) -distance));
        }
    }

    private static void steer(CreateSceneBuilder scene, BendDrive.Pose pose) {
        List<AxlePose> frontWheels = AxlePose.rigid(AxleAttributes.axleOffsets(1), (float) pose.steeringAngle());

        scene.world().modifyBlockEntity(FRONT_AXLE, TruckBogeyBlockEntity.class,
            bogey -> bogey.showPoses(frontWheels));
    }

    private static Vec3 truckOffset(BendDrive.Pose pose) {
        return offset(FRONT_AXLE, pose.front());
    }

    private static Vec3 trailerOffset(BendDrive.Pose pose) {
        return offset(KINGPIN, pose.saddle());
    }

    private static Vec3 offset(BlockPos block, BendDrive.Point point) {
        return new Vec3(point.x() - block.getX() - 0.5, 0, point.z() - block.getZ() - 0.5);
    }

    private static Vec3 saddleInBend() {
        BendDrive.Point saddle = BEND.at(IN_BEND).saddle();

        return new Vec3(saddle.x(), 4.2, saddle.z());
    }
}
