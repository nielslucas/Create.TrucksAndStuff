package net.forshen.createtrucksandstuff.ground;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mud or sand that looks like a full block, but trucks, players and animals sink into it. */
public final class SinkingBlock extends Block implements SinkingGround {
    private static final double PIXELS = 16;
    static final float SHADE_BRIGHTNESS = 0.2F;

    private final RutProfile rutProfile;
    private final double sinkDepth;
    private final boolean isBottomless;
    private final VoxelShape collision;

    /** @param collisionPixels how high you stand in it; 0 sinks to the block below */
    public SinkingBlock(Properties properties, RutProfile rutProfile, int sinkPixels, int collisionPixels) {
        super(properties);
        this.rutProfile = rutProfile;
        sinkDepth = sinkPixels / PIXELS;
        isBottomless = collisionPixels == 0;
        collision = isBottomless ? Shapes.empty() : box(0, 0, 0, PIXELS, collisionPixels, PIXELS);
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

    // solid under mud you sink through: out of more than one block of mud you could not jump
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position,
        CollisionContext context) {
        return RoadGround.isUnderBottomless(level, position) ? Shapes.block() : collision;
    }

    @Override
    protected VoxelShape getBlockSupportShape(BlockState state, BlockGetter level, BlockPos position) {
        return Shapes.block();
    }

    @Override
    protected VoxelShape getVisualShape(BlockState state, BlockGetter level, BlockPos position,
        CollisionContext context) {
        return Shapes.block();
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected float getShadeBrightness(BlockState state, BlockGetter level, BlockPos position) {
        return SHADE_BRIGHTNESS;
    }
}
