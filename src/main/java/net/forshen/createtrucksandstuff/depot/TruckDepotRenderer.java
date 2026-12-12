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
 * Create's station renderer (schedule on the depot, track overlay, assembly overlay) plus the garage door. The flag
 * is left out because {@link TruckDepotBlockEntity} never resolves a flag angle. The door follows the station flag:
 * it rolls up in assembly mode and while a truck stands at the depot; the lamp is on in assembly mode only.
 */
public final class TruckDepotRenderer extends StationRenderer {
    /** Top edge of the door opening in the model (y 14 px): the door rolls up towards it. */
    private static final float DOOR_TOP = 14f / 16f;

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
        float closed = 1f - DoorFacing.doorOpenness(blockEntity.flag.getValue(partialTicks));
        VertexConsumer consumer = buffer.getBuffer(RenderType.cutoutMipped());

        place(TruckDepotPartials.OPENING, state, facing).light(light).renderInto(poseStack, consumer);

        if (state.getValue(StationBlock.ASSEMBLING)) {
            place(TruckDepotPartials.LAMP, state, facing).light(LightTexture.FULL_BRIGHT).renderInto(poseStack, consumer);
        }

        if (closed <= 0f) {
            return;
        }

        place(TruckDepotPartials.DOOR, state, facing)
            .translate(0, DOOR_TOP, 0)
            .scale(1, closed, 1)
            .translate(0, -DOOR_TOP, 0)
            .light(light)
            .renderInto(poseStack, consumer);
    }

    /** The partial (modelled facing south) turned around the block's centre to the door side. */
    private static SuperByteBuffer place(PartialModel partial, BlockState state, DoorFacing facing) {
        return CachedBuffers.partial(partial, state)
            .center()
            .rotateYDegrees(facing.yRotDegrees())
            .uncenter();
    }
}
