package net.forshen.createtrucksandstuff.track;

import com.simibubi.create.content.trains.track.TrackBlock;
import com.simibubi.create.content.trains.track.TrackModel;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import java.util.List;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import org.jetbrains.annotations.Nullable;

/**
 * The wheel ruts of a road block. A rut whose middle lies over mud is left out: the mud has a groove there. Client only.
 */
public final class WheelRutsModel extends TrackModel {
    /** Nine bits: whether the ground is mud under the road block and the blocks around it. */
    private static final ModelProperty<Integer> MUD = new ModelProperty<>();
    private static final int CORNERS = 4;

    public WheelRutsModel(BakedModel original) {
        super(original);
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos position, BlockState state, ModelData data) {
        ModelData original = super.getModelData(level, position, state, data);
        int mud = 0;

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (RoadGround.sinkDepth(level, position.getX() + x, 2 * position.getY(), position.getZ() + z) > 0) {
                    mud |= bit(x, z);
                }
            }
        }

        // a slope lies on its own earth
        boolean isFlat = state.getValue(TrackBlock.SHAPE).getAxes().stream().allMatch(axis -> axis.y == 0);

        return mud == 0 || !isFlat ? original : original.derive().with(MUD, mud).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
        ModelData data, @Nullable RenderType renderType) {
        List<BakedQuad> quads = super.getQuads(state, side, random, data, renderType);

        if (!data.has(MUD)) {
            return quads;
        }

        int mud = data.get(MUD);

        return quads.stream().filter(quad -> !isOnMud(quad, mud)).toList();
    }

    /** Whether the block under the middle of a rut is mud. */
    private static boolean isOnMud(BakedQuad quad, int mud) {
        Vec3 sum = Vec3.ZERO;

        for (int corner = 0; corner < CORNERS; corner++) {
            sum = sum.add(BakedQuadHelper.getXYZ(quad.getVertices(), corner));
        }

        int x = (int) Math.floor(sum.x / CORNERS);
        int z = (int) Math.floor(sum.z / CORNERS);

        return Math.abs(x) <= 1 && Math.abs(z) <= 1 && (mud & bit(x, z)) != 0;
    }

    private static int bit(int x, int z) {
        return 1 << ((x + 1) * 3 + z + 1);
    }
}
