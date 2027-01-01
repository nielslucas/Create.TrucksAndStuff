package net.forshen.mixincheck;

import com.simibubi.create.content.contraptions.actors.roller.PaveTask;
import com.simibubi.create.content.contraptions.actors.roller.TrackPaverV2;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackMaterial;
import java.util.List;
import net.createmod.catnip.data.Couple;
import net.forshen.createtrucksandstuff.track.RoadTracks;
import net.forshen.createtrucksandstuff.track.slope.SteppedBezier;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Lets Create's Mechanical Roller work out the ground under a road slope: it has to reach up to every step. */
final class PavingCheck {
    private static final Vec3 UP = new Vec3(0, 1, 0);
    private static final Vec3 EAST = new Vec3(1, 0, 0);
    private static final Vec3 WEST = new Vec3(-1, 0, 0);
    private static final Vec3 NORTH = new Vec3(0, 0, -1);
    /** Rollers side by side, in blocks from the middle of the road. */
    private static final int[] ROLLERS = {-1, 0, 1};

    private PavingCheck() {
    }

    static List<MixinCheck.Result> checkAll() {
        TrackMaterial road = RoadTracks.DIRT_WHEEL_RUTS;

        return List.of(
            result("a slope up", misfits(bend(road, 64, 2, 0, WEST))),
            result("a slope down", misfits(bend(road, 64, -2, 0, WEST))),
            result("a slope below y 0", misfits(bend(road, -40, 3, 0, WEST))),
            result("a slope in a bend", misfits(bend(road, 64, 2, 16, NORTH))),
            new MixinCheck.Result("paving", "Create's own track is left alone",
                bend(TrackMaterial.ANDESITE, 64, 2, 0, WEST) instanceof SteppedBezier rails
                    && rails.createTrucksAndStuff$steppedSlope() == null ? null : "has steps"));
    }

    private static BezierConnection bend(TrackMaterial material, int y, int rise, int aside, Vec3 endAxis) {
        BlockPos first = new BlockPos(100, y, 200);
        BlockPos second = first.offset(16, rise, aside);

        return new BezierConnection(Couple.create(first, second),
            Couple.create(Vec3.atBottomCenterOf(first), Vec3.atBottomCenterOf(second)), Couple.create(EAST, endAxis),
            Couple.create(UP, UP), true, false, material);
    }

    /** What is wrong with the ground, or null when it reaches every step. */
    private static String misfits(BezierConnection bend) {
        SteppedSlope slope = ((SteppedBezier) bend).createTrucksAndStuff$steppedSlope();
        int columns = 0;
        int wrong = 0;
        int slabs = 0;

        for (int roller : ROLLERS) {
            PaveTask task = new PaveTask(roller, roller);

            TrackPaverV2.paveCurve(task, bend, 0, bend.getLength());

            for (Couple<Integer> column : task.keys()) {
                Double road = slope.knownCellHeight(column.getFirst(), column.getSecond());

                if (road == null) {
                    continue;
                }

                float ground = task.get(column);

                columns++;
                slabs += ground != Math.floor(ground) ? 1 : 0;
                wrong += ground + 1 != road ? 1 : 0;
            }
        }

        return columns > 20 && slabs > 0 && wrong == 0 ? null : wrong + " of " + columns + " wrong, " + slabs + " slabs";
    }

    private static MixinCheck.Result result(String where, String error) {
        return new MixinCheck.Result("paving", "the Mechanical Roller reaches every step of " + where, error);
    }
}
