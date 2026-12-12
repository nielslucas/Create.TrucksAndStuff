package net.forshen.createtrucksandstuff.ground;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Ground (grass, dirt, gravel) in 1-8 layers of 2 px, stacked like snow, to build smooth ramps under road
 * slopes. Unlike snow it never melts or falls, you stand on top of what you see, and only more layers of
 * the same kind replace it.
 */
public class LayersBlock extends SnowLayerBlock {
    public static final MapCodec<SnowLayerBlock> CODEC = simpleCodec(LayersBlock::new);

    public LayersBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<SnowLayerBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE_BY_LAYER[state.getValue(LAYERS)];
    }

    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        if (!context.getItemInHand().is(asItem()) || state.getValue(LAYERS) >= MAX_HEIGHT) {
            return false;
        }

        return super.canBeReplaced(state, context);
    }
}
