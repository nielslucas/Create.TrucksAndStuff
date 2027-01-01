package net.forshen.createtrucksandstuff.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.simibubi.create.content.trains.track.BezierConnection;
import com.simibubi.create.content.trains.track.TrackBlockEntity;
import com.simibubi.create.content.trains.track.TrackVisual;
import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.lib.model.EmptyModel;
import dev.engine_room.flywheel.lib.visual.AbstractVisual;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.forshen.createtrucksandstuff.fixedaxle.client.FixedAxleLines;
import net.forshen.createtrucksandstuff.track.mesh.RoadBendModels;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws every road bend of a track block entity as its own mesh, one instance per primary road connection. Create's
 * rail and tie slots of those connections are hidden (see SegmentAnglesMixin); girders stay Create's.
 */
@Mixin(value = TrackVisual.class, remap = false)
public abstract class TrackVisualMixin extends AbstractVisual {
    @Shadow
    @Final
    protected TrackBlockEntity blockEntity;

    @Shadow
    @Final
    protected BlockPos visualPos;

    @Unique
    private final List<TransformedInstance> createTrucksAndStuff$bends = new ArrayList<>();

    /** Never called: only there so this class can extend AbstractVisual and reach its members. */
    private TrackVisualMixin(VisualizationContext context, Level level, float partialTick) {
        super(context, level, partialTick);
    }

    @Inject(method = "collectConnections", at = @At("TAIL"))
    private void createTrucksAndStuff$createBends(CallbackInfo callback) {
        for (BezierConnection connection : blockEntity.getConnections().values()) {
            if (!connection.isPrimary() || !RoadSlopes.isRoad(connection)) {
                continue;
            }

            Model model = RoadBendModels.of(connection, level);

            if (model == EmptyModel.INSTANCE) {
                continue;
            }

            TransformedInstance instance = instancerProvider()
                    .instancer(InstanceTypes.TRANSFORMED, model)
                    .createInstance();

            // the mesh is relative to the first end of the connection, which is this block entity for a primary one
            instance.translate(visualPos.getX(), visualPos.getY(), visualPos.getZ()).setChanged();
            createTrucksAndStuff$bends.add(instance);
        }
    }

    /** Flywheel only lights the sections it is told about, and the ruts of fixed axles reach past the bend. */
    @ModifyReturnValue(method = "collectLightSections", at = @At("RETURN"))
    private LongSet createTrucksAndStuff$lightFixedAxleRuts(LongSet sections) {
        LongSet lit = new LongOpenHashSet(sections);

        for (BezierConnection connection : blockEntity.getConnections().values()) {
            FixedAxleLines.of(connection).addSections(lit);
        }

        return lit;
    }

    @Inject(method = "_delete", at = @At("TAIL"))
    private void createTrucksAndStuff$deleteBends(CallbackInfo callback) {
        createTrucksAndStuff$bends.forEach(TransformedInstance::delete);
        createTrucksAndStuff$bends.clear();
    }

    @Inject(method = "collectCrumblingInstances", at = @At("TAIL"))
    private void createTrucksAndStuff$crumbleBends(Consumer<Instance> consumer, CallbackInfo callback) {
        createTrucksAndStuff$bends.forEach(consumer);
    }
}
