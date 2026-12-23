package net.forshen.createtrucksandstuff.part;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** A block that grows into a row when a player clicks it with the same part in hand, see {@link PartPlacementHelper}. */
public interface ExtendablePart {
    /** The sides the row may grow to, the first choice first; hit is where the player points at the block. */
    List<Direction> growSides(BlockState state, BlockPos position, Vec3 hit);

    /** Whether the row of the clicked block runs on through the other block. */
    boolean inRow(BlockState clicked, BlockState other);

    /** The new block, still in its default state, turned like the clicked one and joined to what stands around it. */
    BlockState grownState(BlockState placed, BlockState clicked, BlockGetter level, BlockPos position);
}
