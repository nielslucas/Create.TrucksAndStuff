package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.actors.roller.TrackPaverV2;
import com.simibubi.create.content.trains.track.BezierConnection;
import java.util.Map;
import net.createmod.catnip.data.Pair;
import net.forshen.createtrucksandstuff.track.slope.PavedGround;
import net.forshen.createtrucksandstuff.track.slope.SteppedBezier;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import net.minecraft.core.BlockPos;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The ground a Mechanical Roller lays follows the steps of a road slope. */
@Mixin(value = TrackPaverV2.class, remap = false)
public abstract class RollerPaverRoadMixin {
    /** How far below the road Create puts the ground, in blocks. */
    private static final double BELOW_ROAD = 0.9875;

    @ModifyExpressionValue(method = "paveCurve",
        at = @At(value = "INVOKE", target = "Ljava/util/Map$Entry;getValue()Ljava/lang/Object;"))
    private static Object createTrucksAndStuff$followSteps(Object height, @Local(argsOnly = true) BezierConnection bend,
        @Local Map.Entry<Pair<Integer, Integer>, Double> column) {
        SteppedSlope slope = ((SteppedBezier) bend).createTrucksAndStuff$steppedSlope();

        if (slope == null) {
            return height;
        }

        // Create counts from the first end of the bend
        BlockPos origin = bend.bePositions.getFirst();
        double roadY = (Double) height + BELOW_ROAD + origin.getY();
        double blockY = PavedGround.blockHeight(slope, column.getKey().getFirst() + origin.getX(),
            column.getKey().getSecond() + origin.getZ(), roadY);

        return blockY - origin.getY();
    }
}
