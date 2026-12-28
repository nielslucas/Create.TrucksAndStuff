package net.forshen.createtrucksandstuff.welder.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import net.createmod.catnip.animation.AnimationTickHolder;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.forshen.createtrucksandstuff.machine.client.MachineTankRenderer;
import net.forshen.createtrucksandstuff.welder.WelderBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/** Draws the moving torch, the arc and the lava in the tank. The cogwheel is Flywheel's when that is on. */
public class WelderRenderer extends KineticBlockEntityRenderer<WelderBlockEntity> {
    // the arc flickers: it is out one in so many ticks
    private static final int FLICKER_TICKS = 3;

    public WelderRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRenderOffScreen(WelderBlockEntity welder) {
        return true;
    }

    @Override
    protected void renderSafe(WelderBlockEntity welder, float partialTicks, PoseStack poseStack,
                              MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(welder, partialTicks, poseStack, buffer, light, overlay);
        MachineTankRenderer.render(welder, partialTicks, poseStack, buffer, light);

        double drop = welder.torchDrop(partialTicks);

        CachedBuffers.partial(WelderPartials.TORCH, welder.getBlockState())
            .translate(0, -drop, 0)
            .light(light)
            .renderInto(poseStack, buffer.getBuffer(RenderType.solid()));

        if (!welder.isHeadDown(partialTicks) || AnimationTickHolder.getTicks() % FLICKER_TICKS == 0) {
            return;
        }

        CachedBuffers.partial(WelderPartials.ARC, welder.getBlockState())
            .translate(0, -drop, 0)
            .disableDiffuse()
            .light(LightTexture.FULL_BRIGHT)
            .renderInto(poseStack, buffer.getBuffer(RenderType.solid()));
    }

    @Override
    protected SuperByteBuffer getRotatedModel(WelderBlockEntity welder, BlockState state) {
        return CachedBuffers.partial(AllPartialModels.SHAFTLESS_COGWHEEL, state);
    }
}
