package net.forshen.createtrucksandstuff.frame;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.ContraptionMatrices;
import com.simibubi.create.foundation.virtualWorld.VirtualRenderWorld;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/** Draws a truck frame's drive shaft: still in the world, spinning on a moving truck ({@link TruckFrameMovement}). */
public class TruckFrameRenderer implements BlockEntityRenderer<TruckFrameBlockEntity> {
    /** Centre of the shaft in the model (y 5-7 px: just under the rails, at the height of the bogey's drive shafts). */
    private static final float SHAFT_CENTRE_Y = 6f / 16f;

    public TruckFrameRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(TruckFrameBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        BlockState state = blockEntity.getBlockState();

        if (!state.getValue(TruckFrameBlock.DRIVE_SHAFT)) {
            return;
        }

        placeShaft(CachedBuffers.partial(TruckFramePartials.driveShaft(state), state), state, 0)
            .light(packedLight)
            .renderInto(poseStack, bufferSource.getBuffer(RenderType.solid()));
    }

    static void renderInContraption(MovementContext context, VirtualRenderWorld renderWorld,
                                    ContraptionMatrices matrices, MultiBufferSource buffer, float angle) {
        SuperByteBuffer shaft = CachedBuffers.partial(TruckFramePartials.driveShaft(context.state), context.state)
            .transform(matrices.getModel());

        placeShaft(shaft, context.state, angle)
            .light(LevelRenderer.getLightColor(renderWorld, context.localPos))
            .useLevelLight(context.world, matrices.getWorld())
            .renderInto(matrices.getViewProjection(), buffer.getBuffer(RenderType.solid()));
    }

    /** Turns the shaft (modelled along z) along the rails and spins it by the angle around its own centre. */
    private static SuperByteBuffer placeShaft(SuperByteBuffer shaft, BlockState state, float angle) {
        boolean alongX = state.getValue(TruckFrameBlock.AXIS) == Direction.Axis.X;

        return shaft.translate(0.5f, SHAFT_CENTRE_Y, 0.5f)
            .rotateYDegrees(alongX ? 90 : 0)
            .rotateZDegrees(angle)
            .translate(-0.5f, -SHAFT_CENTRE_Y, -0.5f);
    }
}
