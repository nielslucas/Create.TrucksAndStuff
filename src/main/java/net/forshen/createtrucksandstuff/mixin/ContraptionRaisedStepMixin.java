package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import java.util.Queue;
import java.util.Set;
import net.forshen.createtrucksandstuff.frame.RaisedStepLink;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A contraption that takes a Truck Steel Deck Raised Step also takes the raised deck diagonally above it, and the other
 * way round, the way Create keeps the halves of a double chest together.
 */
@Mixin(value = Contraption.class, remap = false)
public abstract class ContraptionRaisedStepMixin {
    @Inject(method = "moveBlock", at = @At("HEAD"))
    private void createTrucksAndStuff$takeRaisedStepPartner(Level world, Direction forcedDirection, Queue<BlockPos> frontier,
        Set<BlockPos> visited, CallbackInfoReturnable<Boolean> callback) {
        BlockPos position = frontier.peek();

        if (position == null || !world.isLoaded(position)) {
            return;
        }

        BlockPos partner = RaisedStepLink.partner(world, position);

        if (partner == null || visited.contains(partner) || frontier.contains(partner)) {
            return;
        }

        frontier.add(partner);
    }
}
