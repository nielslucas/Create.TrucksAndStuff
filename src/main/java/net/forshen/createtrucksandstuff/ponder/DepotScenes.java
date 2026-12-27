package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.ParrotElement;
import net.createmod.ponder.api.element.ParrotPose.FacePointOfInterestPose;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.forshen.createtrucksandstuff.engine.EngineSwitch;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** What a depot does for trucks that drive on a schedule. Both scenes use the structure of {@link TruckScenes}. */
final class DepotScenes {
    private static final AABB ENGINE = new AABB(11, 2, 5, 13, 4, 8);
    private static final int ARRIVE_DISTANCE = 4;
    private static final int ARRIVE_TICKS = 25;

    private DepotScenes() {
    }

    static void schedule(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        ItemStack scheduleItem = AllItems.SCHEDULE.asStack();
        Vec3 depotTop = util.vector().topOf(TruckScenes.DEPOT);
        Vec3 cabSide = util.vector().of(9.5, 4, 5);
        Vec3 cabTop = util.vector().of(9.5, 5.5, 6.5);
        Vec3 plateTop = util.vector().topOf(8, 0, 2);
        AABB stop = new AABB(TruckScenes.DEPOT_ROAD).setMaxY(1.25);
        AABB approach = new AABB(4, 1, 6, 12, 1.25, 7);

        scene.title("truck/schedule", "Trucks on a Schedule");
        TruckScenes.setUp(scene, util);
        scene.world().showSection(util.select().position(TruckScenes.DEPOT), Direction.DOWN);
        scene.idle(5);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);
        ElementLink<ParrotElement> driver = seatDriver(scene, util);

        scene.idle(15);
        scene.world().animateTrainStation(TruckScenes.DEPOT, true);
        scene.idle(10);
        scene.overlay().showText(80)
            .text("With a Schedule, trucks drive by themselves from one Truck Depot to the next")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(cabSide);
        scene.idle(90);

        scene.overlay().showText(80)
            .text("Right-click with the Schedule in hand to fill in the names of the Depots")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(plateTop);
        scene.overlay().showControls(plateTop, Pointing.RIGHT, 70).rightClick().withItem(scheduleItem);
        scene.idle(90);

        scene.overlay().showText(80)
            .text("Any mob in the seat at the steering wheel can drive, and so can a Blaze Burner in its place")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(cabSide);
        scene.idle(90);

        scene.overlay().showText(60)
            .text("Give the Schedule to the driver")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(cabSide);
        scene.idle(10);
        scene.overlay().showControls(cabTop, Pointing.DOWN, 40).rightClick().withItem(scheduleItem);
        scene.idle(15);
        scene.special().conductorBirb(driver, true);
        scene.idle(45);
        TruckScenes.driveOff(scene, util, truck, driver);

        scene.overlay().showText(80)
            .text("A truck can only drive up to a Depot in the direction shown on the road")
            .colored(PonderPalette.RED)
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(TruckScenes.DEPOT_ROAD.below()));
        scene.idle(10);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, stop, stop, 70);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, approach, new AABB(4, 1, 6, 4, 1.25, 7), 1);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, approach, approach, 70);
        scene.idle(80);

        ElementLink<EntityElement> dropped = scene.world().createItemEntity(depotTop.add(0, 1.5, 0), Vec3.ZERO,
            scheduleItem);

        scene.idle(12);
        scene.world().modifyEntity(dropped, Entity::discard);
        scene.world().createItemOnBeltLike(TruckScenes.DEPOT, Direction.DOWN, scheduleItem);
        scene.overlay().showText(80)
            .text("You can also drop a Schedule on the Depot itself, or bring it there with a belt")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(90);

        ElementLink<WorldSectionElement> nextTruck = showTruck(scene, util);
        ElementLink<ParrotElement> nextDriver = seatDriver(scene, util);

        arrive(scene, util, nextTruck, nextDriver);
        scene.overlay().showLine(PonderPalette.GREEN, depotTop, cabSide, 40);
        scene.effects().indicateSuccess(TruckScenes.DEPOT);
        scene.special().conductorBirb(nextDriver, true);
        scene.idle(10);
        scene.overlay().showText(80)
            .text("Every truck that stops there gets a copy, and the Schedule stays on the Depot")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(90);
        TruckScenes.driveOff(scene, util, nextTruck, nextDriver);
        scene.markAsFinished();
    }

    static void engine(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 depotTop = util.vector().topOf(TruckScenes.DEPOT);
        Vec3 engineSide = util.vector().of(12, 3.5, 5);

        scene.title("truck/engine", "The Engine of a Waiting Truck");
        TruckScenes.setUp(scene, util);
        scene.world().showSection(util.select().position(TruckScenes.DEPOT), Direction.DOWN);
        scene.idle(10);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);
        ElementLink<ParrotElement> driver = seatDriver(scene, util);

        scene.special().conductorBirb(driver, true);
        arrive(scene, util, truck, driver);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, ENGINE, ENGINE, 80);
        scene.overlay().showText(80)
            .text("While a truck on a schedule waits at a Truck Depot, its engine keeps running")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(engineSide);
        scene.idle(90);

        scene.overlay().showText(90)
            .text("Open the Depot to choose if the engine should keep running or switch off")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(depotTop);
        scene.idle(15);
        scene.overlay().showControls(depotTop, Pointing.DOWN, 25).rightClick();
        scene.idle(35);
        scene.overlay().showControls(depotTop, Pointing.DOWN, 35).scroll();
        scene.idle(20);
        scene.effects().indicateSuccess(TruckScenes.DEPOT);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, ENGINE, ENGINE, 40);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("When the engine is off, the truck starts it first and then drives away")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(engineSide);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.RED, ENGINE, ENGINE, 40);
        scene.idle(40);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, ENGINE, ENGINE, EngineSwitch.WARM_UP_TICKS);
        scene.idle(EngineSwitch.WARM_UP_TICKS);
        TruckScenes.driveOff(scene, util, truck, driver);

        scene.overlay().showText(90)
            .text("If you drive a truck yourself, its engine goes off when you let go of the steering wheel")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(100);
        scene.markAsFinished();
    }

    private static ElementLink<WorldSectionElement> showTruck(CreateSceneBuilder scene, SceneBuildingUtil util) {
        return scene.world().showIndependentSection(util.select().fromTo(5, 2, 5, 12, 5, 7), Direction.DOWN);
    }

    // looks ahead, over the front of the truck
    private static ElementLink<ParrotElement> seatDriver(CreateSceneBuilder scene, SceneBuildingUtil util) {
        ElementLink<ParrotElement> driver = scene.special()
            .createBirb(util.vector().centerOf(TruckScenes.SEAT), FacePointOfInterestPose::new);

        scene.special().movePointOfInterest(util.grid().at(TruckScenes.DRIVE_DISTANCE, 3, 6));

        return driver;
    }

    // a truck that was just shown drives the last bit to the depot
    private static void arrive(CreateSceneBuilder scene, SceneBuildingUtil util,
                               ElementLink<WorldSectionElement> truck, ElementLink<ParrotElement> driver) {
        Vec3 distance = util.vector().of(ARRIVE_DISTANCE, 0, 0);

        scene.world().moveSection(truck, distance.reverse(), 0);
        scene.special().moveParrot(driver, distance.reverse(), 0);
        scene.idle(20);
        scene.world().moveSection(truck, distance, ARRIVE_TICKS);
        scene.world().animateBogey(TruckScenes.FRONT_AXLE, -ARRIVE_DISTANCE, ARRIVE_TICKS);
        scene.world().animateBogey(TruckScenes.REAR_AXLE, -ARRIVE_DISTANCE, ARRIVE_TICKS);
        scene.special().moveParrot(driver, distance, ARRIVE_TICKS);
        scene.idle(ARRIVE_TICKS);
        scene.world().animateTrainStation(TruckScenes.DEPOT, true);
        scene.idle(15);
    }
}
