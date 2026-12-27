package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import net.createmod.catnip.math.VecHelper;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** The filter slot on both sides without a shaft. */
class WaterjetFilterSlot extends ValueBoxTransform.Sided {
    private static final double HEIGHT = 9;
    // just outside the side of the block
    private static final double DEPTH = 15.5;

    @Override
    protected Vec3 getSouthLocation() {
        return VecHelper.voxelSpace(8, HEIGHT, DEPTH);
    }

    @Override
    protected boolean isSideActive(BlockState state, Direction side) {
        return WaterjetBlock.isOpenSide(state, side);
    }
}
