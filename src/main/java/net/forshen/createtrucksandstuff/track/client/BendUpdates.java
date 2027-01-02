package net.forshen.createtrucksandstuff.track.client;

import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import dev.engine_room.flywheel.lib.visualization.VisualizationHelper;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.ground.client.BendGrooves;
import net.forshen.createtrucksandstuff.track.mesh.RoadBendMeshes;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/**
 * Looks whether the ruts and grooves of road bends still fit, and makes them anew when not. A new truck changes all bends
 * of its network at once, so they are spread over ticks. Driving does not need them, so nothing waits for it.
 */
public final class BendUpdates {
    private static final long NANOS_PER_TICK = 3_000_000;
    private static final SpreadWork<TrackBlockEntity> WORK = new SpreadWork<>(NANOS_PER_TICK, System::nanoTime);

    private BendUpdates() {
    }

    public static void add(TrackBlockEntity track) {
        WORK.add(track);
    }

    public static void tick(ClientTickEvent.Post event) {
        WORK.tick(BendUpdates::update);
    }

    private static void update(TrackBlockEntity track) {
        Level level = track.getLevel();

        // the player can have left since it was added
        if (track.isRemoved() || level == null || level != Minecraft.getInstance().level) {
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
}
