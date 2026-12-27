package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.simibubi.create.infrastructure.ponder.AllCreatePonderScenes;
import com.tterrag.registrate.util.nullness.NonNullSupplier;
import java.util.List;
import net.forshen.createtrucksandstuff.track.RoadTrackBlock;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Create gives every track material its train track ponders. Road track has its own, so it is left out there. */
@Mixin(value = AllCreatePonderScenes.class, remap = false)
public abstract class TrackPonderScenesMixin {
    @ModifyExpressionValue(method = "register", at = @At(value = "INVOKE",
        target = "Lcom/simibubi/create/content/trains/track/TrackMaterial;allBlocks()Ljava/util/List;"))
    private static List<NonNullSupplier<? extends Block>> createTrucksAndStuff$leaveOutRoads(
            List<NonNullSupplier<? extends Block>> tracks) {
        return tracks.stream()
            .filter(track -> !(track.get() instanceof RoadTrackBlock))
            .toList();
    }
}
