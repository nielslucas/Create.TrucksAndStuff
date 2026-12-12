package net.forshen.createtrucksandstuff.steering;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.contraptions.actors.trainControls.ControlsBlock;
import net.createmod.catnip.math.VoxelShaper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** The driver's seat controls of a truck. It is a Create Train Controls block with its own look. */
public final class TruckSteeringWheelBlock extends ControlsBlock {
    public static final MapCodec<TruckSteeringWheelBlock> CODEC = simpleCodec(TruckSteeringWheelBlock::new);

    /**
     * The dashboard as two steps under its 45 degree slope, and the wheel, as the model draws them facing north; the
     * wheel stops at the block top.
     */
    private static final VoxelShaper SHAPE = VoxelShaper.forHorizontal(
        Shapes.or(Block.box(1, 0, 7, 15, 9, 16), Block.box(1, 9, 11.5, 15, 14, 16),
            Block.box(2, 9, 1, 14, 16, 7)), Direction.NORTH);

    public TruckSteeringWheelBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(FACING));
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPE.get(state.getValue(FACING));
    }
}
