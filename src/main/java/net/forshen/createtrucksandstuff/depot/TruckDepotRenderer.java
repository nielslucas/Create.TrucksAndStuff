package net.forshen.createtrucksandstuff.depot;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.station.StationBlock;
import com.simibubi.create.content.trains.station.StationBlockEntity;
import com.simibubi.create.content.trains.station.StationRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Create's station renderer (schedule on the depot, track overlay, assembly overlay) plus the depot's track side: the
 * closed garage door, the barrier post and its arm. The flag is left out because {@link TruckDepotBlockEntity} never
 * resolves a flag angle. The barrier follows the station flag: it lifts in assembly mode and while a truck stands at
 * the depot; the lamp is on in assembly mode only.
 */
public final class TruckDepotRenderer extends StationRenderer {
    /** The arm's hinge on the barrier post, in the model drawn facing south (x 15, y 9, z 16.5 px). */
    private static final float HINGE_X = 15f / 16f;
    private static final float HINGE_Y = 9f / 16f;
    private static final float HINGE_Z = 16.5f / 16f;

    public TruckDepotRenderer(BlockEntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    protected void renderSafe(StationBlockEntity blockEntity, float partialTicks, PoseStack poseStack,
                              MultiBufferSource buffer, int light, int overlay) {
        super.renderSafe(blockEntity, partialTicks, poseStack, buffer, light, overlay);

        BlockState state = blockEntity.getBlockState();
        BlockPos offset = blockEntity.edgePoint.getGlobalPosition().subtract(blockEntity.getBlockPos());
        DoorFacing facing = DoorFacing.towards(offset.getX(), offset.getZ());
        float armAngle = DoorFacing.armAngleDegrees(blockEntity.flag.getValue(partialTicks));
        VertexConsumer consumer = buffer.getBuffer(RenderType.cutoutMipped());

        place(TruckDepotPartials.door(state), state, facing).light(light).renderInto(poseStack, consumer);
        place(TruckDepotPartials.boom(state), state, facing)
            .translate(HINGE_X, HINGE_Y, HINGE_Z)
            .rotateZDegrees(armAngle)
            .translate(-HINGE_X, -HINGE_Y, -HINGE_Z)
            .light(light)
            .renderInto(poseStack, consumer);

        if (!state.getValue(StationBlock.ASSEMBLING)) {
            return;
        }

        place(TruckDepotPartials.lamp(state), state, facing).light(LightTexture.FULL_BRIGHT).renderInto(poseStack, consumer);
    }

    /** The partial (modelled facing south) turned around the block's centre to the track side. */
    private static SuperByteBuffer place(PartialModel partial, BlockState state, DoorFacing facing) {
        return CachedBuffers.partial(partial, state)
            .center()
            .rotateYDegrees(facing.yRotDegrees())
            .uncenter();
    }
}
