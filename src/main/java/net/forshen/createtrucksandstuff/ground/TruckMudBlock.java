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
public final class TruckMudBlock extends Block {
    private static final double PIXELS = 16;
    private static final float SHADE_BRIGHTNESS = 0.2F;

    /** How far a truck sinks into it, in blocks. */
    public final double sinkDepth;

    private final boolean bottomless;
    private final VoxelShape collision;

    /** @param collisionPixels how high you stand in it; 0 sinks to the block below */
    public TruckMudBlock(Properties properties, int sinkPixels, int collisionPixels) {
        super(properties);
        sinkDepth = sinkPixels / PIXELS;
        bottomless = collisionPixels == 0;
        collision = bottomless ? Shapes.empty() : box(0, 0, 0, PIXELS, collisionPixels, PIXELS);
    }

    // solid under more of the same: out of two blocks of mud you could not jump
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position,
        CollisionContext context) {
        if (bottomless && level.getBlockState(position.above()).is(this)) {
            return Shapes.block();
        }

        return collision;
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
