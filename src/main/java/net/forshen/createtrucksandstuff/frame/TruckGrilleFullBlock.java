package net.forshen.createtrucksandstuff.frame;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The Truck Grille as a full block, the front of a hood without a block behind it: the grille's front, flush with the
 * block's front, and Truck Casing on its other sides. It places, joins, turns and mirrors like the grille, but only
 * joins other grille blocks.
 */
public class TruckGrilleFullBlock extends TruckGrilleBlock {
    public static final MapCodec<TruckGrilleFullBlock> CODEC = simpleCodec(TruckGrilleFullBlock::new);

    public TruckGrilleFullBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TruckGrilleFullBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return Shapes.block();
    }
}
