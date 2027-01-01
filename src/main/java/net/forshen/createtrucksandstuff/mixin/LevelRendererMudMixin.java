package net.forshen.createtrucksandstuff.mixin;

import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.client.MudModel;
import net.forshen.createtrucksandstuff.track.RoadTrackBlock;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A changed block only has the blocks right beside it drawn again. The grooves in mud follow road and mud a little
 * further away.
 */
@Mixin(LevelRenderer.class)
public abstract class LevelRendererMudMixin {
    private static final int REACH = MudModel.ROAD_REACH + 1;

    @Shadow
    public abstract void setBlocksDirty(int minX, int minY, int minZ, int maxX, int maxY, int maxZ);

    @Inject(method = "setBlockDirty(Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/block/state/BlockState;)V",
        at = @At("TAIL"))
    private void createTrucksAndStuff$redrawGrooves(BlockPos position, BlockState before, BlockState after,
        CallbackInfo callback) {
        if (!createTrucksAndStuff$shapesGrooves(before) && !createTrucksAndStuff$shapesGrooves(after)) {
            return;
        }

        setBlocksDirty(position.getX() - REACH, position.getY(), position.getZ() - REACH, position.getX() + REACH,
            position.getY(), position.getZ() + REACH);
    }

    private static boolean createTrucksAndStuff$shapesGrooves(BlockState state) {
        return RoadGround.isSinking(state) || state.getBlock() instanceof RoadTrackBlock;
    }
}
