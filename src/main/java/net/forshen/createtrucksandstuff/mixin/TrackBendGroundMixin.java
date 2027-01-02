package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import net.createmod.ponder.api.level.PonderLevel;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.ground.client.BendGrooves;
import net.forshen.createtrucksandstuff.track.mesh.RoadBendMeshes;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A road bend is drawn once and kept, and so is its groove in mud. The ground under the bend can change, or load later
 * than the bend, so twice a second this looks whether both still fit. The same goes for the ruts
 * of fixed axles, which come and go with the trucks on the road.
 */
@Mixin(value = TrackBlockEntity.class, remap = false)
public abstract class TrackBendGroundMixin {
    private static final int TICKS_BETWEEN_LOOKS = 10;

    @Inject(method = "invalidate", at = @At("TAIL"))
    private void createTrucksAndStuff$removeGrooves(CallbackInfo callback) {
        BendGrooves.remove((TrackBlockEntity) (Object) this);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void createTrucksAndStuff$followGround(CallbackInfo callback) {
        TrackBlockEntity track = (TrackBlockEntity) (Object) this;
        Level level = track.getLevel();

        // a ponder scene says itself what its bends look like
        if (level == null || !level.isClientSide || level instanceof PonderLevel || !createTrucksAndStuff$isTurn(track, level)) {
            return;
        }

        for (BezierConnection connection : track.getConnections().values()) {
            if (connection.isPrimary() && RoadSlopes.isRoad(connection)) {
                FixedAxleLines.refresh(connection, level);
            }
        }

        BendGrooves.update(track, level);

        for (BezierConnection connection : track.getConnections().values()) {
            if (RoadBendMeshes.isOutdated(connection, level)) {
                VisualizationHelper.queueUpdate(track);

                return;
            }
        }
    }

    /** Not every bend in the same tick. */
    private static boolean createTrucksAndStuff$isTurn(TrackBlockEntity track, Level level) {
        return Math.floorMod(level.getGameTime() + track.getBlockPos().hashCode(), TICKS_BETWEEN_LOOKS) == 0;
    }
}
