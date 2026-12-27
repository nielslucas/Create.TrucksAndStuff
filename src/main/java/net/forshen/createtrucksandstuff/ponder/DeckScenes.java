package net.forshen.createtrucksandstuff.ponder;

import com.simibubi.create.AllItems;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import java.util.HashSet;
import java.util.Set;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.PonderPalette;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.createmod.ponder.api.scene.Selection;
import net.forshen.createtrucksandstuff.frame.TruckFlatbedBlock;
import net.forshen.createtrucksandstuff.frame.TruckFrames;
import net.forshen.createtrucksandstuff.frame.TruckSteelDeckCornerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The blocks of a ponder do not react to each other, so the scenes join the decks themselves. */
final class DeckScenes {
    private static final int PLATE_SIZE = 9;
    /** The front of the floor is to the east. */
    private static final int FLOOR_FRONT = 7;
    private static final int FLOOR_BACK = 1;
    private static final int FLOOR_NORTH = 3;
    private static final int FLOOR_MIDDLE = 4;
    private static final int FLOOR_SOUTH = 5;
    private static final int FLOOR_HEIGHT = 3;
    /** The low decks end right before this column and the high decks start right behind it. */
    private static final int STEP_COLUMN = 4;

    private DeckScenes() {
    }

    static void floor(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        ItemStack flatbed = TruckFrames.TRUCK_FLATBED.lightItem().toStack();
        BlockPos firstPiece = util.grid().at(FLOOR_FRONT, FLOOR_HEIGHT, FLOOR_MIDDLE);
        BlockPos northCorner = util.grid().at(FLOOR_FRONT, FLOOR_HEIGHT, FLOOR_NORTH);
        BlockPos southCorner = util.grid().at(FLOOR_FRONT, FLOOR_HEIGHT, FLOOR_SOUTH);
        Vec3 frameTop = util.vector().topOf(firstPiece.below());
        Vec3 openEdge = util.vector().of(FLOOR_FRONT, 3.125, 4.5);
        Vec3 floorSide = util.vector().of(4.5, 3.125, FLOOR_NORTH);
        Set<BlockPos> laid = new HashSet<>();

        scene.title("deck/floor", "Laying a Load Floor");
        scene.configureBasePlate(0, 0, PLATE_SIZE);
        scene.scaleSceneView(0.8F);
        scene.showBasePlate();
        scene.idle(5);
        scene.world().showSection(util.select().layer(1), Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(util.select().layer(2), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(60)
            .text("The load floor of a truck goes on its Truck Frame")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(frameTop);
        scene.idle(10);
        scene.overlay().showControls(frameTop, Pointing.DOWN, 30).rightClick().withItem(flatbed);
        scene.idle(10);
        lay(scene, util, laid, firstPiece);
        scene.idle(50);

        scene.overlay().showText(80)
            .text("Click the edge of the floor with the same block to make it bigger")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(openEdge);
        scene.idle(10);
        scene.overlay().showControls(openEdge.add(0, 0.125, 0), Pointing.DOWN, 40).rightClick().withItem(flatbed);
        scene.idle(10);

        for (int column = FLOOR_FRONT - 1; column >= FLOOR_BACK; column--) {
            lay(scene, util, laid, util.grid().at(column, FLOOR_HEIGHT, FLOOR_MIDDLE));
            scene.idle(5);
        }

        for (int column = FLOOR_FRONT; column >= FLOOR_BACK; column--) {
            lay(scene, util, laid, util.grid().at(column, FLOOR_HEIGHT, FLOOR_NORTH));
            lay(scene, util, laid, util.grid().at(column, FLOOR_HEIGHT, FLOOR_SOUTH));
            scene.idle(4);
        }

        scene.idle(20);
        scene.overlay().showText(60)
            .text("Only the open sides get a side beam")
            .placeNearTarget()
            .pointAt(floorSide);
        scene.idle(70);

        scene.overlay().showText(80)
            .text("The Truck Steel Deck works the same, and both join into one floor")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().of(6, 3.25, 4.5));
        scene.idle(15);

        for (int column = FLOOR_FRONT; column > FLOOR_MIDDLE; column--) {
            scene.world().modifyBlocks(util.select().fromTo(column, FLOOR_HEIGHT, FLOOR_NORTH, column, FLOOR_HEIGHT,
                FLOOR_SOUTH), DeckScenes::asSteelDeck, true);
            scene.idle(8);
        }

        scene.idle(55);
        scene.overlay().showText(80)
            .text("The Truck Steel Deck Corner has its cut side toward the open sides of the floor")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(util.vector().topOf(northCorner.below()).add(0, 0.25, 0));
        scene.idle(15);
        scene.world().setBlock(northCorner, corner(Direction.NORTH), true);
        scene.idle(10);
        scene.world().setBlock(southCorner, corner(Direction.EAST), true);
        scene.idle(65);

        scene.overlay().showText(80)
            .text("Like slabs, all of these can lie in the bottom or the top half of a block")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    static void steps(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        Selection lowDeck = util.select().fromTo(1, 1, 1, 3, 1, 3);
        Selection highDeck = util.select().fromTo(5, 1, 1, 7, 1, 3);
        Selection lowDeckBehind = util.select().fromTo(1, 1, 5, 3, 1, 7);
        Selection raisedDeck = util.select().fromTo(5, 2, 5, 7, 2, 7);
        Vec3 stepMiddle = util.vector().of(4.5, 1.6, 2.5);
        Vec3 aboveSlope = util.vector().of(5.5, 2.1, 2.5);
        Vec3 raisedStepMiddle = util.vector().of(4.5, 1.8, 6.5);

        scene.title("deck/steps", "Floors at Two Heights");
        scene.configureBasePlate(0, 0, PLATE_SIZE);
        scene.scaleSceneView(0.9F);
        joinTowardStep(scene, util, 1, 1, false);
        joinTowardStep(scene, util, 2, 5, false);
        scene.showBasePlate();
        scene.idle(10);
        scene.world().showSection(lowDeck, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(highDeck, Direction.DOWN);
        scene.idle(20);

        scene.overlay().showText(90)
            .text("A Truck Steel Deck Step goes from a floor in the top half of a block to one in the bottom half")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(stepMiddle);
        scene.idle(15);
        scene.overlay().showControls(stepMiddle, Pointing.DOWN, 40)
            .withItem(TruckFrames.TRUCK_STEEL_DECK_STEP.lightItem().toStack());
        scene.idle(10);
        joinTowardStep(scene, util, 1, 1, true);
        scene.world().showSection(util.select().fromTo(STEP_COLUMN, 1, 1, STEP_COLUMN, 1, 3), Direction.DOWN);
        scene.idle(75);

        scene.world().showSection(lowDeckBehind, Direction.DOWN);
        scene.idle(5);
        scene.world().showSection(raisedDeck, Direction.DOWN);
        scene.idle(15);
        scene.overlay().showText(80)
            .text("A Truck Steel Deck Raised Step goes down a whole block")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(raisedStepMiddle);
        scene.idle(15);
        scene.overlay().showControls(raisedStepMiddle, Pointing.DOWN, 40)
            .withItem(TruckFrames.TRUCK_STEEL_DECK_RAISED_STEP.lightItem().toStack());
        scene.idle(10);
        joinTowardStep(scene, util, 2, 5, true);
        scene.world().showSection(util.select().fromTo(STEP_COLUMN, 1, 5, STEP_COLUMN, 1, 7), Direction.DOWN);
        scene.idle(65);

        scene.overlay().showText(80)
            .text("Place them while looking down the slope, or turn them with the Wrench")
            .attachKeyFrame()
            .placeNearTarget()
            .pointAt(stepMiddle);
        scene.idle(15);
        scene.overlay().showLine(PonderPalette.GREEN, aboveSlope, util.vector().of(3, 1.4, 2.5), 60);
        scene.overlay().showControls(aboveSlope, Pointing.DOWN, 50).rightClick()
            .withItem(AllItems.WRENCH.asStack());
        scene.idle(75);

        scene.overlay().showText(80)
            .text("Steps side by side make one wide slope")
            .colored(PonderPalette.BLUE)
            .attachKeyFrame()
            .independent(20);
        scene.idle(90);
        scene.markAsFinished();
    }

    // shows a piece of the floor and joins it with the pieces that already lie there
    private static void lay(CreateSceneBuilder scene, SceneBuildingUtil util, Set<BlockPos> laid, BlockPos piece) {
        laid.add(piece);
        join(scene, laid, piece);

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (laid.contains(piece.relative(side))) {
                join(scene, laid, piece.relative(side));
            }
        }

        scene.world().showSection(util.select().position(piece), Direction.DOWN);
    }

    private static void join(CreateSceneBuilder scene, Set<BlockPos> laid, BlockPos piece) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            boolean joined = laid.contains(piece.relative(side));

            scene.world().modifyBlock(piece, state -> state.setValue(PipeBlock.PROPERTY_BY_DIRECTION.get(side), joined),
                false);
        }
    }

    private static BlockState asSteelDeck(BlockState flatbed) {
        return TruckFrames.TRUCK_STEEL_DECK.light().get().withPropertiesOf(flatbed);
    }

    private static BlockState corner(Direction facing) {
        return TruckFrames.TRUCK_STEEL_DECK_CORNER.light().get().defaultBlockState()
            .setValue(TruckSteelDeckCornerBlock.FACING, facing);
    }

    // the low deck is always on the plate; without a step between them both decks have a side beam there
    private static void joinTowardStep(CreateSceneBuilder scene, SceneBuildingUtil util, int highDeckHeight,
                                       int firstRow, boolean joined) {
        Selection lowEdge = util.select().fromTo(STEP_COLUMN - 1, 1, firstRow, STEP_COLUMN - 1, 1, firstRow + 2);
        Selection highEdge = util.select().fromTo(STEP_COLUMN + 1, highDeckHeight, firstRow, STEP_COLUMN + 1,
            highDeckHeight, firstRow + 2);

        scene.world().modifyBlocks(lowEdge, state -> state.setValue(TruckFlatbedBlock.EAST, joined), false);
        scene.world().modifyBlocks(highEdge, state -> state.setValue(TruckFlatbedBlock.WEST, joined), false);
    }
}
