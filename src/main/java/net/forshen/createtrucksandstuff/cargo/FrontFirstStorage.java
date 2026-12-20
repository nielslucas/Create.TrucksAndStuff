package net.forshen.createtrucksandstuff.cargo;

import java.util.Comparator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * A carriage's storages in the order its Postbox exchange fills them: front first, so a truck loads from the cab back
 * instead of in Create's arbitrary order. Create builds a train from the station backward along its assembly direction,
 * so the front is the opposite way.
 */
public interface FrontFirstStorage {
    /** Sorts the storages front first when they are next set up; the order then stays when they are saved and read. */
    void createTrucksAndStuff$setAssemblyDirection(Direction assemblyDirection);

    /** Front first, then bottom up, then by position, so the order never depends on how the storages were found. */
    static Comparator<BlockPos> frontFirst(Direction assemblyDirection) {
        Direction front = assemblyDirection.getOpposite();

        return Comparator.<BlockPos>comparingInt(position -> -(position.getX() * front.getStepX()
                + position.getY() * front.getStepY() + position.getZ() * front.getStepZ()))
            .thenComparingInt(BlockPos::getY)
            .thenComparingInt(BlockPos::getX)
            .thenComparingInt(BlockPos::getZ);
    }
}
