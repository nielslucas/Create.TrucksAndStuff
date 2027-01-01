package net.forshen.createtrucksandstuff.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackRenderer;
import net.forshen.createtrucksandstuff.track.mesh.MeshQuad;
import net.forshen.createtrucksandstuff.track.mesh.MeshVertex;
import net.forshen.createtrucksandstuff.track.mesh.RoadBendMeshes;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Without Flywheel, Create draws a track block entity through this renderer. Every rail and tie of a road bend is hidden
 * (see SegmentAnglesMixin), so the bend's own mesh is written here instead; girders stay Create's.
 */
@Mixin(value = TrackRenderer.class, remap = false)
public abstract class TrackRendererMixin {
    @Inject(method = "renderBezierTurn", at = @At("TAIL"))
    private static void createTrucksAndStuff$renderBend(
            Level level, BezierConnection connection, PoseStack poseStack, VertexConsumer buffer, CallbackInfo callback) {
        if (!connection.isPrimary() || !RoadSlopes.isRoad(connection)) {
            return;
        }

        // the mesh is relative to the first end of the connection, which is where the pose stack stands for a primary one
        PoseStack.Pose pose = poseStack.last();
        BlockPos.MutableBlockPos cell = new BlockPos.MutableBlockPos();
        int light = 0;
        boolean hasLight = false;

        for (MeshQuad quad : RoadBendMeshes.of(connection, level)) {
            // neighbouring quads mostly share a block column, so the light is looked up again only when the cell changes
            boolean sameCell = cell.getX() == quad.cellX() && cell.getY() == quad.cellY() && cell.getZ() == quad.cellZ();

            if (!hasLight || !sameCell) {
                cell.set(quad.cellX(), quad.cellY(), quad.cellZ());
                light = LevelRenderer.getLightColor(level, cell);
                hasLight = true;
            }

            createTrucksAndStuff$vertex(buffer, pose, quad, quad.a(), light);
            createTrucksAndStuff$vertex(buffer, pose, quad, quad.b(), light);
            createTrucksAndStuff$vertex(buffer, pose, quad, quad.c(), light);
            createTrucksAndStuff$vertex(buffer, pose, quad, quad.d(), light);
        }
    }

    private static void createTrucksAndStuff$vertex(
            VertexConsumer buffer, PoseStack.Pose pose, MeshQuad quad, MeshVertex vertex, int light) {
        buffer.addVertex(pose, (float) vertex.x(), (float) vertex.y(), (float) vertex.z())
                .setColor(255, 255, 255, 255)
                .setUv((float) vertex.u(), (float) vertex.v())
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(light)
                .setNormal(pose, quad.normalX(), quad.normalY(), quad.normalZ());
    }
}
