package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.WorldSectionElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A curve belongs to the road piece at its first end: it shows up together with that piece. */
final class RoadScenes {
    private static final Vec3 UP = new Vec3(0, 1, 0);

    private RoadScenes() {
    }

    static void laying(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        ItemStack road = RoadTracks.DIRT_WHEEL_RUTS_ITEM.toStack();
        Vec3 rowStart = util.vector().topOf(13, 0, 7);
        Vec3 rowEnd = util.vector().topOf(1, 0, 7);
        Vec3 bendStart = util.vector().topOf(12, 0, 2);
        Vec3 bendEnd = util.vector().topOf(2, 0, 12);

        scene.title("road/laying", "Laying a Road");
        scene.configureBasePlate(0, 0, 15);
        scene.scaleSceneView(0.5F);
        curve(scene, util.grid().at(4, 1, 12), Direction.EAST, util.grid().at(12, 1, 4), Direction.SOUTH);
        curve(scene, util.grid().at(2, 2, 12), Direction.EAST, util.grid().at(12, 2, 2), Direction.SOUTH);
        scene.showBasePlate();
        scene.idle(10);

        scene.world().showSection(util.select().position(13, 1, 7), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(60)
            .text("Wheel ruts make a road for trucks")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(rowStart);
        scene.idle(70);

        scene.overlay().showText(60)
            .text("To lay a longer stretch, click a piece of road...")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(rowStart);
        scene.idle(20);
        scene.overlay().showControls(rowStart, Pointing.DOWN, 40).rightClick().withItem(road);
        scene.idle(10);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, road,
            new AABB(13, 1, 6, 14, 1.25, 9), 100);
        scene.idle(40);
        scene.overlay().showText(60)
            .text("...and then the spot where it should end")
            .placeNearTarget()
            .pointAt(rowEnd);
        scene.idle(20);
        scene.overlay().showControls(rowEnd, Pointing.DOWN, 40).rightClick().withItem(road);
        scene.idle(10);
        scene.overlay().chaseBoundingBoxOutline(PonderPalette.GREEN, road,
            new AABB(1, 1, 6, 14, 1.25, 9), 40);
        scene.world().showSection(util.select().fromTo(1, 1, 7, 12, 1, 7), Direction.WEST);
        scene.idle(60);

        scene.world().hideSection(util.select().fromTo(1, 1, 7, 13, 1, 7), Direction.UP);
        scene.idle(20);
        scene.world().showSection(util.select().position(12, 1, 2), Direction.DOWN);
        scene.idle(10);
        scene.overlay().showText(80)
            .text("Click a spot to the side and the road makes a bend")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(bendEnd);
        scene.idle(10);
        scene.overlay().showControls(bendStart, Pointing.DOWN, 25).rightClick().withItem(road);
        scene.idle(30);
        scene.overlay().showControls(bendEnd, Pointing.DOWN, 25).rightClick().withItem(road);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(12, 1, 3, 12, 1, 4), Direction.DOWN);
        scene.world().showSection(util.select().fromTo(2, 1, 12, 4, 1, 12), Direction.DOWN);
        scene.idle(60);

        scene.world().hideSection(util.select().fromTo(12, 1, 3, 12, 1, 4), Direction.UP);
        scene.world().hideSection(util.select().fromTo(2, 1, 12, 4, 1, 12), Direction.UP);
        scene.idle(20);
        scene.overlay().showText(80)
            .text("Hold the sprint key to get the widest bend that fits")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(bendEnd);
        scene.idle(10);
        scene.overlay().showControls(bendStart, Pointing.DOWN, 25).rightClick().withItem(road);
        scene.idle(30);
        scene.overlay().showControls(bendEnd, Pointing.DOWN, 35).rightClick().withItem(road).whileCTRL();
        scene.idle(10);

        ElementLink<WorldSectionElement> widestBend =
            scene.world().showIndependentSection(util.select().position(2, 2, 12), Direction.DOWN);

        scene.world().moveSection(widestBend, util.vector().of(0, -1, 0), 0);
        scene.idle(60);
        scene.overlay().showText(80)
            .text("Trucks only drive on roads, and trains only on train tracks")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    static void slope(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        ItemStack road = RoadTracks.DIRT_WHEEL_RUTS_ITEM.toStack();
        BlockPos bottom = util.grid().at(11, 1, 6);
        BlockPos top = util.grid().at(2, 3, 6);
        Vec3 bottomSpot = util.vector().topOf(bottom.below());
        Vec3 topSpot = util.vector().topOf(top.below());
        Vec3 slopeSide = util.vector().of(7, 1.75, 5);

        scene.title("road/slope", "Taking a Road up a Hill");
        scene.configureBasePlate(0, 0, 13);
        scene.scaleSceneView(0.6F);
        curve(scene, top, Direction.EAST, bottom, Direction.WEST);
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(0, 1, 4, 3, 2, 8), Direction.DOWN);
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(11, 1, 6, 12, 1, 6), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(90)
            .text("To go up a hill, click the road at the bottom and then a spot at the top")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(topSpot);
        scene.idle(30);
        scene.overlay().showControls(bottomSpot, Pointing.DOWN, 25).rightClick().withItem(road);
        scene.idle(30);
        scene.overlay().showControls(topSpot, Pointing.DOWN, 35).rightClick().withItem(road).whileCTRL();
        scene.idle(10);
        scene.world().showSection(util.select().fromTo(0, 3, 6, 2, 3, 6), Direction.DOWN);
        scene.idle(40);
        scene.overlay().showText(70)
            .text("The sprint key makes the slope as gentle as the space allows")
            .placeNearTarget()
            .pointAt(slopeSide);
        scene.idle(80);

        scene.overlay().showText(70)
            .text("The road climbs in steps, to lie on blocks and slabs")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(slopeSide);
        scene.idle(80);

        scene.overlay().showText(80)
            .text("Fill the ground below it with blocks and slabs")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(slopeSide);
        scene.overlay().showControls(slopeSide, Pointing.RIGHT, 60).withItem(RoadGround.GRASS_SLAB_ITEM.toStack());
        scene.idle(10);

        for (int column = 8; column >= 4; column--) {
            scene.world().showSection(util.select().fromTo(column, 1, 5, column, 2, 7), Direction.SOUTH);
            scene.idle(5);
        }

        scene.idle(55);
        scene.overlay().showText(80)
            .text("The higher the hill, the longer the slope has to be")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    // like Create places it: from the edge of the first piece to the edge of the last, each heading into the curve
    private static void curve(CreateSceneBuilder scene, BlockPos first, Direction fromFirst, BlockPos last,
                              Direction fromLast) {
        BezierConnection connection = new BezierConnection(
            Couple.create(first, last),
            Couple.create(edge(first, fromFirst), edge(last, fromLast)),
            Couple.create(Vec3.atLowerCornerOf(fromFirst.getNormal()), Vec3.atLowerCornerOf(fromLast.getNormal())),
            Couple.create(UP, UP), true, false, RoadTracks.DIRT_WHEEL_RUTS);

        scene.world().modifyBlockEntity(first, TrackBlockEntity.class,
            track -> track.getConnections().put(connection.getKey(), connection));
    }

    private static Vec3 edge(BlockPos position, Direction side) {
        return Vec3.atBottomCenterOf(position)
            .add(Vec3.atLowerCornerOf(side.getNormal()).scale(0.5));
    }
}
