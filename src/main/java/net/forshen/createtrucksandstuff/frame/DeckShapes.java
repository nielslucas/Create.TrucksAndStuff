package net.forshen.createtrucksandstuff.frame;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Outline shapes of the deck pieces, drawn for one facing and turned clockwise (seen from above) for the others. */
final class DeckShapes {
    private DeckShapes() {
    }

    /**
     * The boxes (from x, y, z, to x, y, z in pixels) turned clockwise by the given number of quarter turns, the same way
     * a blockstate's y rotation turns the model.
     */
    static VoxelShape turned(int quarterTurns, double[]... boxes) {
        VoxelShape shape = Shapes.empty();

        for (double[] box : boxes) {
            double fromX = box[0];
            double fromZ = box[2];
            double toX = box[3];
            double toZ = box[5];

            for (int turn = 0; turn < quarterTurns; turn++) {
                double turnedFromX = 16 - toZ;
                double turnedToX = 16 - fromZ;

                fromZ = fromX;
                toZ = toX;
                fromX = turnedFromX;
                toX = turnedToX;
            }

            shape = Shapes.or(shape, Block.box(fromX, box[1], fromZ, toX, box[4], toZ));
        }

        return shape;
    }
}
