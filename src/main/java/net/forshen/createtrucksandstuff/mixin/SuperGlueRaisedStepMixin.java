package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.simibubi.create.content.contraptions.glue.SuperGlueSelectionHelper;
import java.util.List;
import java.util.Set;
import net.forshen.createtrucksandstuff.frame.RaisedStepLink;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Super glue's selection counts a Truck Steel Deck Raised Step and the raised deck diagonally above it as connected,
 * so one glue box over both no longer reports "Selected blocks must be connected".
 */
@Mixin(value = SuperGlueSelectionHelper.class, remap = false)
public abstract class SuperGlueRaisedStepMixin {
    // locals of searchGlueGroup: List 0 is the frontier, Set 0 the visited positions, AABB 0 the selection box
    @ModifyExpressionValue(method = "searchGlueGroup", at = @At(value = "INVOKE", target = "Ljava/util/List;remove(I)Ljava/lang/Object;"))
    private static Object createTrucksAndStuff$reachRaisedStepPartner(Object current, @Local(argsOnly = true) Level level,
        @Local(ordinal = 0) List<BlockPos> frontier, @Local(ordinal = 0) Set<BlockPos> visited, @Local AABB box) {
        BlockPos partner = RaisedStepLink.partner(level, (BlockPos) current);

        if (partner == null || !box.contains(Vec3.atCenterOf(partner)) || !visited.add(partner)) {
            return current;
        }

        frontier.add(partner);

        return current;
    }
}
