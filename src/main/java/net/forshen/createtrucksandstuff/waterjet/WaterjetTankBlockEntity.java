package net.forshen.createtrucksandstuff.waterjet;

import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;

public class WaterjetTankBlockEntity extends SmartBlockEntity {
    private SmartFluidTankBehaviour tank;

    public WaterjetTankBlockEntity(BlockPos position, BlockState state) {
        super(Waterjets.WATERJET_TANK_ENTITY.get(), position, state);
    }

    static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, Waterjets.WATERJET_TANK_ENTITY.get(),
            (tank, side) -> tank.tank.getCapability());
    }

    /** As much as one Fluid Tank, so that nothing is lost when one becomes the other. */
    static int capacity() {
        return FluidTankBlockEntity.getCapacityMultiplier();
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
        tank = SmartFluidTankBehaviour.single(this, capacity());
        tank.getPrimaryHandler().setValidator(fluid -> fluid.is(FluidTags.WATER));
        behaviours.add(tank);
    }

    public SmartFluidTankBehaviour tank() {
        return tank;
    }
}
