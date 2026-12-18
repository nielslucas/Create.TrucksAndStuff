package net.forshen.createtrucksandstuff.depot;

import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPoint;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** Lets a Mechanical Arm use the depot's schedule slot, like Create's own depot point does for its station. */
public final class TruckDepotArmPointType extends ArmInteractionPointType {
    @Override
    public boolean canCreatePoint(Level level, BlockPos position, BlockState state) {
        return state.is(TruckDepots.TRUCK_DEPOT.get()) || state.is(TruckDepots.INDUSTRIAL_TRUCK_DEPOT.get());
    }

    @Override
    public ArmInteractionPoint createPoint(Level level, BlockPos position, BlockState state) {
        return new AllArmInteractionPointTypes.DepotPoint(this, level, position, state);
    }
}
