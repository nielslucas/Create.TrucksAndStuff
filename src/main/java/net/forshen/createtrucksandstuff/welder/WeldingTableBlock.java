package net.forshen.createtrucksandstuff.welder;

import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Holds the parts for the Welder two blocks above it. Works like Create's Basin, but takes no fluids. */
public class WeldingTableBlock extends BasinBlock {
    private static final VoxelShape SHAPE = Shapes.or(box(0, 9, 0, 16, 13, 16), box(2, 2.5, 2, 14, 4, 14),
        box(1, 0, 1, 4, 9, 4), box(12, 0, 1, 15, 9, 4), box(1, 0, 12, 4, 9, 15), box(12, 0, 12, 15, 9, 15));

    public WeldingTableBlock(Properties properties) {
        super(properties);
    }

    @Override
    public boolean canSurvive(BlockState state, LevelReader level, BlockPos position) {
        return super.canSurvive(state, level, position) && !level.getBlockState(position.above()).is(Welders.WELDER);
    }

    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos position, CollisionContext context) {
        return SHAPE;
    }

    @Override
    public VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos position) {
        return Shapes.empty();
    }

    @Override
    public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos position,
                                        CollisionContext context) {
        return SHAPE;
    }

    @Override
    public BlockEntityType<? extends BasinBlockEntity> getBlockEntityType() {
        return Welders.WELDING_TABLE_ENTITY.get();
    }
}
