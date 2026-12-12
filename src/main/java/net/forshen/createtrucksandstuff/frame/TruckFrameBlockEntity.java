package net.forshen.createtrucksandstuff.frame;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Lets {@link TruckFrameRenderer} draw the drive shaft, which is no part of the block model so that it can spin on a
 * moving truck.
 */
public class TruckFrameBlockEntity extends BlockEntity {
    public TruckFrameBlockEntity(BlockPos position, BlockState state) {
        super(TruckFrames.TRUCK_FRAME_ENTITY.get(), position, state);
    }
}
