package net.forshen.createtrucksandstuff.waterjet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.forshen.createtrucksandstuff.waterjet.WaterjetBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Draws the moving head, the water behind the windows and the jet. The shaft is Flywheel's when that is on. */
public class WaterjetRenderer extends KineticBlockEntityRenderer<WaterjetBlockEntity> {
    private static final float PIXEL = 1 / 16F;
    private static final float WATER_BOTTOM = 5 * PIXEL;
    private static final float WATER_HEIGHT = 8 * PIXEL;
    private static final float JET_RADIUS = PIXEL / 2;
    // the top of a belt or Depot, two blocks below
    private static final float JET_BOTTOM = -1.17F;

    public WaterjetRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRenderOffScreen(WaterjetBlockEntity waterjet) {
        return true;
    }

    @Override
    protected void renderSafe(WaterjetBlockEntity waterjet, float partialTicks, PoseStack poseStack,
                              MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(waterjet, partialTicks, poseStack, buffer, light, overlay);
        FilteringRenderer.renderOnBlockEntity(waterjet, partialTicks, poseStack, buffer, light, overlay);

        Vec3 head = waterjet.headOffset(partialTicks);

        CachedBuffers.partial(WaterjetPartials.HEAD, waterjet.getBlockState())
            .translate(head.x, 0, head.z)
            .light(light)
            .renderInto(poseStack, buffer.getBuffer(RenderType.solid()));

        TankSegment tank = waterjet.tank().getPrimaryTank();
        FluidStack water = tank.getRenderedFluid();

        if (water.isEmpty()) {
            return;
        }

        renderWater(waterjet, water, tank.getFluidLevel().getValue(partialTicks), poseStack, buffer, light);

        if (!waterjet.isCutting()) {
            return;
        }

        float jetX = 0.5F + (float) head.x;
        float jetZ = 0.5F + (float) head.z;

        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(water, jetX - JET_RADIUS, JET_BOTTOM, jetZ - JET_RADIUS,
            jetX + JET_RADIUS, 0, jetZ + JET_RADIUS, buffer, poseStack, light, true, true);
    }

    @Override
    protected BlockState getRenderedBlockState(WaterjetBlockEntity waterjet) {
        return shaft(getRotationAxisOf(waterjet));
    }

    // a thin layer of water behind the windows of both sides, between the wall and the dark back
    private static void renderWater(WaterjetBlockEntity waterjet, FluidStack water, float level, PoseStack poseStack,
                                    MultiBufferSource buffer, int light) {
        float top = WATER_BOTTOM + WATER_HEIGHT * level;

        if (level <= 0) {
            return;
        }

        boolean shaftAlongX = getRotationAxisOf(waterjet) == Direction.Axis.X;

        for (float near : new float[] {1.5F * PIXEL, 13.1F * PIXEL}) {
            float far = near + 1.4F * PIXEL;
            float start = 2 * PIXEL;
            float end = 14 * PIXEL;

            NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(water, shaftAlongX ? start : near, WATER_BOTTOM,
                shaftAlongX ? near : start, shaftAlongX ? end : far, top, shaftAlongX ? far : end, buffer, poseStack,
                light, false, true);
        }
    }
}
