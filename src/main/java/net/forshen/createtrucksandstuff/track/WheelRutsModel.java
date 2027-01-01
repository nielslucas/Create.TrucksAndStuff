package net.forshen.createtrucksandstuff.track;

import com.simibubi.create.content.trains.track.TrackModel;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import java.util.ArrayList;
import java.util.List;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/**
 * The wheel ruts of a road block: each rut looks like mud where mud lies under it. Client only. The ground lies at most
 * one block away, so Minecraft draws the road block again when it changes.
 */
public final class WheelRutsModel extends TrackModel {
    /** Nine bits: whether the ground is mud under the road block and the blocks around it. */
    private static final ModelProperty<Integer> MUD = new ModelProperty<>();
    private static final ResourceLocation DIRT_TEXTURE = texture("dirt_wheel_ruts");
    private static final ResourceLocation MUD_TEXTURE = texture("mud_wheel_ruts");
    private static final int CORNERS = 4;

    public WheelRutsModel(BakedModel original) {
        super(original);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos position, BlockState state, ModelData data) {
        int mud = 0;

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (RoadGround.isMud(level.getBlockState(position.offset(x, -1, z)))) {
                    mud |= bit(x, z);
                }
            }
        }

        return super.getModelData(level, position, state, data).derive().with(MUD, mud).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
        ModelData data, @Nullable RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, random, data, renderType);
        List<BakedQuad> shown = new ArrayList<>();
        List<RutFaces.Face<BakedQuad>> ruts = new ArrayList<>();
        int mud = data.has(MUD) ? data.get(MUD) : 0;

        for (BakedQuad quad : quads) {
            ResourceLocation texture = quad.getSprite().contents().name();
            boolean isMud = texture.equals(MUD_TEXTURE);

            if (isMud || texture.equals(DIRT_TEXTURE)) {
                ruts.add(face(quad, isMud));
            } else {
                shown.add(quad);
            }
        }

        shown.addAll(RutFaces.onGround(ruts, (x, z) -> isNear(x, z) && (mud & bit(x, z)) != 0));

        return shown;
    }

    private static boolean isNear(int x, int z) {
        return Math.abs(x) <= 1 && Math.abs(z) <= 1;
    }

    private static int bit(int x, int z) {
        return 1 << ((x + 1) * 3 + z + 1);
    }

    private static RutFaces.Face<BakedQuad> face(BakedQuad quad, boolean isMud) {
        Vec3 sum = Vec3.ZERO;

        for (int corner = 0; corner < CORNERS; corner++) {
            sum = sum.add(BakedQuadHelper.getXYZ(quad.getVertices(), corner));
        }

        return new RutFaces.Face<>(quad, sum.x / CORNERS, sum.z / CORNERS, isMud);
    }

    private static ResourceLocation texture(String name) {
        return ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/" + name);
    }
}
