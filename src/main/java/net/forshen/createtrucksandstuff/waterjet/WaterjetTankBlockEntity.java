package net.forshen.createtrucksandstuff.waterjet;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Holds nothing itself: Create's pipes and pumps only look for a tank where there is a block entity. */
public class WaterjetTankBlockEntity extends BlockEntity {
    public WaterjetTankBlockEntity(BlockPos position, BlockState state) {
        super(Waterjets.WATERJET_TANK_ENTITY.get(), position, state);
    }
}
