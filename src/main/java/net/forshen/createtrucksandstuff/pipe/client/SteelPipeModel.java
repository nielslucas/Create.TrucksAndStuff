package net.forshen.createtrucksandstuff.pipe.client;

import com.simibubi.create.Create;
import com.simibubi.create.content.fluids.PipeAttachmentModel;
import com.simibubi.create.foundation.model.BakedQuadHelper;
import java.util.List;
import net.createmod.catnip.render.SpriteShiftEntry;
import net.createmod.catnip.render.SpriteShifter;
import net.forshen.createtrucksandstuff.CreateTrucksAndStuff;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.data.ModelData;

/**
 * Create's pipe model with our steel sheets on it. Create always adds its own copper rims, connections and the thick
 * middle of a crossing, so every face with a copper sheet gets the same spot of the steel one.
 */
public class SteelPipeModel extends PipeAttachmentModel {
    private static final List<SpriteShiftEntry> COPPER_TO_STEEL = List.of(
        steelInPlaceOf(Create.asResource("block/pipes"), "steel_pipes"),
        steelInPlaceOf(Create.asResource("block/pipes_connected"), "steel_pipes_connected"),
        // the particles
        steelInPlaceOf(ResourceLocation.withDefaultNamespace("block/copper_block"), "steel_block"));
    private static final int CORNERS = 4;

    public SteelPipeModel(BakedModel model) {
        super(model, true);
    }

    /** Loads this class, so that its sheets are known before the textures are stitched together. */
    public static void init() {
    }

    private static SpriteShiftEntry steelInPlaceOf(ResourceLocation copper, String steel) {
        return SpriteShifter.get(copper,
            ResourceLocation.fromNamespaceAndPath(CreateTrucksAndStuff.MOD_ID, "block/" + steel));
    }

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data,
        RenderType renderType) {
        return super.getQuads(state, side, random, data, renderType).stream()
            .map(SteelPipeModel::inSteel)
            .toList();
    }

    @Override
    public TextureAtlasSprite getParticleIcon(ModelData data) {
        TextureAtlasSprite sprite = super.getParticleIcon(data);

        return COPPER_TO_STEEL.stream()
            .filter(shift -> shift.getOriginal() == sprite)
            .map(SpriteShiftEntry::getTarget)
            .findFirst()
            .orElse(sprite);
    }

    private static BakedQuad inSteel(BakedQuad quad) {
        for (SpriteShiftEntry shift : COPPER_TO_STEEL) {
            if (quad.getSprite() == shift.getOriginal()) {
                return shifted(quad, shift);
            }
        }

        return quad;
    }

    private static BakedQuad shifted(BakedQuad quad, SpriteShiftEntry shift) {
        int[] vertices = quad.getVertices().clone();

        for (int corner = 0; corner < CORNERS; corner++) {
            BakedQuadHelper.setU(vertices, corner, shift.getTargetU(BakedQuadHelper.getU(vertices, corner)));
            BakedQuadHelper.setV(vertices, corner, shift.getTargetV(BakedQuadHelper.getV(vertices, corner)));
        }

        return new BakedQuad(vertices, quad.getTintIndex(), quad.getDirection(), shift.getTarget(), quad.isShade(),
            quad.hasAmbientOcclusion());
    }
}
