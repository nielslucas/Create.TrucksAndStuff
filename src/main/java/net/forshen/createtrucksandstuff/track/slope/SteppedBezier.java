package net.forshen.createtrucksandstuff.track.slope;

import java.util.List;
import net.forshen.createtrucksandstuff.track.mesh.MeshQuad;
import org.jetbrains.annotations.Nullable;

/** Added to Create's {@code BezierConnection} by a mixin: the stepped profile of a road slope and the cached mesh. */
public interface SteppedBezier {
    /** Null when the connection is not road track or its two ends are at the same height. */
    @Nullable
    SteppedSlope createTrucksAndStuff$steppedSlope();

    /** The mesh last stored with {@link #createTrucksAndStuff$bendMesh(BuiltFrom)}; null until then. Plain storage only. */
    @Nullable
    BuiltFrom<List<MeshQuad>> createTrucksAndStuff$bendMesh();

    void createTrucksAndStuff$bendMesh(BuiltFrom<List<MeshQuad>> mesh);

    /** The model last stored with {@link #createTrucksAndStuff$bendModel(Object)}; null until then. Plain storage only. */
    @Nullable
    Object createTrucksAndStuff$bendModel();

    void createTrucksAndStuff$bendModel(Object model);
}
