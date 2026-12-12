package net.forshen.createtrucksandstuff.mixin;

import com.simibubi.create.content.trains.track.BezierConnection;
import java.util.List;
import net.createmod.catnip.math.VecHelper;
import net.forshen.createtrucksandstuff.track.mesh.MeshQuad;
import net.forshen.createtrucksandstuff.track.slope.BuiltFrom;
import net.forshen.createtrucksandstuff.track.slope.RoadSlopes;
import net.forshen.createtrucksandstuff.track.slope.SteppedBezier;
import net.forshen.createtrucksandstuff.track.slope.SteppedSlope;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Road slopes drive as steps: every point a train, outline or placement asks of a road bezier that goes up or down
 * gets the stepped height, and the track's up direction stays upright.
 */
@Mixin(value = BezierConnection.class, remap = false)
public abstract class BezierConnectionMixin implements SteppedBezier {
    /**
     * Null until built. Rebuilt when an end or axis vector was replaced: TrackBlockEntityTilt moves the ends of an
     * existing curve in place when it smooths (or undoes smoothing at) the joint of two slopes. Built twice in a
     * race: same result.
     */
    @Unique
    private volatile BuiltFrom<SteppedSlope> createTrucksAndStuff$slope;

    /** Filled by the client's {@code RoadBendMeshes}; nothing else touches it, so no client class is named here. */
    @Unique
    private volatile BuiltFrom<List<MeshQuad>> createTrucksAndStuff$bendMesh;

    /** Filled by the client's {@code RoadBendModels} with a client type; held as an Object so none is named here. */
    @Unique
    private volatile Object createTrucksAndStuff$bendModel;

    @Override
    public @Nullable Object createTrucksAndStuff$bendModel() {
        return createTrucksAndStuff$bendModel;
    }

    @Override
    public void createTrucksAndStuff$bendModel(Object model) {
        createTrucksAndStuff$bendModel = model;
    }

    @Override
    public @Nullable BuiltFrom<List<MeshQuad>> createTrucksAndStuff$bendMesh() {
        return createTrucksAndStuff$bendMesh;
    }

    @Override
    public void createTrucksAndStuff$bendMesh(BuiltFrom<List<MeshQuad>> mesh) {
        createTrucksAndStuff$bendMesh = mesh;
    }

    @Override
    public @Nullable SteppedSlope createTrucksAndStuff$steppedSlope() {
        BezierConnection connection = (BezierConnection) (Object) this;

        // checked every call: the material of a connection can change after it was built
        if (!RoadSlopes.isSteppedSlope(connection)) {
            return null;
        }

        Object[] sources = {
            connection.starts.getFirst(), connection.starts.getSecond(),
            connection.axes.getFirst(), connection.axes.getSecond()
        };
        BuiltFrom<SteppedSlope> slope = createTrucksAndStuff$slope;

        if (slope == null || !slope.isBuiltFrom(sources)) {
            slope = new BuiltFrom<>(RoadSlopes.build(connection), sources);
            createTrucksAndStuff$slope = slope;
        }

        return slope.value;
    }

    @Inject(method = "getPosition", at = @At("RETURN"), cancellable = true)
    private void createTrucksAndStuff$steppedPosition(double t, CallbackInfoReturnable<Vec3> callback) {
        SteppedSlope slope = createTrucksAndStuff$steppedSlope();

        if (slope == null) {
            return;
        }

        Vec3 smooth = callback.getReturnValue();

        callback.setReturnValue(new Vec3(smooth.x, slope.heightAt(t), smooth.z));
    }

    @Inject(method = "getNormal", at = @At("HEAD"), cancellable = true)
    private void createTrucksAndStuff$uprightNormal(double t, CallbackInfoReturnable<Vec3> callback) {
        if (createTrucksAndStuff$steppedSlope() == null) {
            return;
        }

        BezierConnection connection = (BezierConnection) (Object) this;
        Vec3 first = connection.normals.getFirst();
        Vec3 second = connection.normals.getSecond();

        callback.setReturnValue(first.equals(second) ? first : VecHelper.slerp((float) t, first, second));
    }
}
