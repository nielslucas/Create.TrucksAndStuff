package net.forshen.createtrucksandstuff.ground;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Mud that looks like a full block, like Minecraft's own, but trucks, players and animals sink into it. */
public final class TruckMudBlock extends Block implements TruckMudGround {
    private static final double PIXELS = 16;
    static final float SHADE_BRIGHTNESS = 0.2F;

    private final double sinkDepth;
    private final boolean isBottomless;
    private final VoxelShape collision;

    /** @param collisionPixels how high you stand in it; 0 sinks to the block below */
    public TruckMudBlock(Properties properties, int sinkPixels, int collisionPixels) {
        super(properties);
        sinkDepth = sinkPixels / PIXELS;
        isBottomless = collisionPixels == 0;
        collision = isBottomless ? Shapes.empty() : box(0, 0, 0, PIXELS, collisionPixels, PIXELS);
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
        return RoadGround.isUnderBottomlessMud(level, position) ? Shapes.block() : collision;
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
