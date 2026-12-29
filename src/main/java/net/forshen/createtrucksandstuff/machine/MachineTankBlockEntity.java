package net.forshen.createtrucksandstuff.machine;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

/** Holds the fluid of a machine, and only that fluid. */
public class MachineTankBlockEntity extends SmartBlockEntity {
    private SmartFluidTankBehaviour tank;

    public MachineTankBlockEntity(BlockEntityType<?> type, BlockPos position, BlockState state) {
        super(type, position, state);
    }

    public static void registerCapabilities(RegisterCapabilitiesEvent event,
                                            BlockEntityType<MachineTankBlockEntity> type) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, type, (tank, side) -> tank.tank.getCapability());
    }

    /** As much as one Fluid Tank, so that nothing is lost when one becomes the other. */
    public static int capacity() {
        return FluidTankBlockEntity.getCapacityMultiplier();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        TagKey<Fluid> fluid = ((MachineTankBlock) getBlockState().getBlock()).fluid;

        tank = SmartFluidTankBehaviour.single(this, capacity());
        tank.getPrimaryHandler().setValidator(stack -> stack.is(fluid));
        behaviours.add(tank);
    }

    public SmartFluidTankBehaviour tank() {
        return tank;
    }
}
