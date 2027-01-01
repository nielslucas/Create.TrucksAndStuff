package net.forshen.createtrucksandstuff.track.mesh;

import com.simibubi.create.content.trains.track.BezierConnection;
import dev.engine_room.flywheel.api.material.CardinalLightingMode;
import dev.engine_room.flywheel.api.material.Material;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.material.LightShaders;
import dev.engine_room.flywheel.lib.material.Materials;
import dev.engine_room.flywheel.lib.material.SimpleMaterial;
import dev.engine_room.flywheel.lib.memory.MemoryBlock;
import dev.engine_room.flywheel.lib.model.EmptyModel;
import dev.engine_room.flywheel.lib.model.SimpleQuadMesh;
import dev.engine_room.flywheel.lib.model.SingleMeshModel;
import dev.engine_room.flywheel.lib.vertex.FullVertexView;
import java.util.List;
import net.forshen.createtrucksandstuff.track.slope.SteppedBezier;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.level.Level;

/**
 * The Flywheel model of a road bend's mesh, kept on the connection next to the mesh so rebuilding a visual reuses it.
 * Client only.
 */
public final class RoadBendModels {
    private static final int CORNERS = 4;

    /**
     * Like Create's track models ({@code SpecialModels.flatChunk}): the light of the block each vertex lies in, read
     * from Flywheel's light storage. The default light shader only does that inside contraptions; without it the
     * bend is black.
     */
    private static final Material MATERIAL = SimpleMaterial.builderOf(Materials.CUTOUT_MIPPED_BLOCK)
            .light(LightShaders.FLAT)
            .cardinalLightingMode(CardinalLightingMode.CHUNK)
            .build();

    private RoadBendModels() {}

    /** The model of {@code connection}, built from the current mesh only when the mesh is not the one it was made of. */
    public static Model of(BezierConnection connection, Level level) {
        SteppedBezier bezier = (SteppedBezier) connection;
        List<MeshQuad> quads = RoadBendMeshes.of(connection, level);

        if (bezier.createTrucksAndStuff$bendModel() instanceof Built built && built.quads == quads) {
            return built.model;
        }

        Model model = model(quads);

        bezier.createTrucksAndStuff$bendModel(new Built(quads, model));

        return model;
    }

    /** One quad per four vertices, white, without overlay, light 0: Flywheel's light storage lights the visual. */
    public static Model model(List<MeshQuad> quads) {
        if (quads.isEmpty()) {
            return EmptyModel.INSTANCE;
        }

        FullVertexView view = new FullVertexView();
        int vertexCount = quads.size() * CORNERS;
        MemoryBlock data = MemoryBlock.mallocTracked(vertexCount * view.stride());

        view.ptr(data.ptr());
        view.vertexCount(vertexCount);
        view.nativeMemoryOwner(data);

        for (int quadIndex = 0; quadIndex < quads.size(); quadIndex++) {
            MeshQuad quad = quads.get(quadIndex);
            MeshVertex[] corners = {quad.a(), quad.b(), quad.c(), quad.d()};

            for (int corner = 0; corner < CORNERS; corner++) {
                int index = quadIndex * CORNERS + corner;
                MeshVertex vertex = corners[corner];

                view.x(index, (float) vertex.x());
                view.y(index, (float) vertex.y());
                view.z(index, (float) vertex.z());
                view.r(index, 1);
                view.g(index, 1);
                view.b(index, 1);
                view.a(index, 1);
                view.u(index, (float) vertex.u());
                view.v(index, (float) vertex.v());
                view.overlay(index, OverlayTexture.NO_OVERLAY);
                view.light(index, 0);
                view.normalX(index, quad.normalX());
                view.normalY(index, quad.normalY());
                view.normalZ(index, quad.normalZ());
            }
        }

        return new SingleMeshModel(new SimpleQuadMesh(view), MATERIAL);
    }

    /** The model with the exact mesh object it was made of. */
    private record Built(List<MeshQuad> quads, Model model) {}
}
