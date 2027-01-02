package net.forshen.createtrucksandstuff.ground.client;

import com.simibubi.create.content.trains.track.TrackBlock;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import net.forshen.createtrucksandstuff.ground.MudDepth;
import net.forshen.createtrucksandstuff.ground.MudSurface;
import net.forshen.createtrucksandstuff.ground.RoadGround;
import net.forshen.createtrucksandstuff.ground.RutGrooves;
import net.forshen.createtrucksandstuff.ground.RutProfile;
import net.forshen.createtrucksandstuff.track.RoadTrackBlock;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockElementFace;
import net.minecraft.client.renderer.block.model.BlockFaceUV;
import net.minecraft.client.renderer.block.model.FaceBakery;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.BlockModelRotation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.model.BakedModelWrapper;
import net.neoforged.neoforge.client.model.data.ModelData;
import net.neoforged.neoforge.client.model.data.ModelProperty;
import net.neoforged.neoforge.common.util.TriState;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Ground to sink into, with the grooves of the road over it. Worked out when the chunk is drawn, from the road blocks close by and the
 * bends in {@link BendGrooves}.
 */
public final class MudModel extends BakedModelWrapper<BakedModel> {
    /** How many blocks away a road block can lie that still cuts this mud or the pixels beside it. */
    public static final int ROAD_REACH = 3;
    private static final ModelProperty<Grooved> GROOVED = new ModelProperty<>();
    private static final FaceBakery BAKERY = new FaceBakery();
    private static final int SIZE = 16;
    /** In pixels. Faces of different sizes meet along their edges, which lets the sky shine through in tiny dots. */
    private static final float OVERLAP = 0.02F;
    /** How high flat ruts lie above the ground, in pixels: without a wall up to there the ground shows below their end. */
    private static final float FLAT_RUT_HEIGHT = 0.2F;
    private static final int VERTEX_SIZE = 8;
    private static final int V_OFFSET = 5;
    private static final int LIGHT_OFFSET = 6;
    private static final int CORNERS = 4;
    private static final int NO_TINT = -1;

    private final ResourceLocation bottomTexture;

    /** The quads of a grooved block: the ones on its sides, which a neighbour can hide, and the ones inside. */
    private record Grooved(Map<Direction, List<BakedQuad>> sides, List<BakedQuad> inside) {
    }

    /** @param bottomTexture of the bottom of the grooves */
    public MudModel(BakedModel original, ResourceLocation bottomTexture) {
        super(original);
        this.bottomTexture = bottomTexture;
    }

    @Override
    public ModelData getModelData(BlockAndTintGetter level, BlockPos position, BlockState state, ModelData data) {
        ModelData original = super.getModelData(level, position, state, data);
        MudSurface surface = surface(level, position, state);

        if (!surface.isCut()) {
            return original;
        }

        boolean isLowSlab = RoadGround.isSinkingSlab(state, SlabType.BOTTOM);
        int light = light(level, isLowSlab ? position : position.above());

        return original.derive().with(GROOVED, bake(surface, light, state)).build();
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction side, RandomSource random,
        ModelData data, @Nullable RenderType renderType) {
        Grooved grooved = data.get(GROOVED);

        if (grooved == null || side == Direction.DOWN) {
            return super.getQuads(state, side, random, data, renderType);
        }

        if (side != null) {
            return grooved.sides.getOrDefault(side, List.of());
        }

        // the bottom of a slab in the top half is not on the side of its block
        List<BakedQuad> quads = new ArrayList<>(grooved.inside);

        super.getQuads(state, null, random, data, renderType).stream()
            .filter(quad -> quad.getDirection() == Direction.DOWN)
            .forEach(quads::add);

        return quads;
    }

    // the light inside a groove is baked into it, which only the flat way of lighting uses as it is
    @Override
    public TriState useAmbientOcclusion(BlockState state, ModelData data, RenderType renderType) {
        return data.has(GROOVED) ? TriState.FALSE : super.useAmbientOcclusion(state, data, renderType);
    }

    /** The height of the top of the mud in its block. */
    private static int topPixels(BlockState state) {
        return RoadGround.isSinkingSlab(state, SlabType.BOTTOM) ? SIZE / 2 : SIZE;
    }

    private static MudSurface surface(BlockAndTintGetter level, BlockPos position, BlockState state) {
        int bottom = RoadGround.isSinkingSlab(state, SlabType.TOP) ? SIZE / 2 : 0;
        MudSurface surface = new MudSurface(bottom, topPixels(state));
        boolean[][] isMud = new boolean[5][5];
        boolean[][] isFirm = new boolean[5][5];
        RutProfile[][] ruts = new RutProfile[5][5];

        for (int x = -2; x <= 2; x++) {
            for (int z = -2; z <= 2; z++) {
                BlockState beside = level.getBlockState(position.offset(x, 0, z));

                ruts[x + 2][z + 2] = RoadGround.rutProfile(beside);
                isMud[x + 2][z + 2] = RoadGround.isSinking(beside);
                isFirm[x + 2][z + 2] = !RoadGround.isSinking(beside) && beside.canOcclude();
            }
        }

        int startX = position.getX() * SIZE;
        int startZ = position.getZ() * SIZE;
        RutGrooves.Profiles profiles = (blockX, blockZ) -> {
            int x = blockX - position.getX() + 2;
            int z = blockZ - position.getZ() + 2;
            boolean isNear = x >= 0 && x < 5 && z >= 0 && z < 5;

            return isNear ? ruts[x][z] : RutProfile.MUD;
        };
        RutGrooves.Pixels pixels = new RutGrooves.Pixels() {
            @Override
            public void cut(int pixelX, int pixelZ, int depth) {
                if (!isWanted(pixelX, pixelZ)) {
                    return;
                }

                int x = pixelX - startX;
                int z = pixelZ - startZ;
                int deepest = RutGrooves.deepestBesideFirmGround(x, z, (blockX, blockZ) -> isFirm[blockX + 2][blockZ + 2]);

                surface.cut(x, z, Math.min(depth, deepest));
            }

            @Override
            public boolean isWanted(int pixelX, int pixelZ) {
                int x = pixelX - startX;
                int z = pixelZ - startZ;
                boolean isNear = x >= -1 && x <= SIZE && z >= -1 && z <= SIZE;

                return isNear && isMud[Math.floorDiv(x, SIZE) + 2][Math.floorDiv(z, SIZE) + 2];
            }
        };

        if (!RoadGround.isSinkingSlab(state, SlabType.BOTTOM)) {
            cutUnderRoadBlocks(level, position, profiles, pixels);
        }

        BendGrooves.cut(level, position, pixels);

        if (surface.isCut()) {
            openBesideGaps(level, position, state, surface);
        }

        return surface;
    }

    private static void cutUnderRoadBlocks(BlockAndTintGetter level, BlockPos position,
        RutGrooves.Profiles profiles, RutGrooves.Pixels pixels) {
        MudDepth.Ground ground = (x, halfY, z) -> RoadGround.sinkDepth(level, x, halfY, z);

        for (BlockPos road : BlockPos.betweenClosed(position.offset(-ROAD_REACH, 1, -ROAD_REACH),
            position.offset(ROAD_REACH, 1, ROAD_REACH))) {
            BlockState state = level.getBlockState(road);

            if (!(state.getBlock() instanceof RoadTrackBlock)) {
                continue;
            }

            for (Vec3 axis : state.getValue(TrackBlock.SHAPE).getAxes()) {
                // a slope lies on its own earth, and a road without a shape has no axis
                if (axis.y == 0 && axis.lengthSqr() > 0) {
                    RutGrooves.straight(road.getX() + 0.5, road.getY(), road.getZ() + 0.5, axis.x, axis.z, ground,
                        profiles, pixels);
                }
            }
        }
    }

    /** Beside a block that shows its own side, a wall of mud would stand in the air. */
    private static void openBesideGaps(BlockAndTintGetter level, BlockPos position, BlockState state,
        MudSurface surface) {
        boolean isWhole = state.isSolidRender(level, position);

        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos beside = position.relative(side);

            BlockState besideState = level.getBlockState(beside);
            // the side of a slab is hidden too, but it is too low for the top of a whole block
            boolean isHidden = isWhole ? besideState.isSolidRender(level, beside)
                : !Block.shouldRenderFace(besideState, level, beside, side.getOpposite(), position);

            if (isHidden) {
                continue;
            }

            for (int along = 0; along < SIZE; along++) {
                int edge = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? SIZE : -1;

                surface.open(side.getAxis() == Direction.Axis.X ? edge : along,
                    side.getAxis() == Direction.Axis.X ? along : edge);
            }
        }
    }

    /** The light at the top of the mud: inside a whole block it is dark. */
    private static int light(BlockAndTintGetter level, BlockPos position) {
        return LightTexture.pack(level.getBrightness(LightLayer.BLOCK, position),
            level.getBrightness(LightLayer.SKY, position));
    }

    private Grooved bake(MudSurface surface, int light, BlockState state) {
        int top = topPixels(state);
        RutProfile profile = RoadGround.rutProfile(state);
        TextureAtlasSprite ground = originalModel.getParticleIcon(ModelData.EMPTY);
        TextureAtlasSprite bottom = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(bottomTexture);
        Map<Direction, List<BakedQuad>> sides = new EnumMap<>(Direction.class);
        List<BakedQuad> inside = new ArrayList<>();

        for (MudSurface.Face face : surface.faces()) {
            Direction side = direction(face.side());

            if (face.isInside()) {
                // the sides of smooth steps go with the bottom they come from
                boolean isLikeBottom = side == Direction.UP || !profile.hasShadedSteps;
                boolean isFromBelow = isLikeBottom && top - face.fromY() >= profile.bottomFrom;
                BakedQuad quad = bake(face, side, isFromBelow ? bottom : ground, NO_TINT, SIZE - face.toY(),
                    surface.endsUnderFlatRut(face) ? FLAT_RUT_HEIGHT : 0, profile.hasShadedSteps);

                for (int corner = 0; corner < CORNERS; corner++) {
                    quad.getVertices()[corner * VERTEX_SIZE + LIGHT_OFFSET] = light;
                }

                inside.add(quad);
                continue;
            }

            // a block above does not hide the top of a low slab
            List<BakedQuad> quads =
                side == Direction.UP && top < SIZE ? inside : sides.computeIfAbsent(side, key -> new ArrayList<>());

            for (BakedQuad original : originals(state, side)) {
                quads.add(bake(face, side, original.getSprite(), original.getTintIndex(),
                    textureTop(original) + top - face.toY(), 0, true));
            }
        }

        return new Grooved(sides, inside);
    }

    /** The quads of the whole block on a side: grass has two on top of each other. */
    private List<BakedQuad> originals(BlockState state, Direction side) {
        List<BakedQuad> quads = new ArrayList<>();

        for (Direction place : new Direction[] {side, null}) {
            originalModel.getQuads(state, place, RandomSource.create(0), ModelData.EMPTY, null).stream()
                .filter(quad -> quad.getDirection() == side)
                .forEach(quads::add);
        }

        return quads;
    }

    /** The row of its texture that the top of a quad starts at. */
    private static int textureTop(BakedQuad quad) {
        TextureAtlasSprite sprite = quad.getSprite();
        float top = Float.MAX_VALUE;

        for (int corner = 0; corner < CORNERS; corner++) {
            top = Math.min(top, Float.intBitsToFloat(quad.getVertices()[corner * VERTEX_SIZE + V_OFFSET]));
        }

        return Math.round((top - sprite.getV0()) / (sprite.getV1() - sprite.getV0()) * SIZE);
    }

    private static BakedQuad bake(MudSurface.Face face, Direction side, TextureAtlasSprite sprite, int tint,
        int textureTop, float raised, boolean isShaded) {
        BlockFaceUV texture = new BlockFaceUV(texturePlace(face, textureTop), 0);
        // only within its own plane
        Vector3f overlap = new Vector3f(side.getStepX() == 0 ? OVERLAP : 0, side.getStepY() == 0 ? OVERLAP : 0,
            side.getStepZ() == 0 ? OVERLAP : 0);

        return BAKERY.bakeQuad(new Vector3f(face.fromX(), face.fromY(), face.fromZ()).sub(overlap),
            new Vector3f(face.toX(), face.toY() + raised, face.toZ()).add(overlap), new BlockElementFace(null, tint, "", texture),
            sprite, side, BlockModelRotation.X0_Y0, null, isShaded);
    }

    /** The part of the texture that lies there on a whole block; an upright face starts at the given row. */
    private static float[] texturePlace(MudSurface.Face face, float top) {
        float bottom = top + face.toY() - face.fromY();

        return switch (face.side()) {
            case UP -> new float[] {face.fromX(), face.fromZ(), face.toX(), face.toZ()};
            case NORTH -> new float[] {SIZE - face.toX(), top, SIZE - face.fromX(), bottom};
            case SOUTH -> new float[] {face.fromX(), top, face.toX(), bottom};
            case WEST -> new float[] {face.fromZ(), top, face.toZ(), bottom};
            case EAST -> new float[] {SIZE - face.toZ(), top, SIZE - face.fromZ(), bottom};
        };
    }

    private static Direction direction(MudSurface.Side side) {
        return switch (side) {
            case UP -> Direction.UP;
            case NORTH -> Direction.NORTH;
            case SOUTH -> Direction.SOUTH;
            case WEST -> Direction.WEST;
            case EAST -> Direction.EAST;
        };
    }
}
