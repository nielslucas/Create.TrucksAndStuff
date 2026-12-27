package net.forshen.createtrucksandstuff.waterjet.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.platform.NeoForgeCatnipServices;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.forshen.createtrucksandstuff.waterjet.WaterjetBlockEntity;
import net.forshen.createtrucksandstuff.waterjet.WaterjetTankBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/** Draws the moving head, the water in the tank and the jet. The cogwheel is Flywheel's when that is on. */
public class WaterjetRenderer extends KineticBlockEntityRenderer<WaterjetBlockEntity> {
    private static final float PIXEL = 1 / 16F;
    // the tank is the block above, drawn from here
    private static final float WATER_SIDE = 1.6F * PIXEL;
    private static final float WATER_BOTTOM = 17.95F * PIXEL;
    private static final float WATER_HEIGHT = 9.85F * PIXEL;
    private static final FluidStack JET = new FluidStack(Fluids.WATER, 1);
    private static final float JET_RADIUS = 0.4F * PIXEL;
    // the end of the tip at rest
    private static final float TIP = -5 * PIXEL;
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

        renderPart(WaterjetPartials.CARRIAGE, new Vec3(head.x, 0, head.z), waterjet, poseStack, buffer, light);
        renderPart(WaterjetPartials.NOZZLE, head, waterjet, poseStack, buffer, light);

        BlockPos above = waterjet.getBlockPos().above();

        if (waterjet.getLevel().getBlockEntity(above) instanceof WaterjetTankBlockEntity tank) {
            renderWater(tank.tank().getPrimaryTank(), partialTicks, poseStack, buffer, light);
        }

        if (!waterjet.isJetOn(partialTicks)) {
            return;
        }

        float jetX = 0.5F + (float) head.x;
        float jetZ = 0.5F + (float) head.z;

        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(JET, jetX - JET_RADIUS, JET_BOTTOM, jetZ - JET_RADIUS,
            jetX + JET_RADIUS, TIP + (float) head.y, jetZ + JET_RADIUS, buffer, poseStack, light, true, true);
    }

    @Override
    protected SuperByteBuffer getRotatedModel(WaterjetBlockEntity waterjet, BlockState state) {
        return CachedBuffers.partial(AllPartialModels.SHAFTLESS_COGWHEEL, state);
    }

    private static void renderWater(TankSegment tank, float partialTicks, PoseStack poseStack, MultiBufferSource buffer,
                                    int light) {
        FluidStack water = tank.getRenderedFluid();
        float level = tank.getFluidLevel().getValue(partialTicks);

        if (water.isEmpty() || level <= 0) {
            return;
        }

        NeoForgeCatnipServices.FLUID_RENDERER.renderFluidBox(water, WATER_SIDE, WATER_BOTTOM, WATER_SIDE,
            1 - WATER_SIDE, WATER_BOTTOM + WATER_HEIGHT * level, 1 - WATER_SIDE, buffer, poseStack, light, false, true);
    }

    private static void renderPart(PartialModel part, Vec3 offset, WaterjetBlockEntity waterjet, PoseStack poseStack,
                                   MultiBufferSource buffer, int light) {
        CachedBuffers.partial(part, waterjet.getBlockState())
            .translate(offset.x, offset.y, offset.z)
            .light(light)
            .renderInto(poseStack, buffer.getBuffer(RenderType.solid()));
    }
}
