package net.forshen.createtrucksandstuff.machine.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.forshen.createtrucksandstuff.machine.MachineTankBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.core.BlockPos;
import net.neoforged.neoforge.fluids.FluidStack;

/** Draws the fluid in the tank above a machine, as a part of that machine. */
public final class MachineTankRenderer {
    private static final float PIXEL = 1 / 16F;
    // seen from the machine, one block below the tank
    private static final float SIDE = 1.6F * PIXEL;
    private static final float BOTTOM = 17.95F * PIXEL;
    private static final float HEIGHT = 9.85F * PIXEL;

    private MachineTankRenderer() {
    }

    public static void render(SmartBlockEntity machine, float partialTicks, PoseStack poseStack,
                              MultiBufferSource buffer, int light) {
        BlockPos above = machine.getBlockPos().above();

        if (!(machine.getLevel().getBlockEntity(above) instanceof MachineTankBlockEntity tank)) {
            return;
        }

        TankSegment segment = tank.tank().getPrimaryTank();
        FluidStack fluid = segment.getRenderedFluid();
        float level = segment.getFluidLevel().getValue(partialTicks);

        if (fluid.isEmpty() || level <= 0) {
            return;
        }

        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(fluid, SIDE, BOTTOM, SIDE, 1 - SIDE,
            BOTTOM + HEIGHT * level, 1 - SIDE, buffer, poseStack, light, false, true);
    }
}
