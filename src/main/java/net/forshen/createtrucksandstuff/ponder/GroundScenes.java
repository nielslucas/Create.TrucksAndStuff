package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.phys.Vec3;

/**
 * What the kinds of ground do under a road. Every structure has the same layout: a road to the east from soft onto deep
 * ground, a truck at its start and slabs of both beside it. The texts stay in the scenes themselves, because they are
 * numbered by the scene they are in.
 */
final class GroundScenes {
    private static final BlockPos REAR_AXLE = new BlockPos(1, 2, 7);
    private static final BlockPos FRONT_AXLE = new BlockPos(6, 2, 7);
    private static final double REAR_AXLE_X = 1.5;
    private static final double DRIVE_DISTANCE = 7;
    private static final int DRIVE_TICKS = 60;
    private static final int SINK_TICKS = 15;
    private static final int LEAVE_TICKS = 40;
    private static final double LEAVE_DISTANCE = 10;
    private static final SinkingDrive INTO_DEEP_GROUND = new SinkingDrive(8, 0.5, 0.75, 5);

    private GroundScenes() {
    }

    static void mud(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 softSide = util.vector().of(4, 1, 5.5);
        Vec3 deepSide = util.vector().of(11, 1, 5.5);

        scene.title("ground/mud", "Driving through Mud");
        showGround(scene);
        showRoad(scene, util);
        scene.overlay().showText(70)
            .text("A road presses its tracks into mud")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(80);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);

        sink(scene, truck);
        scene.overlay().showText(60)
            .text("Trucks sink into Soft Mud...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(70);
        driveIntoDeepGround(scene, truck);
        scene.overlay().showText(70)
            .text("...and even deeper into Deep Mud")
            .placeNearTarget()
            .pointAt(deepSide);
        scene.idle(80);
        leave(scene, truck);

        ElementLink<EntityElement> softSheep = sheep(scene, util.vector().of(4.5, 0.5, 7.5));
        ElementLink<EntityElement> deepSheep = sheep(scene, util.vector().of(10.5, 0, 7.5));

        scene.idle(10);
        scene.overlay().showText(70)
            .text("Players and animals sink into it too")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(deepSide);
        scene.idle(80);

        scene.world().modifyEntity(softSheep, Entity::discard);
        scene.world().modifyEntity(deepSheep, Entity::discard);
        showSlabs(scene, util);
        sheep(scene, util.vector().of(4.5, 1.25, 2.5));
        sheep(scene, util.vector().of(10.5, 1, 2.5));
        scene.idle(10);
        scene.overlay().showText(80)
            .text("Mud Slabs work the same, but are only half a block deep")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(4.5, 1.5, 2));
        scene.idle(90);
        scene.markAsFinished();
    }

    private static void showGround(CreateSceneBuilder scene) {
        scene.configureBasePlate(0, 0, 15);
        scene.scaleSceneView(0.55F);
        scene.setSceneOffsetY(-1);
        scene.showBasePlate();
        scene.idle(20);
    }

    /** Ponder draws the tracks in the ground once the road is part of the same section, so when it has landed. */
    private static void showRoad(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.world().showSection(util.select().fromTo(0, 1, 7, 14, 1, 7), Direction.DOWN);
        scene.idle(20);
    }

    private static ElementLink<WorldSectionElement> showTruck(CreateSceneBuilder scene, SceneBuildingUtil util) {
        ElementLink<WorldSectionElement> truck =
            scene.world().showIndependentSection(util.select().fromTo(0, 2, 6, 7, 5, 8), Direction.DOWN);

        scene.world().configureCenterOfRotation(truck, util.vector().centerOf(REAR_AXLE));
        scene.idle(20);

        return truck;
    }

    private static void sink(CreateSceneBuilder scene, ElementLink<WorldSectionElement> truck) {
        scene.world().moveSection(truck, new Vec3(0, -INTO_DEEP_GROUND.rearDepth(REAR_AXLE_X), 0), SINK_TICKS);
        scene.idle(SINK_TICKS + 5);
    }

    private static void driveIntoDeepGround(CreateSceneBuilder scene, ElementLink<WorldSectionElement> truck) {
        double step = DRIVE_DISTANCE / DRIVE_TICKS;

        rollWheels(scene, DRIVE_DISTANCE, DRIVE_TICKS);

        for (int tick = 0; tick < DRIVE_TICKS; tick++) {
            double from = REAR_AXLE_X + tick * step;
            double to = from + step;
            double down = INTO_DEEP_GROUND.rearDepth(to) - INTO_DEEP_GROUND.rearDepth(from);

            scene.world().moveSection(truck, new Vec3(step, -down, 0), 1);
            scene.world().rotateSection(truck, 0, 0, INTO_DEEP_GROUND.tilt(to) - INTO_DEEP_GROUND.tilt(from), 1);
            scene.idle(1);
        }

        scene.idle(5);
    }

    private static void leave(CreateSceneBuilder scene, ElementLink<WorldSectionElement> truck) {
        scene.world().moveSection(truck, new Vec3(LEAVE_DISTANCE, 0, 0), LEAVE_TICKS);
        rollWheels(scene, LEAVE_DISTANCE, LEAVE_TICKS);
        scene.idle(5);
        scene.world().hideIndependentSection(truck, null);
        scene.idle(25);
    }

    private static void rollWheels(CreateSceneBuilder scene, double distance, int ticks) {
        scene.world().animateBogey(FRONT_AXLE, (float) -distance, ticks);
        scene.world().animateBogey(REAR_AXLE, (float) -distance, ticks);
    }

    private static void showSlabs(CreateSceneBuilder scene, SceneBuildingUtil util) {
        scene.world().showSection(util.select().fromTo(3, 1, 2, 11, 1, 2), Direction.DOWN);
        scene.idle(20);
    }

    /** Animals do not move in a ponder, so it is put down as deep as it would sink. */
    private static ElementLink<EntityElement> sheep(CreateSceneBuilder scene, Vec3 feet) {
        return scene.world().createEntity(level -> {
            Sheep sheep = new Sheep(EntityType.SHEEP, level);

            sheep.setPos(feet);
            sheep.setOldPosAndRot();
            sheep.setYRot(180);
            sheep.yRotO = 180;
            sheep.setYHeadRot(180);
            sheep.yHeadRotO = 180;
            sheep.setYBodyRot(180);
            sheep.yBodyRotO = 180;

            return sheep;
        });
    }
}
