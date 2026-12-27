package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The filter slot on the front and the back, on the plate just above the cogwheel. */
class WaterjetFilterSlot extends ValueBoxTransform.Sided {
    private static final double HEIGHT = 12.5;
    private static final double DEPTH = 16.2;

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, HEIGHT, DEPTH);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return WaterjetBlock.isFilterSide(state, side);
    }
}
