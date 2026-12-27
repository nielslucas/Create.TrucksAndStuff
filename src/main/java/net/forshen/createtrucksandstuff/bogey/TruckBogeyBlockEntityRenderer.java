package net.forshen.createtrucksandstuff.bogey;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.trains.bogey.BogeyBlockEntityRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/** Create's bogey renderer, with the axles in the poses that a ponder gave them. */
public final class TruckBogeyBlockEntityRenderer extends BogeyBlockEntityRenderer<TruckBogeyBlockEntity> {
    public TruckBogeyBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(TruckBogeyBlockEntity bogey, float partialTicks, PoseStack poseStack,
                              MultiBufferSource buffer, int light, int overlay) {
        TruckSteering.offer(0);
        TruckSteering.offerAxles(bogey.shownPoses(partialTicks));
        super.renderSafe(bogey, partialTicks, poseStack, buffer, light, overlay);
    }
}
