package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import net.forshen.createtrucksandstuff.track.mesh.RoadBendMeshes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Flywheel draws a road bend once and keeps it. The ground under the bend can change, or load later than the bend, so
 * twice a second this looks whether it still fits.
 */
@Mixin(value = TrackBlockEntity.class, remap = false)
public abstract class TrackBendGroundMixin {
    private static final int TICKS_BETWEEN_LOOKS = 10;

    @Inject(method = "tick", at = @At("TAIL"))
    private void createTrucksAndStuff$followGround(CallbackInfo callback) {
        TrackBlockEntity track = (TrackBlockEntity) (Object) this;
        Level level = track.getLevel();

        if (level == null || !level.isClientSide || level.getGameTime() % TICKS_BETWEEN_LOOKS != 0) {
            return;
        }

        for (BezierConnection connection : track.getConnections().values()) {
            if (RoadBendMeshes.isOutdated(connection, level)) {
                VisualizationHelper.queueUpdate(track);

                return;
            }
        }
    }
}
