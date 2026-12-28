package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The filter slot on the plate in the middle of every side, just below the top. */
class MachineTableFilterSlot extends ValueBoxTransform.Sided {
    private static final double HEIGHT = 11;
    private static final double DEPTH = 16.2;

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, HEIGHT, DEPTH);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return side.getAxis().isHorizontal();
    }
}
