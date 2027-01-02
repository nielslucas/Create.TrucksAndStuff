package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.ground.client.BendGrooves;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;

/**
 * What the kinds of ground do under a road. The structures with a straight road share one layout: the road goes east from one
 * kind of ground onto the other, with a truck at its start and slabs of both beside it. So do those with a bend and a slope.
 * The texts stay in the scenes themselves, because they are numbered by the scene they are in.
 */
final class GroundScenes {
    private static final int ROAD_REST_TICKS = 25;
    private static final int ROAD_SINK_TICKS = 40;
    /** In blocks: below the bottom of the grooves. */
    private static final double BELOW_DEEP_TRACKS = 0.5;
    private static final double BELOW_SHALLOW_TRACKS = 0.25;
    private static final int FLAT_BEND_HEIGHT = 7;
    private static final int FLAT_SLOPE_HEIGHT = 9;
    private static final BlockPos REAR_AXLE = new BlockPos(1, 2, 7);
    private static final BlockPos FRONT_AXLE = new BlockPos(6, 2, 7);
    private static final double REAR_AXLE_X = 1.5;
    private static final double DRIVE_DISTANCE = 7;
    private static final int DRIVE_TICKS = 60;
    private static final int SINK_TICKS = 15;
    private static final int LEAVE_TICKS = 40;
    private static final double LEAVE_DISTANCE = 10;
    private static final SinkingDrive SOFT_TO_DEEP = new SinkingDrive(8, 0.5, 0.75, 5);
    private static final SinkingDrive DIRT_TO_GRASS = new SinkingDrive(8, 0.125, 0.125, 5);

    private GroundScenes() {
    }

    static void mud(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 softSide = util.vector().of(4, 1, 5.5);
        Vec3 deepSide = util.vector().of(11, 1, 5.5);

        scene.title("ground/mud", "Driving through Mud");
        showGround(scene);

        ElementLink<WorldSectionElement> road = showRoad(scene, util);

        scene.overlay().showText(100)
            .text("A road presses its tracks into mud")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(15);
        sinkRoad(scene, road, road(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);

        sink(scene, truck, SOFT_TO_DEEP);
        scene.overlay().showText(60)
            .text("Trucks sink into Soft Mud...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(70);
        driveAcross(scene, truck, SOFT_TO_DEEP);
        scene.overlay().showText(70)
            .text("...and even deeper into Deep Mud")
            .placeNearTarget()
            .pointAt(deepSide);
        scene.idle(80);
        leave(scene, truck);

        showSlabs(scene, util);
        scene.overlay().showText(80)
            .text("Mud Slabs work the same, but are only half a block deep")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(4.5, 1.5, 2));
        scene.idle(90);
        scene.markAsFinished();
    }

    static void sand(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 softSide = util.vector().of(4, 1, 5.5);
        Vec3 deepSide = util.vector().of(11, 1, 5.5);

        scene.title("ground/sand", "Driving through Loose Sand");
        showGround(scene);

        ElementLink<WorldSectionElement> road = showRoad(scene, util);

        scene.overlay().showText(100)
            .text("A road presses its tracks into loose sand")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(15);
        sinkRoad(scene, road, road(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);

        sink(scene, truck, SOFT_TO_DEEP);
        scene.overlay().showText(60)
            .text("Trucks sink into Soft Sand...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(70);
        driveAcross(scene, truck, SOFT_TO_DEEP);
        scene.overlay().showText(70)
            .text("...and even deeper into Deep Sand")
            .placeNearTarget()
            .pointAt(deepSide);
        scene.idle(80);
        leave(scene, truck);

        showSlabs(scene, util);
        scene.overlay().showText(80)
            .text("Sand Slabs work the same, but are only half a block deep")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(4.5, 1.5, 2));
        scene.idle(90);
        scene.markAsFinished();
    }

    static void snow(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 softSide = util.vector().of(4, 1, 5.5);
        Vec3 deepSide = util.vector().of(11, 1, 5.5);

        scene.title("ground/snow", "Driving through Snow");
        showGround(scene);

        ElementLink<WorldSectionElement> road = showRoad(scene, util);

        scene.overlay().showText(100)
            .text("A road presses its tracks into loose snow")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(15);
        sinkRoad(scene, road, road(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);

        sink(scene, truck, SOFT_TO_DEEP);
        scene.overlay().showText(60)
            .text("Trucks sink into Soft Snow...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(softSide);
        scene.idle(70);
        driveAcross(scene, truck, SOFT_TO_DEEP);
        scene.overlay().showText(70)
            .text("...and even deeper into Deep Snow")
            .placeNearTarget()
            .pointAt(deepSide);
        scene.idle(80);
        leave(scene, truck);

        showSlabs(scene, util);
        scene.overlay().showText(80)
            .text("Snow Slabs work the same, but are only half a block deep")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(4.5, 1.5, 2));
        scene.idle(90);
        scene.markAsFinished();
    }

    static void dirt(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Vec3 dirtSide = util.vector().of(4, 1, 5.5);

        scene.title("ground/dirt", "Driving over Soft Dirt");
        showGround(scene);

        ElementLink<WorldSectionElement> road = showRoad(scene, util);

        scene.overlay().showText(100)
            .text("A road presses shallow tracks into Soft Dirt and Soft Grass")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(dirtSide);
        scene.idle(15);
        sinkRoad(scene, road, road(util), BELOW_SHALLOW_TRACKS);
        scene.idle(50);

        ElementLink<WorldSectionElement> truck = showTruck(scene, util);

        scene.overlay().showText(90)
            .text("Trucks sink to the bottom of the tracks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(dirtSide);
        scene.idle(15);
        sink(scene, truck, DIRT_TO_GRASS);
        driveAcross(scene, truck, DIRT_TO_GRASS);
        scene.idle(10);
        leave(scene, truck);

        showSlabs(scene, util);
        scene.overlay().showText(70)
            .text("The slabs work the same")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(4.5, 1.5, 2));
        scene.idle(80);
        scene.markAsFinished();
    }

    static void mudBends(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);

        scene.title("ground/mud_bends", "Bends and Slopes in Mud");
        setUpBends(scene);

        ElementLink<WorldSectionElement> bend = showFlat(scene, flatBend(util), FLAT_BEND_HEIGHT);

        scene.overlay().showText(100)
            .text("Bends press their tracks into mud too")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(10, 1, 5));
        scene.idle(15);
        sinkRoad(scene, bend, bend(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        scene.world().showSection(hill(util), Direction.DOWN);
        scene.idle(25);

        ElementLink<WorldSectionElement> slope = showFlat(scene, flatSlope(util), FLAT_SLOPE_HEIGHT);

        scene.overlay().showText(100)
            .text("On a slope, every step gets its tracks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(7, 2, 12));
        scene.idle(15);
        sinkRoad(scene, slope, slope(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("Build the slope out of mud and Mud Slabs")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(8.5, 1.5, 12));
        scene.idle(90);
        scene.markAsFinished();
    }

    static void sandBends(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);

        scene.title("ground/sand_bends", "Bends and Slopes in Loose Sand");
        setUpBends(scene);

        ElementLink<WorldSectionElement> bend = showFlat(scene, flatBend(util), FLAT_BEND_HEIGHT);

        scene.overlay().showText(100)
            .text("Bends press their tracks into loose sand too")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(10, 1, 5));
        scene.idle(15);
        sinkRoad(scene, bend, bend(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        scene.world().showSection(hill(util), Direction.DOWN);
        scene.idle(25);

        ElementLink<WorldSectionElement> slope = showFlat(scene, flatSlope(util), FLAT_SLOPE_HEIGHT);

        scene.overlay().showText(100)
            .text("On a slope, every step gets its tracks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(7, 2, 12));
        scene.idle(15);
        sinkRoad(scene, slope, slope(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("Build the slope out of loose sand and Sand Slabs")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(8.5, 1.5, 12));
        scene.idle(90);
        scene.markAsFinished();
    }

    static void snowBends(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);

        scene.title("ground/snow_bends", "Bends and Slopes in Snow");
        setUpBends(scene);

        ElementLink<WorldSectionElement> bend = showFlat(scene, flatBend(util), FLAT_BEND_HEIGHT);

        scene.overlay().showText(100)
            .text("Bends press their tracks into loose snow too")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(10, 1, 5));
        scene.idle(15);
        sinkRoad(scene, bend, bend(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        scene.world().showSection(hill(util), Direction.DOWN);
        scene.idle(25);

        ElementLink<WorldSectionElement> slope = showFlat(scene, flatSlope(util), FLAT_SLOPE_HEIGHT);

        scene.overlay().showText(100)
            .text("On a slope, every step gets its tracks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(7, 2, 12));
        scene.idle(15);
        sinkRoad(scene, slope, slope(util), BELOW_DEEP_TRACKS);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("Build the slope out of loose snow and Snow Slabs")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(8.5, 1.5, 12));
        scene.idle(90);
        scene.markAsFinished();
    }

    static void dirtBends(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);

        scene.title("ground/dirt_bends", "Bends and Slopes on Soft Dirt");
        setUpBends(scene);

        ElementLink<WorldSectionElement> bend = showFlat(scene, flatBend(util), FLAT_BEND_HEIGHT);

        scene.overlay().showText(100)
            .text("Bends press shallow tracks too")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(10, 1, 5));
        scene.idle(15);
        sinkRoad(scene, bend, bend(util), BELOW_SHALLOW_TRACKS);
        scene.idle(50);

        scene.world().showSection(hill(util), Direction.DOWN);
        scene.idle(25);

        ElementLink<WorldSectionElement> slope = showFlat(scene, flatSlope(util), FLAT_SLOPE_HEIGHT);

        scene.overlay().showText(100)
            .text("On a slope, every step gets its tracks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(7, 2, 12));
        scene.idle(15);
        sinkRoad(scene, slope, slope(util), BELOW_SHALLOW_TRACKS);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("Build the slope out of Soft Dirt, Soft Grass and their slabs")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(8.5, 1.5, 12));
        scene.idle(90);
        scene.markAsFinished();
    }

    /** The roads of a bend scene are in its structure twice: on the ground, and high above it, where they stay flat. */
    private static void setUpBends(CreateSceneBuilder scene) {
        scene.configureBasePlate(0, 0, 17);
        scene.scaleSceneView(0.5F);
        scene.setSceneOffsetY(-1);

        for (int height : new int[] {1, FLAT_BEND_HEIGHT}) {
            RoadScenes.curve(scene, new BlockPos(4, height, 2), Direction.EAST, new BlockPos(12, height, 10),
                Direction.NORTH);
        }

        for (int height : new int[] {1, FLAT_SLOPE_HEIGHT}) {
            RoadScenes.curve(scene, new BlockPos(2, height + 2, 14), Direction.EAST, new BlockPos(11, height, 14),
                Direction.WEST);
        }

        scene.showBasePlate();
        scene.idle(30);
    }

    private static ElementLink<WorldSectionElement> showFlat(CreateSceneBuilder scene, Selection road, int height) {
        ElementLink<WorldSectionElement> flatRoad = scene.world().showIndependentSection(road, Direction.DOWN);

        scene.world().moveSection(flatRoad, new Vec3(0, 1 - height, 0), 0);
        scene.idle(15 + ROAD_REST_TICKS);

        return flatRoad;
    }

    private static Selection bend(SceneBuildingUtil util) {
        return util.select().fromTo(0, 1, 2, 12, 1, 10);
    }

    private static Selection flatBend(SceneBuildingUtil util) {
        return util.select().fromTo(0, FLAT_BEND_HEIGHT, 2, 12, FLAT_BEND_HEIGHT, 10);
    }

    private static Selection slope(SceneBuildingUtil util) {
        return util.select().fromTo(11, 1, 14, 16, 1, 14).add(util.select().fromTo(0, 3, 14, 2, 3, 14));
    }

    private static Selection flatSlope(SceneBuildingUtil util) {
        return util.select().fromTo(0, FLAT_SLOPE_HEIGHT, 14, 16, FLAT_SLOPE_HEIGHT + 2, 14);
    }

    private static Selection hill(SceneBuildingUtil util) {
        return util.select().fromTo(0, 1, 12, 8, 2, 16);
    }

    private static void showGround(CreateSceneBuilder scene) {
        scene.configureBasePlate(0, 0, 15);
        scene.scaleSceneView(0.55F);
        scene.setSceneOffsetY(-1);
        scene.showBasePlate();
        scene.idle(30);
    }

    /** Apart from the ground, so it lies flat on top of it: only together do they get tracks. */
    private static ElementLink<WorldSectionElement> showRoad(CreateSceneBuilder scene, SceneBuildingUtil util) {
        ElementLink<WorldSectionElement> road = scene.world().showIndependentSection(road(util), Direction.DOWN);

        scene.idle(15 + ROAD_REST_TICKS);

        return road;
    }

    /** The ground gets its tracks at once, still covered by the flat road, which then goes down into them. */
    private static void sinkRoad(CreateSceneBuilder scene, ElementLink<WorldSectionElement> flatRoad,
                                 Selection road, double depth) {
        scene.addInstruction(ponder -> {
            for (BlockPos position : road) {
                if (ponder.getWorld().getBlockEntity(position) instanceof TrackBlockEntity track) {
                    BendGrooves.pressInPonder(track, ponder.getWorld());
                }
            }

            ponder.getBaseWorldSection().add(road);
        });
        scene.idle(1);
        scene.world().moveSection(flatRoad, new Vec3(0, -depth, 0), ROAD_SINK_TICKS);
        scene.idle(ROAD_SINK_TICKS);
        scene.world().hideIndependentSection(flatRoad, null);
    }

    private static Selection road(SceneBuildingUtil util) {
        return util.select().fromTo(0, 1, 7, 14, 1, 7);
    }

    private static ElementLink<WorldSectionElement> showTruck(CreateSceneBuilder scene, SceneBuildingUtil util) {
        ElementLink<WorldSectionElement> truck =
            scene.world().showIndependentSection(util.select().fromTo(0, 2, 6, 7, 5, 8), Direction.DOWN);

        scene.world().configureCenterOfRotation(truck, util.vector().centerOf(REAR_AXLE));
        scene.idle(20);

        return truck;
    }

    private static void sink(CreateSceneBuilder scene, ElementLink<WorldSectionElement> truck,
                             SinkingDrive ground) {
        scene.world().moveSection(truck, new Vec3(0, -ground.rearDepth(REAR_AXLE_X), 0), SINK_TICKS);
        scene.idle(SINK_TICKS + 5);
    }

    private static void driveAcross(CreateSceneBuilder scene, ElementLink<WorldSectionElement> truck,
                                    SinkingDrive ground) {
        double step = DRIVE_DISTANCE / DRIVE_TICKS;

        rollWheels(scene, DRIVE_DISTANCE, DRIVE_TICKS);

        for (int tick = 0; tick < DRIVE_TICKS; tick++) {
            double from = REAR_AXLE_X + tick * step;
            double to = from + step;
            double down = ground.rearDepth(to) - ground.rearDepth(from);

            scene.world().moveSection(truck, new Vec3(step, -down, 0), 1);
            scene.world().rotateSection(truck, 0, 0, ground.tilt(to) - ground.tilt(from), 1);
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
}
