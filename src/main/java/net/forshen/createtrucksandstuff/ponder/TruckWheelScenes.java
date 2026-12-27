package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import java.util.List;
import java.util.function.IntFunction;
import java.util.stream.Stream;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.forshen.createtrucksandstuff.bogey.AxleAttributes;
import net.forshen.createtrucksandstuff.bogey.AxleAttributesData;
import net.forshen.createtrucksandstuff.bogey.AxlePose;
import net.forshen.createtrucksandstuff.bogey.TruckBogeyBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

/** What the wrench can change on a truck axle, shown on one axle that stands still while its wheels move. */
final class TruckWheelScenes {
    private static final BlockPos AXLE = new BlockPos(5, 2, 4);
    private static final int MOVE_TICKS = 70;
    private static final float STEERING_ANGLE = 25;
    private static final float TILT_ANGLE = 5;
    private static final float BUMP_HEIGHT = 0.3F;

    private TruckWheelScenes() {
    }

    static void wheels(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        AxleAttributes attributes = AxleAttributes.DEFAULT;
        Vec3 axleTop = util.vector().topOf(AXLE);
        Vec3 wheelSide = util.vector().of(5.5, 1.9, 2.9);

        scene.title("truck/wheels", "Setting the Wheels of a Truck");
        scene.configureBasePlate(1, 0, 9);
        scene.scaleSceneView(0.8F);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().position(AXLE), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(70)
            .text("Right-click an axle with a Wrench to set its wheels")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(axleTop);
        scene.idle(20);
        scene.overlay().showControls(axleTop, Pointing.DOWN, 40).rightClick().withItem(AllItems.WRENCH.asStack());
        scene.idle(60);

        scene.overlay().showText(80)
            .text("One axle can become a row of up to four")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(axleTop);
        scene.idle(10);

        for (int added = 1; added < AxleAttributes.MAX_AXLES; added++) {
            attributes = attributes.stepAxles(1);
            set(scene, attributes);
            scene.idle(20);
        }

        scene.idle(20);
        attributes = attributes.stepAxles(-1);
        set(scene, attributes);
        scene.idle(10);

        scene.overlay().showText(110)
            .text("The tyres can be single or twin, and chunky or round")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(wheelSide);
        scene.idle(30);
        attributes = attributes.withTwinTyres(true);
        set(scene, attributes);
        scene.idle(45);
        attributes = attributes.withRoundTyres(true);
        set(scene, attributes);
        scene.idle(45);
        attributes = attributes.withTwinTyres(false);
        set(scene, attributes);
        scene.idle(10);

        scene.overlay().showText(80)
            .text("Driven axles have a differential, with drive shafts between them")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(axleTop);
        scene.idle(20);
        attributes = attributes.withDriven(true);
        set(scene, attributes);
        scene.idle(70);

        scene.overlay().showText(80)
            .text("Steering axles turn their wheels in a bend...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(wheelSide);
        scene.idle(10);
        drive(scene, TruckWheelScenes::steeringPoses);
        scene.idle(10);
        attributes = attributes.withSteering(false);
        set(scene, attributes);
        scene.overlay().showText(60)
            .text("...and fixed axles keep them straight")
            .placeNearTarget()
            .pointAt(wheelSide);
        drive(scene, TruckWheelScenes::steeringPoses);

        scene.overlay().showText(80)
            .text("With rigid suspension, the whole row tilts as one...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(wheelSide);
        scene.idle(10);
        drive(scene, TruckWheelScenes::rigidPoses);
        scene.idle(10);
        attributes = attributes.withIndependent(true);
        set(scene, attributes);
        scene.overlay().showText(80)
            .text("...and with independent suspension, every axle follows the road by itself")
            .placeNearTarget()
            .pointAt(wheelSide);
        scene.idle(10);
        drive(scene, TruckWheelScenes::independentPoses);
        scene.idle(10);

        scene.overlay().showText(80)
            .text("Set the wheels before you assemble the truck")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    private static void set(CreateSceneBuilder scene, AxleAttributes attributes) {
        set(scene, AXLE, attributes);
    }

    static void set(CreateSceneBuilder scene, BlockPos position, AxleAttributes attributes) {
        scene.world().modifyBlockEntity(position, TruckBogeyBlockEntity.class, axle -> {
            CompoundTag data = axle.getBogeyData();

            AxleAttributesData.write(data, attributes);
            axle.setBogeyData(data);
        });
    }

    // spins the wheels and moves the axles; the last pose is given twice, so they come to rest in it
    private static void drive(CreateSceneBuilder scene, IntFunction<List<AxlePose>> posesAtTick) {
        scene.world().animateBogey(AXLE, 6, MOVE_TICKS);

        for (int tick = 0; tick <= MOVE_TICKS; tick++) {
            List<AxlePose> poses = posesAtTick.apply(tick);

            scene.world().modifyBlockEntity(AXLE, TruckBogeyBlockEntity.class, axle -> axle.showPoses(poses));
            scene.idle(1);
        }

        List<AxlePose> lastPoses = posesAtTick.apply(MOVE_TICKS);

        scene.world().modifyBlockEntity(AXLE, TruckBogeyBlockEntity.class, axle -> axle.showPoses(lastPoses));
    }

    private static List<AxlePose> steeringPoses(int tick) {
        return AxlePose.rigid(AxleAttributes.axleOffsets(3), STEERING_ANGLE * wave(tick, 0));
    }

    // raised by as much as the lowest axle goes down, so no wheel sinks into the road
    private static List<AxlePose> rigidPoses(int tick) {
        float slope = TILT_ANGLE * wave(tick, 0);
        float rise = (float) Math.tan(Math.toRadians(slope));

        return rowOfThree()
            .map(pose -> new AxlePose(pose.forward(),
                pose.forward() * rise + AxleAttributes.AXLE_SPACING * Math.abs(rise), slope, 0))
            .toList();
    }

    // one axle after the other goes over a bump, the front one first: each takes half of the move, the last its end
    private static List<AxlePose> independentPoses(int tick) {
        return rowOfThree()
            .map(pose -> new AxlePose(pose.forward(),
                BUMP_HEIGHT * Math.max(0, wave(tick, (pose.forward() - AxleAttributes.AXLE_SPACING) / 8)), 0, 0))
            .toList();
    }

    private static Stream<AxlePose> rowOfThree() {
        return AxlePose.rigid(AxleAttributes.axleOffsets(3), 0).stream();
    }

    /** Goes from 0 up to 1, down to -1 and back in one move; the shift is a part of that round. */
    private static float wave(int tick, float shift) {
        return (float) Math.sin(2 * Math.PI * ((float) tick / MOVE_TICKS + shift));
    }
}
