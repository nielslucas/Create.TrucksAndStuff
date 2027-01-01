package net.forshen.createtrucksandstuff.ground;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** A slab of ground to sink into, for the half steps of a slope. Two of them in one block are like the whole block. */
public final class SinkingSlabBlock extends SlabBlock implements SinkingGround {
    private static final double PIXELS = 16;
    private static final double HALF = 8;

    private final RutProfile rutProfile;
    private final double sinkDepth;
    private final boolean isBottomless;
    private final VoxelShape lowerCollision;
    private final VoxelShape upperCollision;
    private final VoxelShape doubleCollision;

    /** @param collisionPixels how high you stand in two slabs, and twice as high as in one; 0 sinks to the block below */
    public SinkingSlabBlock(Properties properties, RutProfile rutProfile, int sinkPixels, int collisionPixels) {
        super(properties);
        this.rutProfile = rutProfile;
        sinkDepth = sinkPixels / PIXELS;
        isBottomless = collisionPixels == 0;

        double oneSlab = collisionPixels / 2.0;

        lowerCollision = isBottomless ? Shapes.empty() : box(0, 0, 0, PIXELS, oneSlab, PIXELS);
        upperCollision = isBottomless ? Shapes.empty() : box(0, HALF, 0, PIXELS, HALF + oneSlab, PIXELS);
        doubleCollision = isBottomless ? Shapes.empty() : box(0, 0, 0, PIXELS, collisionPixels, PIXELS);
    }

    @Override
    public RutProfile rutProfile() {
        return rutProfile;
    }

    @Override
    public double sinkDepth() {
        return sinkDepth;
    }

    @Override
    public boolean isBottomless() {
        return isBottomless;
    }

    // solid under mud you sink through, like the whole block
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position,
        CollisionContext context) {
        if (RoadGround.isUnderBottomless(level, position)) {
            return state.getShape(level, position, context);
        }

        SlabType type = state.getValue(TYPE);

        if (type == SlabType.DOUBLE) {
            return doubleCollision;
        }

        return type == SlabType.TOP ? upperCollision : lowerCollision;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos position) {
        return state.getShape(level, position);
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos position,
        CollisionContext context) {
        return state.getShape(level, position, context);
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos position) {
        return state.getValue(TYPE) == SlabType.DOUBLE ? SinkingBlock.SHADE_BRIGHTNESS : 1;
    }
}
