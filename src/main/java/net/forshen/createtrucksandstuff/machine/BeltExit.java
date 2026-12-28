package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Belts that run away from a block take its finished parts along, like behind a Mechanical Saw. */
public final class BeltExit {
    private BeltExit() {
    }

    /** Puts a stack from this block on the belts that run away from it; returns what did not fit. */
    public static ItemStack insert(Level level, BlockPos position, ItemStack stack) {
        ItemStack rest = stack.copy();

        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (rest.isEmpty()) {
                break;
            }

            if (!(level.getBlockEntity(position.relative(side)) instanceof BeltBlockEntity belt) || belt.getSpeed() == 0
                || belt.getMovementFacing() != side) {
                continue;
            }

            DirectBeltInputBehaviour input = BlockEntityBehaviour.get(belt, DirectBeltInputBehaviour.TYPE);

            if (input != null && input.canInsertFromSide(side)) {
                rest = input.handleInsertion(rest, side, false);
            }
        }

        return rest;
    }
}
